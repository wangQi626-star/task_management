package com.example.task_management.repository;

import com.example.task_management.entity.Report;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface ReportRepository extends JpaRepository<Report, Integer> {
    List<Report> findByStatus(Integer status);

    // 可以根据需要添加更多查询，比如通过 note_id 查找
    // List<Report> findByNote_id(Integer note_id);
}