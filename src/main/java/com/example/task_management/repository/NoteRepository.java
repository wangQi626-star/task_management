package com.example.task_management.repository;

import com.example.task_management.entity.Note;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface NoteRepository extends JpaRepository<Note, Integer> {

    // 修复方案：直接使用 SELECT *。
    // Hibernate 会自动把数据库的 note_id 映射到 Entity 的 id 字段上
    @Query(value = "SELECT * FROM notes WHERE user_id = ?1 ORDER BY create_time DESC", nativeQuery = true)
    List<Note> findAllByUser_idOrderByCreateTimeDesc(Integer user_id);
}