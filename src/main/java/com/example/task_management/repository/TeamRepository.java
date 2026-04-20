package com.example.task_management.repository;

import com.example.task_management.entity.Team;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface TeamRepository extends JpaRepository<Team, Long> {

    // 联表查询：根据用户ID找到该用户已加入(status=1)的团队详情
    @Query(value = "SELECT t.* FROM teams t JOIN team_members tm ON t.team_id = tm.team_id " +
            "WHERE tm.user_id = ?1 AND tm.status = 1 AND t.approval_status = 1", nativeQuery = true)
    List<Team> findTeamsByUserId(Integer userId);
}