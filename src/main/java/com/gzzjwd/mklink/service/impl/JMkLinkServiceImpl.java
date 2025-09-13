package com.gzzjwd.mklink.service.impl;

import cn.hutool.core.util.RuntimeUtil;
import com.gzzjwd.mklink.domain.MkLink;
import com.gzzjwd.mklink.enums.ControlEnum;
import com.gzzjwd.mklink.util.AlertUtil;
import com.gzzjwd.mklink.util.FileUtil;
import com.gzzjwd.mklink.util.MultiThreadFileMover;
import com.gzzjwd.mklink.util.UI;

import java.io.File;
import java.util.Objects;

/**
 * /J 为目录创建联接点，属于软链接，只能是绝对路径的链接。
 * @Author: wyx
 * @Date: 2023/8/20 12:35
 */
public class JMkLinkServiceImpl extends MkLinkService {
    
    @Override
    public boolean doMkLink(MkLink link){
        //判断是否存在软链接
        MultiThreadFileMover mover = new MultiThreadFileMover();
        mover.moveDirectory(link.getSourcePath(), link.getTargetPath(), link.getThreadCount(), () -> {
            UI.updateLabelText(ControlEnum.BTN_LINK, "设置软链接");
            UI.setDisable(false);
            //判断源路径下是否还有文件
            if (Objects.requireNonNull(new File(link.getSourcePath()).listFiles()).length>0) {
                UI.appendTextAreaText(ControlEnum.TEXT_AREA_ERROR, "请检查错误日志");
                AlertUtil.information("请检查错误日志");
                return;
            }
            //删除源文件夹
            if(!FileUtil.del(link.getSourcePath())){
                UI.appendTextAreaText(ControlEnum.TEXT_AREA_ERROR, "删除失败："+link.getSourcePath());
                AlertUtil.information("删除失败："+link.getSourcePath());
                return;
            }
            //组装cmd命令
            String cmd = getCmdByMode(link.getSourcePath(),link.getTargetPath(),link.getMode());
            //获取执行的返回结果
            String cmdRet = RuntimeUtil.execForStr(cmd);
            //判断是否链接成功
            boolean ret = cmdRet.contains("<<===>>");
            if (ret) {
                UI.appendTextAreaText(ControlEnum.TEXT_AREA_SUCCESS, "链接成功：\n" + cmdRet);
                AlertUtil.information("链接成功：\n" + cmdRet);
            } else {
                UI.appendTextAreaText(ControlEnum.TEXT_AREA_ERROR, "链接失败：\n" + cmdRet);
                AlertUtil.information("链接失败：\n" + cmdRet);
            }
        });
        return true;
    }
    
    /**
     * 解除软链接
     * @param link
     * @return
     */
    @Override
    protected boolean doUnMkLink(MkLink link) {
        try {
            // 使用fsutil命令删除软链接
            String cmd = "cmd /c fsutil reparsepoint delete \"" + link.getSourcePath() + "\"";
            String result = RuntimeUtil.execForStr(cmd);
            
            // 检查是否执行成功（fsutil成功时通常返回空字符串或成功信息）
            boolean success = result == null || result.trim().isEmpty() || !result.toLowerCase().contains("error");
            
            if (success) {
                UI.setDisable(false);
                UI.updateLabelText(ControlEnum.BTN_UNLINK,"取消软链接");
                UI.appendTextAreaText(ControlEnum.TEXT_AREA_SUCCESS,"取消软链接成功");
                AlertUtil.information("取消软链接成功！");
                return true;
            } else {
                UI.setDisable(false);
                UI.updateLabelText(ControlEnum.BTN_UNLINK,"取消软链接");
                UI.appendTextAreaText(ControlEnum.TEXT_AREA_SUCCESS,"删除软链接失败：" + result);
                AlertUtil.information("删除软链接失败：" + result);
                return false;
            }
        } catch (Exception e) {
            UI.setDisable(false);
            UI.updateLabelText(ControlEnum.BTN_UNLINK,"取消软链接");
            UI.updateLabelText(ControlEnum.TEXT_AREA_ERROR,"删除软链接时发生错误：" + e.getMessage());
            AlertUtil.information("删除软链接时发生错误：" + e.getMessage());
            return false;
        }
    }
}
