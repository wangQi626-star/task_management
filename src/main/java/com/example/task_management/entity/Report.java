package com.example.task_management.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "reports")
@Data
public class Report {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "report_id") // 映射数据库 report_id
    private Integer id;

    @Column(name = "reporter_id")
    private Integer reporter_id;

    @Column(name = "note_id")
    private Integer note_id;

    @Column(name = "target_type")
    private String target_type;

    @Column(name = "target_id")
    private Integer target_id;

    private String reason;
    private Integer status;

    @Column(name = "create_time", updatable = false)
    private LocalDateTime create_time = LocalDateTime.now();
}