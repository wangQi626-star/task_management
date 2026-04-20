package com.example.task_management.controller;

import com.example.task_management.entity.*;
import com.example.task_management.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/leader")
@CrossOrigin
public class TeamLeaderController {

    @Autowired private TeamMemberRepository memberRepository;
    @Autowired private TaskRepository taskRepository;
    @Autowired private SysNoticeRepository noticeRepository;
    @Autowired private TeamRepository teamRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private TeamEventDailyCheckinRepository dailyCheckinRepository;
    @Autowired private SystemConfigRepository systemConfigRepository;

    private static final String CHALLENGE_FIXED_POINTS_KEY = "challenge.fixed.points";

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
                .orElse(10);
    }

    private List<Long> getValidTeamIdsForLeader(Integer leaderId) {
        if (leaderId == null) {
            return new ArrayList<>();
        }

        List<Long> joinedTeamIds = memberRepository.findByUserIdAndStatus(leaderId).stream()
                .map(TeamMember::getTeam_id)
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        if (joinedTeamIds.isEmpty()) {
            return new ArrayList<>();
        }

        return teamRepository.findAllById(joinedTeamIds).stream()
                .filter(t -> t.getApproval_status() != null && t.getApproval_status() == 1)
                .map(Team::getTeam_id)
                .toList();
    }

    /**
     * 获取指定组长管理团队的待审批成员
     */
    @GetMapping("/members/pending/{leaderId}")
    public List<PendingMemberView> getPendingMembers(@PathVariable Integer leaderId) {
        List<Long> teamIds = getValidTeamIdsForLeader(leaderId);
        if (teamIds == null || teamIds.isEmpty()) return new ArrayList<>();
        List<TeamMember> pending = memberRepository.findByTeamIdsAndStatus(teamIds, 0);

        Map<Integer, User> userMap = userRepository.findAllById(
                        pending.stream().map(TeamMember::getUser_id).distinct().toList())
                .stream()
                .collect(Collectors.toMap(User::getUser_id, u -> u));

        return pending.stream()
                .map(m -> {
                    User u = userMap.get(m.getUser_id());
                    String name = null;
                    if (u != null) {
                        name = u.getNickname() != null ? u.getNickname() : u.getUsername();
                    }
                    if (name == null || name.isBlank()) {
                        name = "用户" + m.getUser_id();
                    }
                    return new PendingMemberView(m.getId(), m.getUser_id(), m.getTeam_id(), name, m.getJoin_time());
                })
                .toList();
    }

    /**
     * 审批成员加入申请
     */
    @PutMapping("/members/{id}/approve/{status}")
    public void approveMember(@PathVariable Integer id, @PathVariable Integer status) {
        memberRepository.findById(id).ifPresent(m -> {
            m.setStatus(status);
            memberRepository.save(m);
        });
    }

    /**
     * 发布团队挑战任务
     * 改进：自动设置状态，并确保有关联的用户ID
     */
    @PostMapping("/challenges/add")
    public Task addChallenge(@RequestBody Task task) {
        // 1. 强制设定为"团队挑战"标签，方便前端筛选展示
        task.setTag("团队挑战");
        task.setChallenge_points(getChallengeFixedPoints());

        // 2. 若未传开始时间，默认立即开始
        LocalDateTime now = LocalDateTime.now();
        if (task.getStart_time() == null) {
            task.setStart_time(now);
        }

        // 3. 初始状态按时间计算：未到开始时间=待开始，到达开始时间=进行中
        task.setStatus(task.getStart_time().isAfter(now) ? 0 : 1);

        // 4. 设置为每日重复
        task.setRepeat_rule("daily");

        // 5. 组长可管理多个团队：只允许发布到有效团队（approval_status=1）
        List<Long> validTeamIds = getValidTeamIdsForLeader(task.getUser_id());
        if (validTeamIds.isEmpty()) {
            throw new RuntimeException("未找到可用团队，无法发布挑战");
        }

        if (task.getTeam_id() == null) {
            task.setTeam_id(validTeamIds.get(0));
        } else if (!validTeamIds.contains(task.getTeam_id())) {
            throw new RuntimeException("当前团队已失效，无法发布挑战");
        }

        Task saved = taskRepository.save(task);

        // 6. 发布挑战后自动发送团队公告
        if (saved.getTeam_id() != null) {
            SysNotice notice = new SysNotice();
            notice.setAdmin_id(saved.getUser_id());
            notice.setTeam_id(saved.getTeam_id());
            notice.setTitle("挑战发布通知");
            String startText = saved.getStart_time() != null ? saved.getStart_time().toString() : "立即开始";
            String endText = saved.getEnd_time() != null ? saved.getEnd_time().toString() : "未设置";
            notice.setContent("新挑战《" + saved.getTitle() + "》已发布，开始时间：" + startText + "，截止时间：" + endText);
            noticeRepository.save(notice);
        }

        return saved;
    }

    private boolean syncChallengeStatus(Task task, LocalDateTime now) {
        if (task == null || task.getStatus() != null && task.getStatus() == 2) {
            return false;
        }

        Integer current = task.getStatus() == null ? 0 : task.getStatus();
        Integer next = current;

        if (task.getEnd_time() != null && now.isAfter(task.getEnd_time())) {
            next = 3; // 已逾期
        } else if (task.getStart_time() != null && now.isBefore(task.getStart_time())) {
            next = 0; // 待开始
        } else {
            next = 1; // 进行中
        }

        if (!Objects.equals(current, next)) {
            task.setStatus(next);
            return true;
        }
        return false;
    }

    @GetMapping("/tasks/{leaderId}")
    public List<Task> getTeamTasks(@PathVariable Integer leaderId) {
        List<Long> teamIds = getValidTeamIdsForLeader(leaderId);
        if (teamIds == null || teamIds.isEmpty()) {
            return new ArrayList<>();
        }
        List<Task> tasks = taskRepository.findByTeamIds(teamIds);

        // 挑战任务状态自动流转：未到开始时间=待开始，到点=进行中，超时=已逾期
        LocalDateTime now = LocalDateTime.now();
        List<Task> changed = new ArrayList<>();
        for (Task task : tasks) {
            if ("团队挑战".equals(task.getTag()) && syncChallengeStatus(task, now)) {
                changed.add(task);
            }
        }
        if (!changed.isEmpty()) {
            taskRepository.saveAll(changed);
        }

        return tasks;
    }

    // 1. 获取正式成员列表 (status = 1)
    @GetMapping("/members/active/{leaderId}")
    public List<TeamMemberGroup> getActiveMembers(@PathVariable Integer leaderId) {
        List<Long> teamIds = getValidTeamIdsForLeader(leaderId);
        
        if (teamIds == null || teamIds.isEmpty()) return new ArrayList<>();

        List<TeamMember> members = memberRepository.findByTeamIdsAndStatus(teamIds, 1);

        // 拉取成员积分/昵称
        Map<Integer, User> userMap = userRepository.findAllById(
                members.stream().map(TeamMember::getUser_id).distinct().toList())
            .stream()
            .collect(Collectors.toMap(User::getUser_id, u -> u));

        Map<Long, List<MemberView>> grouped = members.stream()
            .map(m -> {
                User u = userMap.get(m.getUser_id());
                String nick = u != null && u.getNickname() != null ? u.getNickname() : "用户" + m.getUser_id();
                Integer pts = dailyCheckinRepository.sumPointsByTeamIdAndUserId(m.getTeam_id(), m.getUser_id());
                if (pts == null) pts = 0;
                return new MemberView(m.getId(), m.getUser_id(), m.getTeam_id(), nick, pts, m.getJoin_time());
            })
            .collect(Collectors.groupingBy(MemberView::teamId));

        List<TeamMemberGroup> result = new ArrayList<>();
        for (Long tid : teamIds) {
            List<MemberView> ms = grouped.getOrDefault(tid, new ArrayList<>());
            ms.sort(Comparator
                .comparing((MemberView v) -> v.points() == null ? 0 : v.points())
                .reversed()
                .thenComparing(MemberView::joinTime, Comparator.nullsLast(Comparator.naturalOrder())));
            String teamName = teamRepository.findById(tid)
                    .map(Team::getTeam_name)
                    .orElse("团队" + tid);
            result.add(new TeamMemberGroup(tid, teamName, ms));
        }
        return result;
    }

    // 2. 移除成员接口
    @DeleteMapping("/members/{id}")
    public void removeMember(@PathVariable Integer id) {
        memberRepository.deleteById(id);
    }

    /**
     * 组长提醒成员完成任务（写入系统公告，前端弹出通知即可）
     */
    @PostMapping("/tasks/{taskId}/remind")
    public ResponseEntity<?> remindTask(@PathVariable Integer taskId,
                                        @RequestParam Integer leaderId,
                                        @RequestParam(required = false) String message) {
        List<Long> teamIds = getValidTeamIdsForLeader(leaderId);
        if (teamIds == null || teamIds.isEmpty()) {
            return ResponseEntity.badRequest().body("未找到组长的团队");
        }

        return taskRepository.findById(taskId)
                .map(task -> {
                    Long taskTeamId = task.getTeam_id();
                    if (taskTeamId == null || teamIds.stream().noneMatch(id -> Objects.equals(id, taskTeamId))) {
                        return ResponseEntity.status(403).body("无权提醒该任务");
                    }
                    SysNotice notice = new SysNotice();
                    notice.setAdmin_id(leaderId);
                    String deadline = task.getEnd_time() != null ? task.getEnd_time().toString() : "未设置";
                    notice.setTitle("任务提醒");
                    notice.setContent((message != null ? message : "请尽快完成任务") + "：《" + task.getTitle() + "》，截止时间：" + deadline);
                    noticeRepository.save(notice);
                    return ResponseEntity.ok().build();
                })
                .orElse(ResponseEntity.notFound().build());
    }


    public record MemberView(Integer id, Integer userId, Long teamId, String nickname, Integer points,
                             java.time.LocalDateTime joinTime) {}

    public record TeamMemberGroup(Long teamId, String teamName, List<MemberView> members) {}

    public record PendingMemberView(Integer id, Integer userId, Long teamId, String username,
                                    java.time.LocalDateTime joinTime) {}

    // 注入必要的Repository
    @Autowired
    private TeamEventRepository eventRepository;

    @Autowired
    private TeamEventApplicantRepository applicantRepository;

    /**
     * 活动提醒接口
     */
    @PostMapping("/tasks/remind")
    public ResponseEntity<?> remindEvent(@RequestBody Map<String, Object> request) {
        Integer eventId = (Integer) request.get("event_id");
        Integer leaderId = (Integer) request.get("leaderId");
        String message = (String) request.get("message");

        if (eventId == null || leaderId == null) {
            return ResponseEntity.badRequest().body("event_id and leaderId are required");
        }

        List<Long> teamIds = getValidTeamIdsForLeader(leaderId);
        if (teamIds == null || teamIds.isEmpty()) {
            return ResponseEntity.badRequest().body("未找到组长的团队");
        }

        return eventRepository.findById(eventId)
                .map(event -> {
                    Long eventTeamId = event.getTeam_id();
                    if (eventTeamId == null || teamIds.stream().noneMatch(id -> Objects.equals(id, eventTeamId))) {
                        return ResponseEntity.status(403).body("无权提醒该活动");
                    }

                    // 只提醒未完成打卡的报名者（已通过且今日未完成）
                    List<TeamEventApplicant> applicants = applicantRepository.findByEventIdAndStatus(eventId, 1);
                    if (applicants.isEmpty()) {
                        return ResponseEntity.badRequest().body("暂无已通过审核的报名者");
                    }

                    // 发送一条团队范围提醒（统一提醒全部已报名成员）
                    SysNotice notice = new SysNotice();
                    notice.setAdmin_id(leaderId);
                    notice.setTeam_id(eventTeamId);
                    notice.setTitle("活动提醒");
                    String content = message != null ? message : "请记得完成活动的打卡任务！";
                    notice.setContent(content);
                    noticeRepository.save(notice);

                    return ResponseEntity.ok().body("提醒已发送");
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/notices/publish")
    public SysNotice publishNotice(@RequestBody NoticeRequest request) {
        SysNotice notice = new SysNotice();
        notice.setTitle(request.title);
        notice.setContent(request.content);
        notice.setAdmin_id(request.leaderId);
        notice.setTeam_id(request.team_id);
        return noticeRepository.save(notice);
    }

        @GetMapping("/notices/list/{leaderId}")
        public List<NoticeView> listNotices(@PathVariable Integer leaderId) {
        List<Long> teamIds = getValidTeamIdsForLeader(leaderId);
        if (teamIds.isEmpty()) {
            teamIds = List.of(-1L);
        }

        Map<Long, String> teamNameMap = teamRepository.findAllById(teamIds).stream()
            .collect(Collectors.toMap(Team::getTeam_id, Team::getTeam_name));

        return noticeRepository.findByTeamIdsOrGlobal(teamIds).stream()
            .map(n -> new NoticeView(
                n.getId(),
                n.getTitle(),
                n.getContent(),
                n.getTeam_id(),
                n.getTeam_id() == null ? "全部团队" : teamNameMap.getOrDefault(n.getTeam_id(), "未知团队"),
                n.getCreate_time()
            ))
            .toList();
        }

    @GetMapping("/events/metrics/{leaderId}")
    public List<EventMetric> getEventMetrics(@PathVariable Integer leaderId,
                                             @RequestParam(required = false) String startDate,
                                             @RequestParam(required = false) String endDate,
                                             @RequestParam(required = false, defaultValue = "start") String timeDimension) {
        List<Long> validTeamIds = getValidTeamIdsForLeader(leaderId);
        if (validTeamIds.isEmpty()) {
            return new ArrayList<>();
        }

        LocalDateTime start = parseToDateTime(startDate, true);
        LocalDateTime end = parseToDateTime(endDate, false);

        List<TeamEvent> events = eventRepository.findByCreatorId(leaderId).stream()
                .filter(ev -> ev.getTeam_id() != null && validTeamIds.contains(ev.getTeam_id()))
                .filter(ev -> ev.getStatus() == null || ev.getStatus() != 3)
                .filter(ev -> {
                    if (start == null || end == null) {
                        return true;
                    }
                    LocalDateTime t = "end".equalsIgnoreCase(timeDimension) ? ev.getEnd_time() : ev.getStart_time();
                    return t != null && !t.isBefore(start) && !t.isAfter(end);
                })
                .toList();
        List<EventMetric> result = new ArrayList<>();
        for (TeamEvent ev : events) {
            List<TeamEventApplicant> apps = applicantRepository.findByEventId(ev.getEvent_id());
            long participants = apps.stream()
                    .filter(a -> a.getStatus() != null && (a.getStatus() == 1 || a.getStatus() == 3))
                    .count();
            Integer checkinPoints = dailyCheckinRepository.sumPointsByEventId(ev.getEvent_id());
            int totalPoints = checkinPoints != null ? checkinPoints : 0;

            // 兜底：若无日打卡积分，使用报名积分汇总
            if (totalPoints == 0) {
            totalPoints = apps.stream()
                .map(a -> a.getPoints() == null ? 0 : a.getPoints())
                .reduce(0, Integer::sum);
            }
            result.add(new EventMetric(
                    ev.getEvent_id(),
                    ev.getTitle(),
                    ev.getTeam_id(),
                    (int) participants,
                    totalPoints
            ));
        }
        return result;
    }

    private LocalDateTime parseToDateTime(String value, boolean startOfDay) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            if (value.length() == 10) {
                LocalDate date = LocalDate.parse(value);
                return startOfDay ? date.atStartOfDay() : date.atTime(23, 59, 59);
            }
            return LocalDateTime.parse(value.replace(" ", "T"));
        } catch (Exception ignored) {
            return null;
        }
    }

    public static class NoticeRequest {
        public Integer leaderId;
        public String title;
        public String content;
        public Long team_id;
    }

    public record NoticeView(Long id, String title, String content, Long team_id,
                             String team_name, java.time.LocalDateTime create_time) {}

    public record EventMetric(Integer eventId, String title, Long teamId,
                              Integer participantCount, Integer totalPoints) {}

}
