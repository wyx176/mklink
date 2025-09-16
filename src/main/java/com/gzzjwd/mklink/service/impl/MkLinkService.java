package com.gzzjwd.mklink.service.impl;

import cn.hutool.core.util.StrUtil;
import com.gzzjwd.mklink.domain.MkLink;
import com.gzzjwd.mklink.enums.ControlEnum;
import com.gzzjwd.mklink.service.IMkLinkService;
import com.gzzjwd.mklink.util.AlertUtil;
import com.gzzjwd.mklink.util.FileUtil;
import com.gzzjwd.mklink.util.UI;

import java.io.File;
import java.io.IOException;

/**
 * 软链接
 * @Author: wyx
 * @Date: 2023/8/20 19:05
 */
public abstract class MkLinkService implements IMkLinkService {
    
    /**
     * 创建链接
     * @param link
     * @return
     */
    @Override
public final boolean mkLink(MkLink link) {
    if (StrUtil.isEmpty(link.getSourcePath())) {
        return handleFailure("源路径不能为空！");
    }
    if (StrUtil.isEmpty(link.getTargetPath())) {
        return handleFailure("映射路径不能为空！");
    }
    if (link.getTargetPath().equals(link.getSourcePath())) {
        return handleFailure("源路径与映射路径相同，请检查！");
    }

    // 判断源路径是否已经是软链接
    try {
        if (FileUtil.isLink(new File(link.getSourcePath()))) {
            return handleFailure("源路径已经是软链接！");
        }
    } catch (IOException e) {
        // 可以考虑添加日志记录：logger.warn("检查源路径是否为软链接时发生异常", e);
        return handleFailure("无法验证源路径是否为软链接，请检查路径有效性或权限！");
    }

    // 判断目标路径是否存在
    if (!FileUtil.exist(link.getTargetPath())) {
        if (FileUtil.mkdir(link.getTargetPath())==null) {
            return handleFailure("创建映射路径失败！");
        }
    }
    
    // 判断目标路径是否已经是软链接
    try {
        if (FileUtil.isLink(new File(link.getTargetPath()))) {
            return handleFailure("映射路径已是软链接！");
        }
    } catch (IOException e) {
        // 可以考虑添加日志记录：logger.warn("检查目标路径是否为软链接时发生异常", e);
        return handleFailure("无法验证映射路径是否为软链接，请检查路径有效性或权限！");
    }

    // 判断是否正确的路径盘符
    if (!FileUtil.validPath(link.getTargetPath())) {
        return handleFailure("映射路径无效，请检查！");
    }
    UI.clearListViewItem();
    return doMkLink(link);
}

private boolean handleFailure(String message) {
    AlertUtil.information(message);
    UI.setDisable(false);
    UI.updateLabelText(ControlEnum.BTN_LINK, "设置软链接");
    UI.addListViewItem(ControlEnum.LIST_VIEW_SUCCESS, message);
    return false;
}

    
    /**
     * 取消链接
     * @param link
     * @return
     */
    @Override
public final boolean unMkLink(MkLink link){
    if(StrUtil.isEmpty(link.getSourcePath())){
        handleUnlinkError("源路径不能为空！");
        return false;
    }
    
    try {
        if(!FileUtil.isLink(new File(link.getSourcePath()))){
            handleUnlinkError("源路径非软链接！");
            return false;
        }
    }catch (IOException e){
        handleUnlinkError("源路径非软链接！");
        return false;
    }
    UI.clearListViewItem();
    return doUnMkLink(link);
}

private void handleUnlinkError(String message) {
    AlertUtil.information(message);
    UI.setDisable(false);
    UI.updateLabelText(ControlEnum.BTN_UNLINK,"取消软链接");
    UI.addListViewItem(ControlEnum.LIST_VIEW_SUCCESS,message);
}

    
    /**
     * 实际业务逻辑创建链接：由子类实现
     * @param link
     * @return
     */
    protected abstract boolean doMkLink(MkLink link);
    
    /**
     * 实际业务逻辑取消链接：由子类实现
     * @param link
     * @return
     */
    protected abstract boolean doUnMkLink(MkLink link);
    /**
     * 取目录的文件夹名称
     * @param path
     * @return
     */
    private String getLastPathName(String path){
        if(StrUtil.isNotEmpty(path)){
            int lastNameIndex = StrUtil.lastIndexOfIgnoreCase(path,"\\");
            String name = StrUtil.sub(path,lastNameIndex+1,StrUtil.length(path));
            return name;
        }
        return "";
    }
    
    /**
     * 根据mode获取cmd命令
     * @return
     */
    public String getCmdByMode(String sourcePath,String targetPath,String mode){
        StringBuffer sb = new StringBuffer();
        sb.append("cmd /c").append(" ");
        sb.append("mklink /").append(mode).append(" ");
        sb.append("\"").append(sourcePath).append("\"").append(" ");
        sb.append("\"").append(targetPath).append("\"");
        return sb.toString();
    }
}
