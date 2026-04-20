package com.example.task_management.repository;

import com.example.task_management.entity.AdminCommonTag;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AdminCommonTagRepository extends JpaRepository<AdminCommonTag, Integer> {
    List<AdminCommonTag> findAllByOrderBySortOrderAscIdAsc();
    Optional<AdminCommonTag> findByTagName(String tagName);
}