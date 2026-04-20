package com.example.task_management.repository;

import com.example.task_management.entity.TeamEventDailyCheckin;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface TeamEventDailyCheckinRepository extends JpaRepository<TeamEventDailyCheckin, Integer> {

    // 查询用户在指定日期的打卡记录
    Optional<TeamEventDailyCheckin> findByEventIdAndUserIdAndCheckinDate(Integer eventId, Integer userId, LocalDate checkinDate);

    // 查询用户在活动中的所有打卡记录
    List<TeamEventDailyCheckin> findByEventIdAndUserId(Integer eventId, Integer userId);

    // 查询活动的所有打卡记录
    List<TeamEventDailyCheckin> findByEventId(Integer eventId);

    // 查询用户在活动中的总打卡天数
    @Query("SELECT COUNT(c) FROM TeamEventDailyCheckin c WHERE c.eventId = :eventId AND c.userId = :userId AND c.status = 1")
    Long countCompletedDaysByEventIdAndUserId(@Param("eventId") Integer eventId, @Param("userId") Integer userId);

    // 查询用户在活动中获得的总积分
    @Query("SELECT COALESCE(SUM(c.pointsAwarded), 0) FROM TeamEventDailyCheckin c WHERE c.eventId = :eventId AND c.userId = :userId")
    Integer sumPointsByEventIdAndUserId(@Param("eventId") Integer eventId, @Param("userId") Integer userId);

    @Query("SELECT COALESCE(SUM(c.pointsAwarded), 0) FROM TeamEventDailyCheckin c WHERE c.eventId = :eventId AND c.status = 1")
    Integer sumPointsByEventId(@Param("eventId") Integer eventId);

    // 查询活动的所有参与者的总积分排名
    @Query(value = "SELECT user_id, SUM(points_awarded) as total_points, COUNT(*) as total_days " +
            "FROM team_event_daily_checkins " +
            "WHERE event_id = :eventId AND status = 1 " +
            "GROUP BY user_id " +
            "ORDER BY total_points DESC", nativeQuery = true)
    List<Object[]> findRankingByEventId(@Param("eventId") Integer eventId);

        @Query(value = "SELECT COALESCE(SUM(c.points_awarded), 0) " +
            "FROM team_event_daily_checkins c " +
            "JOIN team_events e ON c.event_id = e.event_id " +
            "WHERE e.team_id = :teamId AND c.user_id = :userId AND c.status = 1", nativeQuery = true)
        Integer sumPointsByTeamIdAndUserId(@Param("teamId") Long teamId, @Param("userId") Integer userId);
}
