package com.gzzjwd.mklink.util;

import com.gzzjwd.mklink.domain.ControlWrapper;
import javafx.application.Platform;
import javafx.scene.control.Control;
import javafx.scene.control.Labeled;
import javafx.scene.control.TextArea;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * @Author: wyx
 * @Date: 2023/8/24 9:31
 */
public class UI {
    
    // 日志消息队列
    private static final BlockingQueue<LogMessage> logQueue = new LinkedBlockingQueue<>();
    // 批量更新大小
    private static final int BATCH_SIZE = 50;
    // 更新间隔（毫秒）
    private static final long UPDATE_INTERVAL = 100;
    // 最大队列大小，防止内存溢出
    private static final int MAX_QUEUE_SIZE = 10000;
    // 控制更新线程的运行状态
    private static final AtomicBoolean isRunning = new AtomicBoolean(false);
    // 注册的Label控件集合
    private static final  ConcurrentHashMap<String, Control> registeredControls =  new ConcurrentHashMap<>();
    // 用于跟踪队列中的消息数量
    private static final AtomicInteger queueSize = new AtomicInteger(0);
    
    static {
        // 启动日志处理线程
        startLogProcessor();
    }
    
    /**
     * 日志消息封装类
     */
    private static class LogMessage {
        private final String message;
        private final String name;
        private final long timestamp; // 消息创建时间戳
        
        public LogMessage(String name,String message) {
            this.message = message;
            this.name = name;
            this.timestamp = System.currentTimeMillis();
        }
        
        public String getMessage() {
            return message;
        }
        
         public String getName() {
            return name;
        }
        
        public long getTimestamp() {
            return timestamp;
        }
    }
    
    /**
     * 启动日志处理线程
     */
private static void startLogProcessor() {
    Thread logProcessor = new Thread(() -> {
        isRunning.set(true);
        // 使用Map来按name分组存储消息
        Map<String, StringBuilder> batchByControl = new HashMap<>();
        long lastUpdate = System.currentTimeMillis();
        
        while (isRunning.get()) {
            try {
                LogMessage logMessage = logQueue.poll();
                if (logMessage != null) {
                    // 按name分组存储消息
                    batchByControl.computeIfAbsent(logMessage.getName(), k -> new StringBuilder())
                                  .append(logMessage.getMessage()).append("\n");
                    queueSize.decrementAndGet();
                }
                
                // 检查是否需要更新UI
                boolean shouldUpdate = !batchByControl.isEmpty() && (
                    batchByControl.values().stream().anyMatch(sb -> sb.length() >= BATCH_SIZE) ||logQueue.isEmpty()
                );
                
                // 如果队列过大，强制更新以避免内存问题
                if (queueSize.get() > MAX_QUEUE_SIZE) {
                    shouldUpdate = true;
                }
                
                if (shouldUpdate && !batchByControl.isEmpty()) {
                    // 为每个控件分别更新
                    for (Map.Entry<String, StringBuilder> entry : batchByControl.entrySet()) {
                        final String name = entry.getKey();
                        final String textToUpdate = entry.getValue().toString();
                        
                        Platform.runLater(() -> {
                            LogMessage msgWithTarget = new LogMessage(name, textToUpdate);
                            updateTextAreas(msgWithTarget, textToUpdate);
                        });
                    }
                    
                    batchByControl.clear();
                    lastUpdate = System.currentTimeMillis();
                }
                
                // 如果队列为空或消息处理及时，短暂休眠避免过度占用CPU
                if (logMessage == null || (System.currentTimeMillis() - lastUpdate) < 50) {
                    Thread.sleep(5);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    });
    logProcessor.setDaemon(true);
    logProcessor.setPriority(Thread.NORM_PRIORITY + 1);
    logProcessor.start();
}

    /**
     * 更新TextArea控件
     */
    private static void updateTextAreas(LogMessage logMessage, String textToUpdate) {
        try {
            if (logMessage != null && logMessage.getName() != null) {
                TextArea textArea = (TextArea)registeredControls.get(logMessage.getName());
                // 更新指定的TextArea
                updateTextArea(textArea, textToUpdate);
            } else {
                // 更新所有注册的TextArea
                registeredControls.forEach((name, textArea) -> updateTextArea((TextArea) textArea, textToUpdate));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    /**
     * 更新单个TextArea控件
     * @param textArea 要更新的TextArea
     * @param textToUpdate 要添加的文本
     */
    private static void updateTextArea(TextArea textArea, String textToUpdate) {
        if (textArea == null) return;
        
        try {
            // 获取当前文本长度
            int currentLength = textArea.getText().length();
            // 如果文本太长，清除一部分旧内容
            if (currentLength > 50000) { // 限制文本长度为50000字符
                String currentText = textArea.getText();
                textArea.setText(currentText.substring(currentLength - 40000)); // 保留最近的40000字符
            }
            textArea.appendText(textToUpdate);
            // 自动滚动到最新日志
            textArea.setScrollTop(Double.MAX_VALUE);
        } catch (Exception e) {
            // 忽略更新过程中的异常，避免影响主流程
        }
    }
    
    /**
     * 添加文本到所有注册的TextArea控件
     * @param message 消息
     */
    public static void appendTextAreaText(String name,String message) {
        // 将消息添加到队列中，不指定目标TextArea（发送给所有注册的控件）
        logQueue.offer(new LogMessage(name,message));
        queueSize.incrementAndGet();
    }
    
    //label--------------------------------------------------------------
    public static void updateLabelText(String name, String text) {
        if (registeredControls.containsKey(name)) {
            Platform.runLater(() -> {
                ((Labeled)registeredControls.get(name)).setText(text);
            });
        }
    }
    
    //disable-------------------------------------------------------------
    
    /**
     * 设置控件是否禁用
     * @param disable
     * @param name
     */
    public static void setDisable(Boolean disable, String name){
        if(Objects.isNull(name) || name.isEmpty()){
            Platform.runLater(() -> {
                registeredControls.forEach((cname, control) -> control.setDisable(disable));
            });
        }
       else if (registeredControls.containsKey(name)) {
            Platform.runLater(() -> {
                registeredControls.get(name).setDisable(disable);
            });
        }
    }
    
    public static void setDisable(Boolean disable){
        setDisable(disable,"");
    }
    
    public static void setDisable(Boolean disable, List<String> filterNames){
        Platform.runLater(() -> {
           registeredControls.forEach((name, control) -> {
               if(filterNames == null || !filterNames.contains(name)){
                   control.setDisable(disable);
               }
           });
        });
    }
    
    public static <T extends Control> void registeredControls(ControlWrapper<T> ...control) {
        for (ControlWrapper<T> labelControlWrapper : control) {
            registeredControls.put(labelControlWrapper.getName(), labelControlWrapper.getControl());
        }
    }
    
}
