package com.example.task_management.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "team_events")
public class TeamEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer event_id;

    private Long team_id;
    private String title;
    private String description;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime start_time;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime end_time;

    // 0: 待发布, 1: 进行中, 2: 已结束, 3: 已取消
    private Integer status;

    // 活动完成奖励积分（默认 0）
    private Integer points;

    // 参与人数上限（null 或 <=0 表示不限人数）
    private Integer max_participants;

    // 报名积分门槛（用户总积分需达到该值）
    private Integer min_points_required;

    // 进入限人数活动需扣除积分
    private Integer entry_fee_points;

    private Integer creator_id;

    @Column(updatable = false)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime create_time = LocalDateTime.now();

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime update_time = LocalDateTime.now();
}
