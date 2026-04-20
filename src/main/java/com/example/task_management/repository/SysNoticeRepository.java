package com.example.task_management.repository;

import com.example.task_management.entity.SysNotice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.data.repository.query.Param;
import java.util.List;

@Repository
public interface SysNoticeRepository extends JpaRepository<SysNotice, Long> {

    // 使用原生 SQL 查询，避开 JPA 对方法名的自动解析
    @Query(value = "SELECT * FROM sys_notices ORDER BY create_time DESC LIMIT 5", nativeQuery = true)
    List<SysNotice> findLatestNotices();

    @Query("select n from SysNotice n where n.team_id is null or n.team_id in :teamIds order by n.create_time desc")
    List<SysNotice> findByTeamIdsOrGlobal(@Param("teamIds") List<Long> teamIds);
}