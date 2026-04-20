package com.example.task_management.controller;

import com.example.task_management.entity.User;
import com.example.task_management.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*", maxAge = 3600)
public class AuthController {

    @Autowired
    private UserRepository userRepository;

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody User loginUser) {
        Map<String, Object> response = new HashMap<>();

        // 1. 根据用户名从数据库查找用户
        User dbUser = userRepository.findByUsername(loginUser.getUsername());

        // 2. 逻辑判断：用户是否存在
        if (dbUser == null) {
            throw new RuntimeException("用户不存在");
        }

        // 3. 逻辑判断：密码是否正确 (目前是明文对比)
        if (dbUser.getPassword().equals(loginUser.getPassword())) {
            response.put("code", 200);
            response.put("msg", "登录成功");
            response.put("data", dbUser); // 将用户信息返回给前端
            return response;
        } else {
            throw new RuntimeException("密码错误");
        }
    }

    // 在 AuthController 类中增加此方法
    @PutMapping("/updateUser")
    public User updateUser(@RequestBody User user) {
        User dbUser = userRepository.findById(user.getUser_id()).orElseThrow();
        dbUser.setNickname(user.getNickname());
        dbUser.setAvatar(user.getAvatar());
        dbUser.setPrivacy_level(user.getPrivacy_level());
        return userRepository.save(dbUser);
    }

    @PostMapping("/register")
    public User register(@RequestBody User user) {
        String username = user.getUsername() == null ? "" : user.getUsername().trim();
        String password = user.getPassword() == null ? "" : user.getPassword().trim();

        if (username.isEmpty()) {
            throw new RuntimeException("用户名不能为空");
        }
        if (password.isEmpty()) {
            throw new RuntimeException("密码不能为空");
        }

        // 简单校验：判断用户名是否已存在
        if (userRepository.findByUsername(username) != null) {
            throw new RuntimeException("用户名已存在");
        }

        user.setUsername(username);
        user.setPassword(password);

        // 设置默认值
        user.setStatus(1);
        if (user.getRole() == null) {
            user.setRole("USER");
        }
        if (user.getNickname() == null || user.getNickname().trim().isEmpty()) {
            user.setNickname(username);
        } else {
            user.setNickname(user.getNickname().trim());
        }
        if (user.getPoints() == null) {
            user.setPoints(0);
        }
        if (user.getPrivacy_level() == null) {
            user.setPrivacy_level(0);
        }
        // 保存到数据库
        return userRepository.save(user);
    }

    // 根据用户ID获取用户信息
    @GetMapping("/user/{userId}")
    public User getUserById(@PathVariable Integer userId) {
        return userRepository.findByUserId(userId).orElseThrow(() -> new RuntimeException("用户不存在"));
    }
}