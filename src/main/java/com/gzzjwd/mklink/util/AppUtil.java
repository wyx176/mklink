package com.gzzjwd.mklink.util;

import java.io.IOException;
import java.util.Properties;

/**
 * @Author: wyx
 * @Date: 2023/8/24 15:50
 */
public class AppUtil {
    public static String getAppVersion() {
        String appVersion = null;
        if (null == appVersion) {
            Properties properties = new Properties();
            try {
                properties.load(AppUtil.class.getClassLoader().getResourceAsStream("app.properties"));
                if (!properties.isEmpty()) {
                    appVersion = properties.getProperty("app.version");
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        return appVersion;
    }
}
