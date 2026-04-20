package com.example.task_management.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "courses")
@Data
public class Course {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long course_id;

    private Long user_id;
    private String course_name;
    private String location;
    private String week;        // 对应你的 "周一", "周三"
    private String start_time;  // 对应你的开始节次/时间
    private String end_time;    // 对应你的结束节次/时间

    @Column(updatable = false)
    private LocalDateTime create_time = LocalDateTime.now();
}