package com.example.task_management.repository;

import com.example.task_management.entity.TeamMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface TeamMemberRepository extends JpaRepository<TeamMember, Integer> {

    @Query(value = "SELECT * FROM team_members WHERE team_id = ?1 AND status = ?2", nativeQuery = true)
    List<TeamMember> findPendingMembers(Integer teamId, Integer status);

    // 请务必确认这里写的是 creator_id 而不是 leader_id
    @Query(value = "SELECT team_id FROM teams WHERE creator_id = ?1 LIMIT 1", nativeQuery = true)
    Integer findTeamIdByLeaderId(Integer creatorId);

    // 多团队：获取组长创建的所有团队ID
    @Query(value = "SELECT team_id FROM teams WHERE creator_id = ?1", nativeQuery = true)
    List<Long> findTeamIdsByLeaderId(Integer creatorId);

    // 多团队：按团队集合和状态查询成员
    @Query(value = "SELECT * FROM team_members WHERE team_id IN (:teamIds) AND status = :status", nativeQuery = true)
    List<TeamMember> findByTeamIdsAndStatus(@Param("teamIds") List<Long> teamIds,
                                            @Param("status") Integer status);

    @Query(value = "SELECT * FROM team_members WHERE team_id = ?1 AND user_id = ?2 LIMIT 1", nativeQuery = true)
    Optional<TeamMember> findByTeamIdAndUserId(Long teamId, Integer userId);

    // 获取用户所在的所有团队（status=1表示已加入）
    @Query(value = "SELECT * FROM team_members WHERE user_id = ?1 AND status = 1", nativeQuery = true)
    List<TeamMember> findByUserIdAndStatus(Integer userId);
}