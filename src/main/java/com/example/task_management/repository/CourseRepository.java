package com.example.task_management.repository;

import com.example.task_management.entity.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface CourseRepository extends JpaRepository<Course, Long> {

    // 使用原生 SQL 查询，避开 JPA 对下划线方法名的错误解析
    @Query(value = "SELECT * FROM courses WHERE user_id = ?1", nativeQuery = true)
    List<Course> findByUser_id(Long user_id);
}