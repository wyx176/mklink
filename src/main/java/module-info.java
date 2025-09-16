module com.gzzjwd.mklink {
    requires cn.hutool.core;
    requires cn.hutool.http;
    requires java.sql;
    requires javafx.controls;
    requires javafx.fxml;
    
    // 允许在运行时访问此模块中的类
    opens com.gzzjwd.mklink to javafx.fxml;
    opens com.gzzjwd.mklink.controller to javafx.fxml;
    opens com.gzzjwd.mklink.domain to javafx.fxml;
    opens com.gzzjwd.mklink.util to javafx.fxml;
    opens com.gzzjwd.mklink.enums to javafx.fxml;
    opens com.gzzjwd.mklink.service to javafx.fxml;
    opens com.gzzjwd.mklink.service.impl to javafx.fxml;
    
    // 开放资源包访问权限
    opens i18n to javafx.fxml;

    exports com.gzzjwd.mklink;
    exports com.gzzjwd.mklink.controller;
    exports com.gzzjwd.mklink.domain;
    exports com.gzzjwd.mklink.enums;
    exports com.gzzjwd.mklink.service;
    exports com.gzzjwd.mklink.service.impl;
    exports com.gzzjwd.mklink.util;
}
