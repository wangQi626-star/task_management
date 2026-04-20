package com.example.task_management.repository;

import com.example.task_management.entity.TeamEventApplicant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TeamEventApplicantRepository extends JpaRepository<TeamEventApplicant, Integer> {

    @Query("select a from TeamEventApplicant a where a.event_id = :eventId")
    List<TeamEventApplicant> findByEventId(@Param("eventId") Integer eventId);

    @Query("select a from TeamEventApplicant a where a.event_id = :eventId and a.status = :status")
    List<TeamEventApplicant> findByEventIdAndStatus(@Param("eventId") Integer eventId, @Param("status") Integer status);

    @Query("select a from TeamEventApplicant a where a.event_id = :eventId and a.user_id = :userId")
    Optional<TeamEventApplicant> findByEventIdAndUserId(@Param("eventId") Integer eventId, @Param("userId") Integer userId);

    @Query("select a from TeamEventApplicant a where a.user_id = :userId and a.status = :status")
    List<TeamEventApplicant> findByUserIdAndStatus(@Param("userId") Integer userId, @Param("status") Integer status);
}
