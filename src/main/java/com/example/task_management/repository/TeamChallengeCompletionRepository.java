package com.example.task_management.repository;

import com.example.task_management.entity.TeamChallengeCompletion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TeamChallengeCompletionRepository extends JpaRepository<TeamChallengeCompletion, Long> {
    Optional<TeamChallengeCompletion> findByTaskIdAndUserId(Integer taskId, Integer userId);

    List<TeamChallengeCompletion> findByUserIdAndTaskIdIn(Integer userId, List<Integer> taskIds);
}