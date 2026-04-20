package com.example.task_management;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 事务管理系统启动类
 */
@SpringBootApplication // 删掉了括号里的 exclude 部分
public class TaskManagementApplication {

    public static void main(String[] args) {
        // 启动 Spring 应用上下文
        SpringApplication.run(TaskManagementApplication.class, args);

        System.out.println("========================================");
        System.out.println("事务管理系统后端启动成功！");
        System.out.println("后端接口地址: http://localhost:8080");
        System.out.println("========================================");
    }
}