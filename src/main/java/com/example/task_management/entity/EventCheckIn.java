package com.example.task_management.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "event_checkins", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"event_id", "user_id", "checkin_date"})
})
public class EventCheckIn {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long event_id;
    private Long user_id;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate checkin_date;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime create_time = LocalDateTime.now();
}
