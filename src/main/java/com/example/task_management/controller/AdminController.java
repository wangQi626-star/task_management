package com.example.task_management.controller;

import com.example.task_management.entity.*;
import com.example.task_management.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.WeekFields;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin")
@CrossOrigin
public class AdminController {

    @Autowired private UserRepository userRepository;
    @Autowired private NoteRepository noteRepository;
    @Autowired private TeamRepository teamRepository;
    @Autowired private TeamMemberRepository teamMemberRepository;
    @Autowired private SysNoticeRepository noticeRepository;
    @Autowired private ReportRepository reportRepository;
    @Autowired private TaskRepository taskRepository;
    @Autowired private TeamEventRepository teamEventRepository;
    @Autowired private TeamEventDailyCheckinRepository dailyCheckinRepository;
    @Autowired private AdminCommonTagRepository adminCommonTagRepository;
    @Autowired private SystemConfigRepository systemConfigRepository;

    private static final String CHALLENGE_FIXED_POINTS_KEY = "challenge.fixed.points";

    /**
     * 看板数据（只返回统计、任务分布、团队活跃度排行，不再夹杂趋势切换逻辑）
     */
    @GetMapping("/dashboard/stats")
    public Map<String, Object> getDashboardStats(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        Map<String, Object> map = new HashMap<>();

        List<Team> activeTeams = teamRepository.findAll().stream()
                .filter(t -> t.getApproval_status() != null && t.getApproval_status() == 1)
                .collect(Collectors.toList());
        Set<Long> activeTeamIds = activeTeams.stream().map(Team::getTeam_id).collect(Collectors.toSet());

        map.put("userCount", userRepository.count());
        map.put("teamCount", activeTeams.size());
        map.put("noteCount", noteRepository.count());

        // 兼容旧前端字段（周趋势默认值）
        map.put("activeData", buildWeekTrend(LocalDate.now().getYear(), isoWeek(LocalDate.now())).get("data"));

        List<Task> allTasks = taskRepository.findAll();
        List<Task> visibleTasks = allTasks.stream()
                .filter(task -> task.getTeam_id() == null || activeTeamIds.contains(task.getTeam_id()))
                .toList();

        LocalDateTime parsedStart = null;
        LocalDateTime parsedEnd = null;
        if (startDate != null && endDate != null) {
            try {
                parsedStart = LocalDateTime.parse(startDate + "T00:00:00");
                parsedEnd = LocalDateTime.parse(endDate + "T23:59:59");
            } catch (Exception ignored) {
                parsedStart = null;
                parsedEnd = null;
            }
        }
        final LocalDateTime rangeStart = parsedStart;
        final LocalDateTime rangeEnd = parsedEnd;

        List<Task> filteredTasks = visibleTasks;
        if (rangeStart != null && rangeEnd != null) {
            filteredTasks = visibleTasks.stream()
                    .filter(task -> inRange(task.getStart_time(), task.getEnd_time(), rangeStart, rangeEnd))
                    .toList();
        }

        int completedCount = 0;
        int pendingCount = 0;
        int overdueCount = 0;
        LocalDateTime now = LocalDateTime.now();

        for (Task task : filteredTasks) {
            Integer status = task.getStatus() == null ? 0 : task.getStatus();
            if (status == 2) {
                completedCount++;
            } else if (status == 1) {
                pendingCount++;
            } else {
                if (task.getEnd_time() != null && task.getEnd_time().isBefore(now)) {
                    overdueCount++;
                } else {
                    pendingCount++;
                }
            }
        }

        List<Map<String, Object>> pieData = new ArrayList<>();
        pieData.add(createPieItem("已完成", completedCount));
        pieData.add(createPieItem("未完成", pendingCount));
        pieData.add(createPieItem("已超时", overdueCount));
        map.put("taskStatusData", pieData);

        // 团队活跃度：按固定公式计算并排序（不使用随机值）
        List<TeamRankItem> rankItems = activeTeams.stream()
            .map(team -> new TeamRankItem(team.getTeam_name(), calculateTeamActivity(team.getTeam_id(), rangeStart, rangeEnd)))
                .sorted(Comparator.comparingInt(TeamRankItem::score).reversed()
                        .thenComparing(TeamRankItem::teamName))
                .toList();

        map.put("teamRankNames", rankItems.stream().map(TeamRankItem::teamName).toList());
        map.put("teamRankValues", rankItems.stream().map(TeamRankItem::score).toList());
        return map;
    }

    /**
     * 月访问趋势（按年份）
     */
    @GetMapping("/dashboard/trend/month")
    public Map<String, Object> getMonthTrend(@RequestParam(required = false) Integer year) {
        int y = year == null ? LocalDate.now().getYear() : year;
        return buildMonthTrend(y);
    }

    /**
     * 周访问趋势（按某年某周）
     */
    @GetMapping("/dashboard/trend/week")
    public Map<String, Object> getWeekTrend(@RequestParam(required = false) Integer year,
                                            @RequestParam(required = false) Integer week) {
        LocalDate now = LocalDate.now();
        int y = year == null ? now.getYear() : year;
        int w = week == null ? isoWeek(now) : week;
        return buildWeekTrend(y, w);
    }

    /**
     * 团队活跃度计算逻辑说明
     */
    @GetMapping("/dashboard/team-activity-logic")
    public Map<String, Object> getTeamActivityLogic() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("formula", "活跃度 = min(100, 正式成员数*5 + 团队挑战完成数*4 + 团队挑战进行中数*2 + 活动打卡次数*2 + 进行中活动数*3)");
        map.put("basis", List.of(
                "仅统计审批通过团队（approval_status=1）",
                "正式成员数来自 team_members.status=1",
                "团队挑战来自 tasks.team_id，按 status 区分完成/进行中",
                "活动打卡次数来自 team_event_daily_checkins.status=1",
                "进行中活动来自 team_events.status=1"
        ));
        return map;
    }

    /**
     * 常用标签管理
     */
    @GetMapping("/common-tags")
    public List<AdminCommonTag> getCommonTags() {
        return adminCommonTagRepository.findAllByOrderBySortOrderAscIdAsc();
    }

    @PostMapping("/common-tags")
    public AdminCommonTag createCommonTag(@RequestBody CommonTagUpsert req) {
        if (req == null || req.tagName() == null || req.tagName().isBlank()) {
            throw new RuntimeException("标签名不能为空");
        }
        String name = req.tagName().trim();
        if (adminCommonTagRepository.findByTagName(name).isPresent()) {
            throw new RuntimeException("标签已存在");
        }
        AdminCommonTag tag = new AdminCommonTag();
        tag.setTagName(name);
        tag.setSortOrder(req.sortOrder() == null ? 0 : req.sortOrder());
        tag.setEnabled(req.enabled() == null ? 1 : req.enabled());
        return adminCommonTagRepository.save(tag);
    }

    @PutMapping("/common-tags/{id}")
    public AdminCommonTag updateCommonTag(@PathVariable Integer id, @RequestBody CommonTagUpsert req) {
        AdminCommonTag tag = adminCommonTagRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("标签不存在"));

        if (req.tagName() != null && !req.tagName().isBlank()) {
            String name = req.tagName().trim();
            adminCommonTagRepository.findByTagName(name).ifPresent(existing -> {
                if (!existing.getId().equals(id)) {
                    throw new RuntimeException("标签名已存在");
                }
            });
            tag.setTagName(name);
        }
        if (req.sortOrder() != null) tag.setSortOrder(req.sortOrder());
        if (req.enabled() != null) tag.setEnabled(req.enabled());
        tag.setUpdateTime(LocalDateTime.now());
        return adminCommonTagRepository.save(tag);
    }

    @DeleteMapping("/common-tags/{id}")
    public void deleteCommonTag(@PathVariable Integer id) {
        adminCommonTagRepository.deleteById(id);
    }

    /**
     * 挑战固定积分统一配置
     */
    @GetMapping("/challenge/config")
    public Map<String, Object> getChallengeConfig() {
        int points = getChallengeFixedPoints();
        return Map.of("fixedPoints", points);
    }

    @PutMapping("/challenge/config")
    public Map<String, Object> updateChallengeConfig(@RequestBody ChallengeConfigReq req) {
        if (req == null || req.fixedPoints() == null || req.fixedPoints() < 0) {
            throw new RuntimeException("固定积分必须为非负整数");
        }
        saveChallengeFixedPoints(req.fixedPoints());
        return Map.of("fixedPoints", req.fixedPoints());
    }

    /**
     * 用户管理
     */
    @GetMapping("/users")
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    @PutMapping("/users/{id}/status/{status}")
    public void updateUserStatus(@PathVariable Integer id, @PathVariable Integer status) {
        userRepository.findById(id).ifPresent(u -> {
            u.setStatus(status);
            userRepository.save(u);
        });
    }

    /**
     * 内容安全监控：获取待处理举报列表，可按 targetType 过滤
     */
    @GetMapping("/reports/pending")
    public List<ReportView> getPendingReports(@RequestParam(required = false) String targetType) {
        List<Report> reports = reportRepository.findByStatus(0);
        if (targetType != null && !targetType.isBlank()) {
            reports = reports.stream()
                    .filter(r -> targetType.equalsIgnoreCase(r.getTarget_type()))
                    .toList();
        }

        Map<Integer, User> userMap = userRepository.findAllById(
                        reports.stream().map(Report::getReporter_id).filter(Objects::nonNull).toList())
                .stream()
                .collect(Collectors.toMap(User::getUser_id, u -> u));

        return reports.stream().map(r -> {
            String reporterName = null;
            if (r.getReporter_id() != null) {
                User u = userMap.get(r.getReporter_id());
                if (u != null) reporterName = u.getNickname() != null ? u.getNickname() : u.getUsername();
            }

            String targetTitle = "--";
            if ("TEAM".equalsIgnoreCase(r.getTarget_type())) {
                if (r.getTarget_id() != null) {
                    targetTitle = teamRepository.findById(r.getTarget_id().longValue())
                            .map(Team::getTeam_name)
                            .orElse("团队" + r.getTarget_id());
                }
            } else if ("CHALLENGE".equalsIgnoreCase(r.getTarget_type())) {
                if (r.getTarget_id() != null) {
                    targetTitle = taskRepository.findById(r.getTarget_id())
                            .map(Task::getTitle)
                            .orElse("挑战" + r.getTarget_id());
                }
            } else {
                if (r.getNote_id() != null) {
                    targetTitle = noteRepository.findById(r.getNote_id())
                            .map(Note::getTitle)
                            .orElse("笔记" + r.getNote_id());
                }
            }

            return new ReportView(
                    r.getId(),
                    r.getTarget_type(),
                    r.getTarget_id(),
                    r.getNote_id(),
                    targetTitle,
                    reporterName,
                    r.getReason(),
                    r.getCreate_time()
            );
        }).toList();
    }

    /**
     * 挑战举报审批：通过并结案
     */
    @PutMapping("/reports/{reportId}/challenge/approve")
    public void approveChallengeReport(@PathVariable Integer reportId) {
        reportRepository.findById(reportId).ifPresent(r -> {
            r.setStatus(1);
            reportRepository.save(r);
        });
    }

    /**
     * 挑战举报审批：驳回
     */
    @PutMapping("/reports/{reportId}/challenge/reject")
    public void rejectChallengeReport(@PathVariable Integer reportId) {
        reportRepository.findById(reportId).ifPresent(r -> {
            r.setStatus(2);
            reportRepository.save(r);
        });
    }

    /**
     * 挑战举报审批：下架挑战并结案
     */
    @DeleteMapping("/reports/{reportId}/challenge/remove/{challengeId}")
    public void removeChallengeByReport(@PathVariable Integer reportId, @PathVariable Integer challengeId) {
        taskRepository.findById(challengeId).ifPresent(taskRepository::delete);
        reportRepository.findById(reportId).ifPresent(r -> {
            r.setStatus(1);
            reportRepository.save(r);
        });
    }

    @GetMapping("/challenges/{id}")
    public ChallengeView getChallengeById(@PathVariable Integer id) {
        Task task = taskRepository.findById(id).orElseThrow(() -> new RuntimeException("挑战不存在"));
        String teamName = null;
        if (task.getTeam_id() != null) {
            teamName = teamRepository.findById(task.getTeam_id()).map(Team::getTeam_name).orElse(null);
        }
        return new ChallengeView(
                task.getTask_id(),
                task.getTitle(),
                task.getDescription(),
                task.getTeam_id(),
                teamName,
                task.getStart_time(),
                task.getEnd_time(),
                task.getStatus(),
                task.getChallenge_points()
        );
    }

    /**
     * 违规处理：删除违规笔记并关闭举报
     */
    @DeleteMapping("/reports/{reportId}/deleteNote/{noteId}")
    public void processReportAndDelete(@PathVariable Integer reportId, @PathVariable Integer noteId) {
        noteRepository.deleteById(noteId);
        if (reportRepository.existsById(reportId)) {
            reportRepository.deleteById(reportId);
        }
    }

    /**
     * 忽略举报：仅关闭举报记录
     */
    @PutMapping("/reports/{reportId}/ignore")
    public void ignoreReport(@PathVariable Integer reportId) {
        reportRepository.findById(reportId).ifPresent(r -> {
            r.setStatus(1);
            reportRepository.save(r);
        });
    }

    @PutMapping("/teams/{id}/ban")
    public void banTeam(@PathVariable Long id) {
        teamRepository.findById(id).ifPresent(t -> {
            t.setApproval_status(2);
            teamRepository.save(t);
        });
    }

    /**
     * 团队审批
     */
    @GetMapping("/teams/pending")
    public List<Team> getPendingTeams() {
        return teamRepository.findAll().stream()
                .filter(t -> t.getApproval_status() == null || t.getApproval_status() == 0)
                .toList();
    }

    /**
     * 团队列表（含状态），供后台“团队组织管理”展示
     */
    @GetMapping("/teams")
    public List<TeamAdminView> getAllTeamsForAdmin() {
        List<Team> teams = teamRepository.findAll();
        Map<Integer, User> userMap = userRepository.findAllById(
                        teams.stream().map(Team::getCreator_id).filter(Objects::nonNull).toList())
                .stream()
                .collect(Collectors.toMap(User::getUser_id, u -> u));

        return teams.stream().map(t -> {
            User u = userMap.get(t.getCreator_id());
            String creatorName = u != null
                    ? (u.getNickname() != null ? u.getNickname() : u.getUsername())
                    : "未知";
            return new TeamAdminView(
                    t.getTeam_id(),
                    t.getTeam_name(),
                    t.getDescription(),
                    t.getApproval_status(),
                    t.getCreator_id(),
                    creatorName
            );
        }).toList();
    }

    @GetMapping("/teams/{id}")
    public TeamAdminView getTeamById(@PathVariable Long id) {
        Team t = teamRepository.findById(id).orElseThrow();
        User u = userRepository.findById(t.getCreator_id()).orElse(null);
        String creatorName = u != null
                ? (u.getNickname() != null ? u.getNickname() : u.getUsername())
                : "未知";
        return new TeamAdminView(
                t.getTeam_id(),
                t.getTeam_name(),
                t.getDescription(),
                t.getApproval_status(),
                t.getCreator_id(),
                creatorName
        );
    }

    public record ReportView(Integer id, String targetType, Integer targetId, Integer noteId,
                             String targetTitle, String reporterName, String reason,
                             LocalDateTime createTime) {}

    public record TeamAdminView(Long team_id, String team_name, String description,
                                Integer approval_status, Integer creator_id, String creator_name) {}

    public record ChallengeView(Integer taskId, String title, String description, Long teamId,
                                String teamName, LocalDateTime startTime, LocalDateTime endTime,
                                Integer status, Integer challengePoints) {}

    public record CommonTagUpsert(String tagName, Integer sortOrder, Integer enabled) {}

    public record ChallengeConfigReq(Integer fixedPoints) {}

    @PutMapping("/teams/{id}/approve/{status}")
    public void approveTeam(@PathVariable Long id, @PathVariable Integer status) {
        teamRepository.findById(id).ifPresent(t -> {
            t.setApproval_status(status);
            teamRepository.save(t);
        });
    }

    /**
     * 公告管理
     */
    @PostMapping("/notices/publish")
    public SysNotice publishNotice(@RequestBody SysNotice notice) {
        notice.setCreate_time(LocalDateTime.now());
        return noticeRepository.save(notice);
    }

    @GetMapping("/notices/all")
    public List<SysNotice> getAllNotices() {
        return noticeRepository.findAll();
    }

    @GetMapping("/notices/latest")
    public List<SysNotice> getLatestNotices() {
        return noticeRepository.findLatestNotices();
    }

    private Map<String, Object> createPieItem(String name, Object value) {
        Map<String, Object> item = new HashMap<>();
        item.put("name", name);
        item.put("value", value);
        return item;
    }

    private boolean inRange(LocalDateTime startTime, LocalDateTime endTime, LocalDateTime start, LocalDateTime end) {
        if (startTime != null && endTime != null) {
            return (startTime.isAfter(start) && startTime.isBefore(end))
                    || (endTime.isAfter(start) && endTime.isBefore(end))
                    || (startTime.isBefore(start) && endTime.isAfter(end));
        }
        if (startTime != null) {
            return startTime.isAfter(start) && startTime.isBefore(end);
        }
        if (endTime != null) {
            return endTime.isAfter(start) && endTime.isBefore(end);
        }
        return false;
    }

    private int calculateTeamActivity(Long teamId, LocalDateTime rangeStart, LocalDateTime rangeEnd) {
        if (teamId == null) return 0;

        int memberCount = teamMemberRepository.findByTeamIdsAndStatus(List.of(teamId), 1).size();

        List<Task> teamTasks = taskRepository.findByTeam_id(teamId);
        if (rangeStart != null && rangeEnd != null) {
            teamTasks = teamTasks.stream()
                .filter(t -> inRange(t.getStart_time(), t.getEnd_time(), rangeStart, rangeEnd))
                .toList();
        }
        int completedChallenges = (int) teamTasks.stream()
                .filter(t -> "团队挑战".equals(t.getTag()))
                .filter(t -> t.getStatus() != null && t.getStatus() == 2)
                .count();
        int inProgressChallenges = (int) teamTasks.stream()
                .filter(t -> "团队挑战".equals(t.getTag()))
                .filter(t -> t.getStatus() != null && t.getStatus() == 1)
                .count();

        List<TeamEvent> events = teamEventRepository.findByTeamId(teamId);
        if (rangeStart != null && rangeEnd != null) {
            events = events.stream()
                .filter(e -> inRange(e.getStart_time(), e.getEnd_time(), rangeStart, rangeEnd))
                .toList();
        }
        int activeEvents = (int) events.stream().filter(e -> e.getStatus() != null && e.getStatus() == 1).count();

        int checkinCount = events.stream()
                .map(TeamEvent::getEvent_id)
                .mapToInt(eventId -> (int) dailyCheckinRepository.findByEventId(eventId).stream()
                        .filter(c -> c.getStatus() != null && c.getStatus() == 1)
                        .count())
                .sum();

        int score = memberCount * 5
                + completedChallenges * 4
                + inProgressChallenges * 2
                + checkinCount * 2
                + activeEvents * 3;

        return Math.min(100, Math.max(0, score));
    }

    private int getChallengeFixedPoints() {
        return systemConfigRepository.findByConfigKey(CHALLENGE_FIXED_POINTS_KEY)
                .map(SystemConfig::getConfigValue)
                .map(v -> {
                    try {
                        return Integer.parseInt(v);
                    } catch (Exception ignored) {
                        return 10;
                    }
                })
                .orElseGet(() -> {
                    saveChallengeFixedPoints(10);
                    return 10;
                });
    }

    private void saveChallengeFixedPoints(int points) {
        SystemConfig cfg = systemConfigRepository.findByConfigKey(CHALLENGE_FIXED_POINTS_KEY)
                .orElseGet(() -> {
                    SystemConfig c = new SystemConfig();
                    c.setConfigKey(CHALLENGE_FIXED_POINTS_KEY);
                    return c;
                });
        cfg.setConfigValue(String.valueOf(points));
        cfg.setUpdateTime(LocalDateTime.now());
        systemConfigRepository.save(cfg);
    }

    private int isoWeek(LocalDate date) {
        return date.get(WeekFields.ISO.weekOfWeekBasedYear());
    }

    private Map<String, Object> buildMonthTrend(int year) {
        List<String> labels = Arrays.asList("1月", "2月", "3月", "4月", "5月", "6月", "7月", "8月", "9月", "10月", "11月", "12月");
        int[] data = new int[12];

        noteRepository.findAll().forEach(n -> {
            if (n.getCreate_time() != null && n.getCreate_time().getYear() == year) {
                data[n.getCreate_time().getMonthValue() - 1] += 1;
            }
        });

        reportRepository.findAll().forEach(r -> {
            if (r.getCreate_time() != null && r.getCreate_time().getYear() == year) {
                data[r.getCreate_time().getMonthValue() - 1] += 1;
            }
        });

        teamEventRepository.findAll().forEach(e -> {
            if (e.getCreate_time() != null && e.getCreate_time().getYear() == year) {
                data[e.getCreate_time().getMonthValue() - 1] += 1;
            }
        });

        Map<String, Object> map = new HashMap<>();
        map.put("year", year);
        map.put("labels", labels);
        map.put("data", Arrays.stream(data).boxed().toList());
        return map;
    }

    private Map<String, Object> buildWeekTrend(int year, int week) {
        WeekFields wf = WeekFields.ISO;
        LocalDate start = LocalDate.of(year, 1, 4)
                .with(wf.weekOfWeekBasedYear(), week)
                .with(DayOfWeek.MONDAY);

        List<String> labels = List.of("周一", "周二", "周三", "周四", "周五", "周六", "周日");
        int[] data = new int[7];

        for (int i = 0; i < 7; i++) {
            LocalDate d = start.plusDays(i);
            data[i] += countActivityByDate(d);
        }

        Map<String, Object> map = new HashMap<>();
        map.put("year", year);
        map.put("week", week);
        map.put("labels", labels);
        map.put("data", Arrays.stream(data).boxed().toList());
        return map;
    }

    private int countActivityByDate(LocalDate date) {
        int count = 0;

        count += (int) noteRepository.findAll().stream()
                .filter(n -> n.getCreate_time() != null && n.getCreate_time().toLocalDate().equals(date))
                .count();

        count += (int) reportRepository.findAll().stream()
                .filter(r -> r.getCreate_time() != null && r.getCreate_time().toLocalDate().equals(date))
                .count();

        count += (int) teamEventRepository.findAll().stream()
                .filter(e -> e.getCreate_time() != null && e.getCreate_time().toLocalDate().equals(date))
                .count();

        count += (int) dailyCheckinRepository.findAll().stream()
                .filter(c -> c.getCheckinDate() != null && c.getCheckinDate().equals(date))
                .count();

        return count;
    }

    private record TeamRankItem(String teamName, int score) {}
}
