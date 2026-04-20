package com.example.task_management.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "team_event_daily_checkins", 
       uniqueConstraints = @UniqueConstraint(columnNames = {"event_id", "user_id", "checkin_date"}))
public class TeamEventDailyCheckin {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "event_id")
    private Integer eventId;

    @Column(name = "user_id")
    private Integer userId;

    // 打卡日期
    @Column(name = "checkin_date")
    private LocalDate checkinDate;

    // 0: 未完成, 1: 已完成
    private Integer status = 0;

    // 是否获得积分（每天只能获得一次积分）
    @Column(name = "points_awarded")
    private Integer pointsAwarded = 0;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Column(name = "checkin_time")
    private LocalDateTime checkinTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Column(name = "create_time", updatable = false)
    private LocalDateTime createTime = LocalDateTime.now();
}
