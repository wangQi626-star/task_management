package com.example.task_management.repository;

import com.example.task_management.entity.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TaskRepository extends JpaRepository<Task, Integer> {

    @Query(value = "SELECT * FROM tasks WHERE user_id = ?1", nativeQuery = true)
    List<Task> findByUser_id(Integer user_id);

    // --- 新增：根据团队ID查询任务 ---
    @Query(value = "SELECT * FROM tasks WHERE team_id = ?1", nativeQuery = true)
    List<Task> findByTeam_id(Long team_id);

    @Query("select t from Task t where t.team_id in :teamIds")
    List<Task> findByTeamIds(@org.springframework.data.repository.query.Param("teamIds") List<Long> teamIds);

    @Query("select t from Task t where t.user_id = :userId and ((t.start_time between :start and :end) or (t.end_time between :start and :end) or (t.start_time <= :start and t.end_time >= :end))")
    List<Task> findByUserIdAndRange(@org.springframework.data.repository.query.Param("userId") Integer userId,
                                    @org.springframework.data.repository.query.Param("start") java.time.LocalDateTime start,
                                    @org.springframework.data.repository.query.Param("end") java.time.LocalDateTime end);

    @Query("select t from Task t where t.user_id = :userId and t.end_time is not null and t.status <> 2 and t.end_time between :start and :end")
    List<Task> findDueSoon(@org.springframework.data.repository.query.Param("userId") Integer userId,
                           @org.springframework.data.repository.query.Param("start") java.time.LocalDateTime start,
                           @org.springframework.data.repository.query.Param("end") java.time.LocalDateTime end);
}