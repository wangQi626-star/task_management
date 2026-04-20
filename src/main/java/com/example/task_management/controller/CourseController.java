package com.example.task_management.controller;

import com.example.task_management.entity.Course;
import com.example.task_management.repository.CourseRepository;
import com.example.task_management.service.SpiderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/courses")
@CrossOrigin
public class CourseController {

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private SpiderService spiderService;

    @GetMapping("/user/{userId}")
    public List<Course> getCourses(@PathVariable Long userId) {
        return courseRepository.findByUser_id(userId);
    }

    @PostMapping("/add")
    public Course addCourse(@RequestBody Course course) {
        return courseRepository.save(course);
    }

    @DeleteMapping("/{id}")
    public void deleteCourse(@PathVariable Long id) {
        courseRepository.deleteById(id);
    }

    // 获取验证码
    @GetMapping("/verify-code")
    public ResponseEntity<byte[]> getVerifyCode() {
        try {
            byte[] verifyCode = spiderService.getVerifyCode();
            return ResponseEntity.ok().header("Content-Type", "image/jpeg").body(verifyCode);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // 导入学校课表
    @PostMapping("/import")
    public ResponseEntity<?> importCourse(@RequestBody Map<String, Object> request) {
        try {
            String username = (String) request.get("username");
            String password = (String) request.get("password");
            String verifyCode = (String) request.get("verifyCode");
            Long userId = Long.parseLong(request.get("userId").toString());

            // 登录获取Cookie
            Map<String, String> cookies = spiderService.login(username, password, verifyCode);

            // 爬取课表
            List<SpiderService.CourseInfo> courseInfos = spiderService.getCourseTable(cookies);

            // 清空用户原有课表
            List<Course> existingCourses = courseRepository.findByUser_id(userId);
            courseRepository.deleteAll(existingCourses);

            // 保存新课表
            for (SpiderService.CourseInfo info : courseInfos) {
                Course course = new Course();
                course.setCourse_name(info.getCourseName());
                course.setLocation(info.getLocation());
                course.setWeek(SpiderService.getWeekDay(info.getDayOfWeek()));
                course.setStart_time(String.valueOf(info.getSection()));
                course.setEnd_time(String.valueOf(info.getSection()));
                course.setUser_id(userId);
                courseRepository.save(course);
            }

            return ResponseEntity.ok().body("导入成功，共导入 " + courseInfos.size() + " 门课程");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("导入失败：" + e.getMessage());
        }
    }
}
