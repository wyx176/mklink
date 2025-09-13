package com.gzzjwd.mklink.util;

import com.gzzjwd.mklink.enums.Constant;
import com.gzzjwd.mklink.enums.ControlEnum;
import javafx.application.Platform;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class MultiThreadFileMover {
    private ExecutorService executor;
    
    /**
     * 多线程移动文件夹及其内容
     * @param sourcePath 源文件夹路径
     * @param targetPath 目标文件夹路径
     * @param threadCount 线程数
     * @param onComplete 任务完成回调
     */
    public void moveDirectory(String sourcePath, String targetPath, Integer threadCount, Runnable onComplete) {
        File sourceDir = new File(sourcePath);
        if (!sourceDir.exists() || !sourceDir.isDirectory()) {
            UI.appendTextAreaText(ControlEnum.TEXT_AREA_SUCCESS,"源路径不存在或不是文件夹");
            if (onComplete != null) {
                Platform.runLater(onComplete);
            }
            return;
        }
        
        // 创建目标文件夹
        File targetDir = new File(targetPath);
        if (!targetDir.exists()) {
            targetDir.mkdirs();
        }
        
        // 创建线程池
        executor = Executors.newFixedThreadPool(threadCount);
        
        // 在单独的线程中执行移动任务，避免阻塞
        new Thread(() -> {
            try {
                // 收集所有需要移动的文件
                File[] files = sourceDir.listFiles();
                if (files != null && files.length > 0) {
                    // 使用CountDownLatch跟踪任务完成
                    CountDownLatch latch = new CountDownLatch(files.length);
                    
                    // 为每个文件/文件夹分配一个任务
                    for (File file : files) {
                        final File currentFile = file;
                        final File targetFile = new File(targetDir, file.getName());
                        
                        executor.submit(() -> {
                            try {
                                moveFileOrDirectory(currentFile, targetFile);
                            } catch (Exception e) {
                                UI.appendTextAreaText(ControlEnum.TEXT_AREA_ERROR,"处理文件失败: " + currentFile.getAbsolutePath() + ", 错误: " + e.getMessage());
                            } finally {
                                latch.countDown();
                            }
                        });
                    }
                    
                    // 等待所有任务完成
                    try {
                        latch.await();
                        UI.appendTextAreaText(ControlEnum.TEXT_AREA_SUCCESS, Constant.MV_SUCCESS.getCode());
                    } catch (InterruptedException e) {
                        UI.appendTextAreaText(ControlEnum.TEXT_AREA_ERROR,"任务被中断: " + e.getMessage());
                        Thread.currentThread().interrupt();
                    }
                } else {
                    UI.appendTextAreaText(ControlEnum.TEXT_AREA_SUCCESS,"没有文件需要移动");
                }
            } catch (Exception e) {
                UI.appendTextAreaText(ControlEnum.TEXT_AREA_ERROR,"文件移动过程中发生错误: " + e.getMessage());
            } finally {
                // 关闭线程池
                executor.shutdown();
                try {
                    if (!executor.awaitTermination(30, TimeUnit.SECONDS)) {
                        executor.shutdownNow();
                    }
                } catch (InterruptedException e) {
                    UI.appendTextAreaText(ControlEnum.TEXT_AREA_ERROR,"任务被中断: " + e.getMessage());
                    executor.shutdownNow();
                    Thread.currentThread().interrupt();
                }
                
                // 执行完成回调
                if (onComplete != null) {
                    Platform.runLater(onComplete);
                }
            }
        }).start();
    }
    
    
    /**
     * 移动文件或目录（递归）
     */
    private void moveFileOrDirectory(File source, File target) {
        if (source.isDirectory()) {
            // 如果是文件夹，创建对应的目标文件夹
            target.mkdirs();
            UI.appendTextAreaText(ControlEnum.TEXT_AREA_SUCCESS,"处理目录: " + source.getAbsolutePath());
            
            // 处理子文件和子文件夹
            File[] files = source.listFiles();
            if (files != null) {
                for (File file : files) {
                    File targetFile = new File(target, file.getName());
                    try {
                        moveFileOrDirectory(file, targetFile);
                    } catch (Exception e) {
                        UI.appendTextAreaText(ControlEnum.TEXT_AREA_ERROR,"处理子文件/文件夹失败: " + file.getAbsolutePath() + ", 错误: " + e.getMessage());
                    }
                }
                
                // 移动完所有内容后尝试删除空目录
                if (source.list() != null && Objects.requireNonNull(source.list()).length == 0) {
                    if (source.delete()) {
                        UI.appendTextAreaText(ControlEnum.TEXT_AREA_SUCCESS,"已删除空目录: " + source.getAbsolutePath());
                    }else {
                        UI.appendTextAreaText(ControlEnum.TEXT_AREA_ERROR,"删除空目录失败: " + source.getAbsolutePath());
                    }
                }
            }
        } else {
            // 如果是文件，执行移动操作
            try {
                moveFile(source, target);
            } catch (IOException e) {
                UI.appendTextAreaText(ControlEnum.TEXT_AREA_ERROR,"移动文件失败: " + source.getAbsolutePath() + ", 错误: " + e.getMessage());
            }
        }
    }
    
    /**
     * 移动单个文件
     */
    private void moveFile(File sourceFile, File targetFile) throws IOException {
        Path sourcePath = Paths.get(sourceFile.getAbsolutePath());
        Path targetPath = Paths.get(targetFile.getAbsolutePath());
        
        // 确保目标文件夹存在
        targetPath.getParent().toFile().mkdirs();
        
        // 移动文件
        Files.move(sourcePath, targetPath, StandardCopyOption.REPLACE_EXISTING);

        UI.appendTextAreaText(ControlEnum.TEXT_AREA_SUCCESS,"已移动: " + sourceFile.getAbsolutePath());
    }
    
    /**
     * 取消正在进行的任务
     */
    public void cancel() {
        if (executor != null && !executor.isShutdown()) {
            executor.shutdownNow();
        }
    }
}
