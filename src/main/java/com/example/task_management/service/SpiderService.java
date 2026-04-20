package com.example.task_management.service;

import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class SpiderService {

    private static final String LOGIN_URL = "http://jw.cqcst.edu.cn/cqdxcskjxy_jsxsd/"; // 登录页面
    private static final String VERIFY_CODE_URL = "http://jw.cqcst.edu.cn/cqdxcskjxy_jsxsd/verifycode.servlet";
    private static final String MAIN_URL = "http://jw.cqcst.edu.cn/cqdxcskjxy_jsxsd/framework/main.jsp";
    private static final String COURSE_URL = "http://jw.cqcst.edu.cn/cqdxcskjxy_jsxsd/xskb/xskb_list.do";

    // 模拟登录，获取Cookie
    public Map<String, String> login(String username, String password, String verifyCode) throws IOException {
        Connection.Response loginForm = Jsoup.connect(LOGIN_URL)
                .method(Connection.Method.GET)
                .execute();

        Map<String, String> cookies = loginForm.cookies();

        Connection.Response loginResponse = Jsoup.connect(LOGIN_URL)
                .data("USERNAME", username)
                .data("PASSWORD", password)
                .data("RANDOMCODE", verifyCode)
                .data("encoded", "")
                .cookies(cookies)
                .method(Connection.Method.POST)
                .execute();

        if (loginResponse.url().toString().contains("main.jsp")) {
            return loginResponse.cookies();
        } else {
            throw new IOException("登录失败");
        }
    }

    // 获取验证码图片
    public byte[] getVerifyCode() throws IOException {
        // 先访问登录页面获取 session
        Connection.Response loginForm = Jsoup.connect(LOGIN_URL)
                .method(Connection.Method.GET)
                .execute();
        
        // 使用获取到的 cookies 请求验证码
        Connection.Response response = Jsoup.connect(VERIFY_CODE_URL)
                .cookies(loginForm.cookies())
                .method(Connection.Method.GET)
                .ignoreContentType(true)
                .execute();
        return response.bodyAsBytes();
    }

    // 爬取课表
    public List<CourseInfo> getCourseTable(Map<String, String> cookies) throws IOException {
        Document courseDoc = Jsoup.connect(COURSE_URL)
                .cookies(cookies)
                .get();

        List<CourseInfo> courses = new ArrayList<>();

        // 解析课表表格
        Elements tableRows = courseDoc.select("table#kbtable tr");
        for (int i = 1; i < tableRows.size(); i++) {
            Element row = tableRows.get(i);
            Elements cells = row.select("td");

            for (int j = 1; j < cells.size(); j++) {
                Element cell = cells.get(j);
                Elements courseElements = cell.select(".kbcontent");

                for (Element courseElement : courseElements) {
                    String courseText = courseElement.text();
                    if (!courseText.isEmpty()) {
                        CourseInfo course = parseCourseInfo(courseText, j-1, i-1);
                        if (course != null) {
                            courses.add(course);
                        }
                    }
                }
            }
        }

        return courses;
    }

    // 解析课程信息
    private CourseInfo parseCourseInfo(String courseText, int dayOfWeek, int section) {
        String[] parts = courseText.split("\n");
        if (parts.length < 2) return null;

        CourseInfo course = new CourseInfo();
        course.setCourseName(parts[0].trim());
        course.setLocation(parts.length > 1 ? parts[1].trim() : "");
        course.setTeacher(parts.length > 2 ? parts[2].trim() : "");
        course.setDayOfWeek(dayOfWeek); // 0-6 对应周一到周日
        course.setSection(section + 1); // 1-12节

        return course;
    }

    // 课程信息类
    public static class CourseInfo {
        private String courseName;
        private String location;
        private String teacher;
        private int dayOfWeek; // 0-6
        private int section; // 1-12

        // getter和setter
        public String getCourseName() { return courseName; }
        public void setCourseName(String courseName) { this.courseName = courseName; }
        public String getLocation() { return location; }
        public void setLocation(String location) { this.location = location; }
        public String getTeacher() { return teacher; }
        public void setTeacher(String teacher) { this.teacher = teacher; }
        public int getDayOfWeek() { return dayOfWeek; }
        public void setDayOfWeek(int dayOfWeek) { this.dayOfWeek = dayOfWeek; }
        public int getSection() { return section; }
        public void setSection(int section) { this.section = section; }
    }

    // 获取星期对应中文
    public static String getWeekDay(int dayOfWeek) {
        String[] weekDays = {"周一", "周二", "周三", "周四", "周五", "周六", "周日"};
        return weekDays[dayOfWeek];
    }
}
