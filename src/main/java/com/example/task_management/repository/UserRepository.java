package com.example.task_management.repository;

import com.example.task_management.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Integer> {
    User findByUsername(String username);
    
    @Query("select u from User u where u.user_id = :userId")
    Optional<User> findByUserId(@Param("userId") Integer userId);
}