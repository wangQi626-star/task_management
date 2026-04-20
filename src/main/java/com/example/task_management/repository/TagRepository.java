package com.example.task_management.repository;

import com.example.task_management.entity.Tag;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface TagRepository extends JpaRepository<Tag, Integer> {
    @Query(value = "SELECT * FROM tags WHERE user_id = ?1", nativeQuery = true)
    List<Tag> findByUserId(Integer userId);
}