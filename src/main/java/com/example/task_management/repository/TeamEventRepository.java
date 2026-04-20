package com.example.task_management.repository;

import com.example.task_management.entity.TeamEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface TeamEventRepository extends JpaRepository<TeamEvent, Integer> {

    @Query("select e from TeamEvent e where e.team_id = :teamId")
    List<TeamEvent> findByTeamId(@Param("teamId") Long teamId);

    @Query("select e from TeamEvent e where e.team_id = :teamId and e.status = 1 and (e.end_time is null or e.end_time > :now)")
    List<TeamEvent> findActiveByTeamId(@Param("teamId") Long teamId, @Param("now") LocalDateTime now);

    @Query("select e from TeamEvent e where e.creator_id = :creatorId")
    List<TeamEvent> findByCreatorId(@Param("creatorId") Integer creatorId);
}
