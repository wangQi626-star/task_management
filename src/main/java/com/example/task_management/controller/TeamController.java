package com.example.task_management.controller;

import com.example.task_management.entity.Team;
import com.example.task_management.entity.TeamMember;
import com.example.task_management.entity.Report;
import com.example.task_management.repository.TeamMemberRepository;
import com.example.task_management.repository.TeamRepository;
import com.example.task_management.repository.ReportRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional; // 导入事务注解
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/teams")
@CrossOrigin
public class TeamController {

    @Autowired
    private TeamRepository teamRepository;

    @Autowired
    private TeamMemberRepository memberRepository;

    @Autowired
    private ReportRepository reportRepository;

    @PostMapping("/add")
    @Transactional // 保证团队和成员要么同时成功，要么同时失败
    public Team createTeam(@RequestBody Team team) {
        // 1. 保存团队信息
        if (team.getApproval_status() == null) {
            team.setApproval_status(0); // 默认待审批，便于管理员列表显示
        }
        team.setCreate_time(LocalDateTime.now());
        team.setUpdate_time(LocalDateTime.now());
        Team savedTeam = teamRepository.save(team);

        // 2. 关键步骤：创建者自动成为团队成员（管理员）
        TeamMember member = new TeamMember();
        member.setTeam_id(savedTeam.getTeam_id());
        member.setUser_id(team.getCreator_id()); // 使用前端传来的创建者ID
        member.setStatus(1); // 1 代表已加入/管理员
        member.setJoin_time(LocalDateTime.now());
        memberRepository.save(member);

        return savedTeam;
    }

    // 获取“我的团队”列表
    @GetMapping("/my/{userId}")
    public List<Team> getMyTeams(@PathVariable Integer userId) {
        // 这里需要你在 TeamRepository 中写一个自定义查询，稍后看下一步
        return teamRepository.findTeamsByUserId(userId);
    }

    @GetMapping("/all")
    public List<Team> getAllTeams() {
        // 使用 stream 过滤出已通过审批的团队，防止未审批的团队出现在发现列表
        return teamRepository.findAll().stream()
                .filter(t -> t.getApproval_status() != null && t.getApproval_status() == 1)
                .toList();
    }

    @GetMapping("/{teamId}")
    public ResponseEntity<Team> getTeamById(@PathVariable Long teamId) {
        return teamRepository.findById(teamId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    // 退出团队接口
    @DeleteMapping("/exit")
    public ResponseEntity<?> exitTeam(@RequestParam Long team_id, @RequestParam Integer user_id) {
        try {
            // 查找用户在该团队中的成员记录
            Optional<TeamMember> teamMember = memberRepository.findByTeamIdAndUserId(team_id, user_id);
            // 如果找到记录，则删除
            if (teamMember.isPresent()) {
                memberRepository.delete(teamMember.get());
                System.out.println("用户退出团队成功：team_id=" + team_id + ", user_id=" + user_id);
                return ResponseEntity.ok().build();
            } else {
                System.out.println("用户不在该团队中：team_id=" + team_id + ", user_id=" + user_id);
                return ResponseEntity.badRequest().body("用户不在该团队中");
            }
        } catch (Exception e) {
            System.out.println("用户退出团队失败：team_id=" + team_id + ", user_id=" + user_id);
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("退出团队失败");
        }
    }

    @PostMapping("/join")
    public ResponseEntity<?> joinTeam(@RequestBody TeamMember request) {
        Long teamId = request.getTeam_id();
        Integer userId = request.getUser_id();

        if (teamId == null || userId == null) {
            return ResponseEntity.badRequest().body("team_id and user_id are required");
        }

        if (!teamRepository.existsById(teamId)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Team not found");
        }

        // 处理重复申请：只有待审核(0)或已加入(1)阻止重复；被拒(2)允许重新申请
        return memberRepository.findByTeamIdAndUserId(teamId, userId)
                .map(existing -> {
                    Integer status = existing.getStatus();
                    if (status != null && (status == 0 || status == 1)) {
                        return ResponseEntity.status(HttpStatus.CONFLICT).body("Already applied or joined");
                    }
                    // 允许重新申请：重置状态与申请时间
                    existing.setStatus(0);
                    existing.setJoin_time(LocalDateTime.now());
                    TeamMember saved = memberRepository.save(existing);
                    return ResponseEntity.ok(saved);
                })
                .orElseGet(() -> {
                    TeamMember member = new TeamMember();
                    member.setTeam_id(teamId);
                    member.setUser_id(userId);
                    member.setStatus(0);
                    member.setJoin_time(LocalDateTime.now());
                    TeamMember saved = memberRepository.save(member);
                    return ResponseEntity.ok(saved);
                });
    }

    @PostMapping("/report")
    public ResponseEntity<?> reportTeam(@RequestBody ReportTeamRequest request) {
        if (request.team_id == null || request.reporter_id == null) {
            return ResponseEntity.badRequest().body("team_id and reporter_id are required");
        }
        if (!teamRepository.existsById(request.team_id)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Team not found");
        }

        Report report = new Report();
        report.setTarget_type("TEAM");
        report.setTarget_id(request.team_id.intValue());
        report.setReporter_id(request.reporter_id);
        report.setReason(request.reason);
        report.setStatus(0);
        report.setNote_id(null);
        reportRepository.save(report);
        return ResponseEntity.ok().build();
    }

    public static class ReportTeamRequest {
        public Long team_id;
        public Integer reporter_id;
        public String reason;
    }


}