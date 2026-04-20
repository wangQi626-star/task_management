package com.example.task_management.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@Data
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer user_id; // 对应 [cite: 103]

    private String username;
    private String password;
    private String role;
    private String nickname;
    private String avatar;
    private Integer privacy_level;
    private Integer status;
    private Integer points; // accumulated points from events/achievements

    @Column(updatable = false)
    private LocalDateTime create_time = LocalDateTime.now();
    private LocalDateTime update_time = LocalDateTime.now();
}