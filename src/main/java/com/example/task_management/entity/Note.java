package com.example.task_management.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "notes")
@Data
public class Note {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "note_id")
    private Long id;

    private String title;
    private String content;
    private Integer user_id;
    private Integer privacy_level;
    private Integer clicks;

    @Column(updatable = false)
    private LocalDateTime create_time = LocalDateTime.now();

    @Transient
    private User user;
}