module com.exam {
    requires javafx.base;
    requires javafx.graphics;
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires java.desktop;
    requires mysql.connector.j;
    requires jbcrypt;
    requires javafx.swing;
    requires webcam.capture;
    requires java.net.http;

    opens com.exam to javafx.fxml;
    opens com.exam.controller to javafx.fxml;
    opens com.exam.model to javafx.base;

    exports com.exam;
    exports com.exam.controller;
    exports com.exam.model;
    exports com.exam.service;
    exports com.exam.dao;
    exports com.exam.util;
}

