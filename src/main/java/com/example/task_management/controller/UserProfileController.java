package com.example.task_management.controller;

import com.example.task_management.entity.User;
import com.example.task_management.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.File;
import java.util.UUID;

@RestController
@RequestMapping("/api/user/profile")
@CrossOrigin
public class UserProfileController {

    @Autowired private UserRepository userRepository;

    @Value("${file.upload-path}")
    private String uploadPath;

    // 1. 更新基础资料及隐私设置
    @PutMapping("/update")
    public User updateProfile(@RequestBody User user) {
        User existingUser = userRepository.findById(user.getUser_id()).orElseThrow();
        existingUser.setNickname(user.getNickname());
        existingUser.setPrivacy_level(user.getPrivacy_level());
        return userRepository.save(existingUser);
    }

    // 2. 头像上传
    @PostMapping("/avatar/{userId}")
    public String uploadAvatar(@PathVariable Integer userId, @RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) return "文件为空";

        try {
            // 创建文件夹
            File dir = new File(uploadPath);
            if (!dir.exists()) dir.mkdirs();

            // 生成唯一文件名
            String fileName = UUID.randomUUID() + "_" + file.getOriginalFilename();
            File dest = new File(uploadPath + fileName);
            file.transferTo(dest);

            // 更新数据库
            User user = userRepository.findById(userId).orElseThrow();
            user.setAvatar(fileName); // 存文件名
            userRepository.save(user);

            return fileName;
        } catch (Exception e) {
            return "上传失败: " + e.getMessage();
        }
    }
}