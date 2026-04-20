package com.example.task_management.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "team_event_applicants")
public class TeamEventApplicant {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    private Integer event_id;
    private Integer user_id;

    // 0: 待审, 1: 通过, 2: 拒绝, 3: 完成
    private Integer status;

    private Integer points;

    @Column(name = "deducted_points")
    private Integer deducted_points;

    @Column(updatable = false)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime apply_time = LocalDateTime.now();

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime finish_time;
}
