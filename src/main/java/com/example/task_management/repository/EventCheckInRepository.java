package com.example.task_management.repository;

import com.example.task_management.entity.EventCheckIn;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface EventCheckInRepository extends JpaRepository<EventCheckIn, Long> {

    @Query("select c from EventCheckIn c where c.event_id = :eventId and c.user_id = :userId")
    List<EventCheckIn> findByEventIdAndUserId(@Param("eventId") Long eventId, @Param("userId") Long userId);

    @Query("select count(c) from EventCheckIn c where c.event_id = :eventId and c.user_id = :userId")
    Long countByEventIdAndUserId(@Param("eventId") Long eventId, @Param("userId") Long userId);

    @Query("select c from EventCheckIn c where c.event_id = :eventId and c.user_id = :userId and c.checkin_date = :date")
    EventCheckIn findByEventIdAndUserIdAndCheckinDate(@Param("eventId") Long eventId, @Param("userId") Long userId, @Param("date") LocalDate date);
}
