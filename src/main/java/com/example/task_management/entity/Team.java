package com.example.task_management.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "teams")
@Data
public class Team {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long team_id; // 对应数据库 team_id [cite: 99]

    private String team_name; // 对应数据库 team_name [cite: 99]
    private Integer creator_id; // 对应数据库 creator_id [cite: 99]
    private Integer approval_status; // 对应数据库 approval_status [cite: 99]
    private String description; // 对应数据库 description [cite: 99]

    @Column(updatable = false)
    private LocalDateTime create_time = LocalDateTime.now(); // 对应数据库 create_time [cite: 99]
    private LocalDateTime update_time = LocalDateTime.now(); // 对应数据库 update_time [cite: 99]
}