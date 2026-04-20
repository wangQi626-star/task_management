package com.example.task_management.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
@Entity
@Table(name = "tasks")
public class Task {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer task_id;
    private Integer user_id;
    private Long team_id; // 可选：团队挑战任务所属团队
    private String title;
    private String description;
    private Integer priority; // 3:紧急 2:重要 1:一般（数值越大越紧急）
    private Integer status;   // 0:待开始 1:进行中 2:已完成
    private String tag;       // 标签/类型（支持自定义）
    private Integer challenge_points; // 团队挑战固定积分（由管理员统一配置）

    // 重复规则：once、daily、weekday、weekend、weekly-1、weekly-2...
    private String repeat_rule;

    // 重复类型：none、daily、weekly...（新字段，兼容 repeat_rule）
    private String repeat_type;

    // 上次完成日期/时间（用于周期性任务的每日刷新）
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate last_completed_date;
    @JsonFormat(pattern = "HH:mm:ss")
    private LocalTime last_completed_time;

    // 截止前多少分钟提醒（默认 60 分钟）
    private Integer remind_minutes_before;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime start_time;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime end_time;

//    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
//    private LocalDateTime start_time;
//
//    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
//    private LocalDateTime end_time;

    @PrePersist
    protected void onCreate() {
        if (this.status == null) this.status = 0;
        if (this.priority == null) this.priority = 3;
        if (this.repeat_rule == null) this.repeat_rule = "once";
        if (this.repeat_type == null) this.repeat_type = this.repeat_rule;
        if (this.remind_minutes_before == null) this.remind_minutes_before = 60;
        if (this.challenge_points == null) this.challenge_points = 0;
    }
}