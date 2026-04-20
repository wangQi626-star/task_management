package com.example.task_management.controller;

import com.example.task_management.entity.Note;
import com.example.task_management.entity.Report;
import com.example.task_management.entity.User;
import com.example.task_management.repository.NoteRepository;
import com.example.task_management.repository.ReportRepository;
import com.example.task_management.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/notes")
@CrossOrigin
public class NoteController {

    @Autowired
    private NoteRepository noteRepository;

    @Autowired
    private ReportRepository reportRepository;

    @Autowired
    private UserRepository userRepository;

    /**
     * 获取指定用户的笔记 (按时间倒序)
     */
    @GetMapping("/user/{userId}")
    public List<Note> getNotes(@PathVariable Integer userId) {
        List<Note> notes = noteRepository.findAllByUser_idOrderByCreateTimeDesc(userId);
        fillUserInfo(notes);
        return notes;
    }

    /**
     * 获取所有笔记 (管理员或公共展示使用)
     */
    @GetMapping("/all")
    public List<Note> getAllNotes() {
        List<Note> notes = noteRepository.findAll();
        fillUserInfo(notes);
        return notes;
    }

    private void fillUserInfo(List<Note> notes) {
        notes.forEach(note -> {
            if (note.getUser_id() != null) {
                User user = userRepository.findById(note.getUser_id()).orElse(null);
                note.setUser(user);
            }
        });
    }

    /**
     * 新增笔记接口 (对应前端的 /notes/add)
     */
    @PostMapping("/add")
    public Note addNote(@RequestBody Note note) {
        // 确保点击量初始为0，ID由数据库生成（前端传来的ID应为null）
        note.setClicks(0);
        return noteRepository.save(note);
    }

    /**
     * 更新笔记接口 (对应前端的 /notes/save)
     */
    @PostMapping("/save")
    public Note saveNote(@RequestBody Note note) {
        return noteRepository.save(note);
    }

    /**
     * 获取笔记详情（用于管理员查看举报内容等）
     */
    @GetMapping("/{id}")
    public Note getNoteById(@PathVariable Integer id) {
        return noteRepository.findById(id).orElse(null);
    }

    /**
     * 用户自行删除笔记
     */
    @DeleteMapping("/{id}")
    public void deleteNote(@PathVariable Integer id) {
        noteRepository.deleteById(id);
    }

    /**
     * 增加阅读量
     */
    @PostMapping("/click/{id}")
    public void addClick(@PathVariable Integer id) {
        noteRepository.findById(id).ifPresent(note -> {
            note.setClicks((note.getClicks() == null ? 0 : note.getClicks()) + 1);
            noteRepository.save(note);
        });
    }

    /**
     * 用户提交举报
     */
    // NoteController.java 中的举报方法

    @PostMapping("/report")
    public Report submitReport(@RequestBody Report report) {
        report.setStatus(0); // 0: 未处理
        report.setTarget_type("NOTE");

        // 👈 核心修复：将 note_id 的值赋给数据库要求的 target_id 字段
        // 假设你的 Report 实体类已经添加了 target_id 属性（见下一步）
        report.setTarget_id(report.getNote_id());

        return reportRepository.save(report);
    }
}