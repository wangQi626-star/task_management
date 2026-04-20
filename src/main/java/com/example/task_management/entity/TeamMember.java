package com.example.task_management.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

// 修改后的 src/main/java/com/example/task_management/entity/TeamMember.java
@Data
@Entity
@Table(name = "team_members")
public class TeamMember {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "team_id")
    private Long team_id;

    @Column(name = "user_id")
    private Integer user_id;

    // 0: 待审核, 1: 已加入, 2: 已拒绝/已移除，可重新申请
    private Integer status;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Column(name = "join_time")
    private LocalDateTime join_time = LocalDateTime.now();
}