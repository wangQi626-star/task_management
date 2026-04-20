package com.example.task_management.controller;

import com.example.task_management.entity.Task;
import com.example.task_management.entity.TeamChallengeCompletion;
import com.example.task_management.entity.TeamMember;
import com.example.task_management.entity.Report;
import com.example.task_management.repository.ReportRepository;
import com.example.task_management.repository.SystemConfigRepository;
import com.example.task_management.repository.TaskRepository;
import com.example.task_management.repository.TeamChallengeCompletionRepository;
import com.example.task_management.repository.TeamEventApplicantRepository;
import com.example.task_management.repository.TeamEventDailyCheckinRepository;
import com.example.task_management.repository.TeamEventRepository;
import com.example.task_management.repository.TeamMemberRepository;
import com.example.task_management.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
//@RequestMapping("/api/tasks")
@RequestMapping("/api/tasks")
@CrossOrigin
public class TaskController {
    private static final String CHALLENGE_FIXED_POINTS_KEY = "challenge.fixed.points";

    @Autowired
    private TaskRepository taskRepository;
    
    @Autowired
    private TeamMemberRepository teamMemberRepository;

    @Autowired
    private ReportRepository reportRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SystemConfigRepository systemConfigRepository;

    @Autowired
    private TeamEventApplicantRepository teamEventApplicantRepository;

    @Autowired
    private TeamEventRepository teamEventRepository;

    @Autowired
    private TeamEventDailyCheckinRepository dailyCheckinRepository;

    @Autowired
    private TeamChallengeCompletionRepository challengeCompletionRepository;

    private int getChallengeFixedPoints() {
        return systemConfigRepository.findByConfigKey(CHALLENGE_FIXED_POINTS_KEY)
                .map(cfg -> cfg.getConfigValue())
                .map(v -> {
                    try {
                        return Integer.parseInt(v);
                    } catch (Exception ignored) {
                        return 10;
                    }
                })
                .orElse(10);
    }

    private boolean isChallengeTask(Task task) {
        if (task == null) return false;
        if ("团队挑战".equals(task.getTag())) return true;
        Integer points = task.getChallenge_points();
        return points != null && points > 0;
    }

    @PostMapping("/add")
    public Task addTask(@RequestBody Task task) {
        // 打印检查点：如果控制台打印 user_id 为 null，说明前端传值有问题
        System.out.println("新增任务，用户ID: " + task.getUser_id());
        if (task.getStatus() == null) task.setStatus(0);
        if (task.getPriority() == null) task.setPriority(3);
        if (task.getRepeat_rule() == null) task.setRepeat_rule("once");
        if (task.getRepeat_type() == null) task.setRepeat_type(task.getRepeat_rule());
        if (task.getRemind_minutes_before() == null) task.setRemind_minutes_before(60);
        return taskRepository.save(task);
    }

    @PutMapping("/{id}/status/{status}")
    public void updateStatus(@PathVariable Integer id, @PathVariable Integer status) {
        taskRepository.findById(id).ifPresent(t -> {
            // 对于重复任务，标记为已完成，但不立即更新日期
            t.setStatus(status);
            taskRepository.save(t);
        });
    }

    private LocalDate getNextWeekday(LocalDate date) {
        LocalDate next = date.plusDays(1);
        while (next.getDayOfWeek().getValue() > 5) {
            next = next.plusDays(1);
        }
        return next;
    }

    private LocalDate getNextWeekend(LocalDate date) {
        LocalDate next = date.plusDays(1);
        while (next.getDayOfWeek().getValue() < 6) {
            next = next.plusDays(1);
        }
        return next;
    }

    private LocalDate getNextWeekdayByNumber(LocalDate date, int dayOfWeek) {
        LocalDate next = date.plusDays(1);
        while (next.getDayOfWeek().getValue() != dayOfWeek) {
            next = next.plusDays(1);
        }
        return next;
    }

    private void updateRepeatTaskDate(Task task, LocalDate today) {
        String repeatRule = task.getRepeat_rule();
        LocalDate taskEndDate;
        
        // 如果任务没有设置结束日期，使用今天作为基准日期
        if (task.getEnd_time() == null) {
            taskEndDate = today;
        } else {
            taskEndDate = task.getEnd_time().toLocalDate();
        }
        
        // 计算下一次任务日期
        LocalDate nextDate = null;
        LocalDate baseDate = taskEndDate;
        
        switch (repeatRule) {
            case "daily":
                // 每日重复：明天
                nextDate = baseDate.plusDays(1);
                break;
            case "weekday":
                // 工作日重复：下一个工作日
                nextDate = baseDate.plusDays(1);
                while (nextDate.getDayOfWeek().getValue() > 5) {
                    nextDate = nextDate.plusDays(1);
                }
                break;
            case "weekend":
                // 周末重复：下一个周末
                nextDate = baseDate.plusDays(1);
                while (nextDate.getDayOfWeek().getValue() < 6) {
                    nextDate = nextDate.plusDays(1);
                }
                break;
            default:
                if (repeatRule.startsWith("weekly-")) {
                    // 特定星期几重复：下一个该星期几
                    int dayOfWeek = Integer.parseInt(repeatRule.split("-")[1]);
                    nextDate = baseDate.plusDays(1);
                    while (nextDate.getDayOfWeek().getValue() != dayOfWeek) {
                        nextDate = nextDate.plusDays(1);
                    }
                }
                break;
        }
        
        if (nextDate != null) {
            task.setStart_time(nextDate.atStartOfDay());
            task.setEnd_time(nextDate.atTime(23, 59, 59));
            // 只有当任务日期在今天之前时，才重置任务状态
            // 这样，当用户当天点击完成后，任务状态会保持为已完成，直到第二天才会重置为未完成
            if (baseDate.isBefore(today)) {
                task.setStatus(0); // 重置为未完成
            }
        }
    }

    private boolean isDueToday(String repeatType, LocalDate today) {
        if (repeatType == null || repeatType.equals("once")) {
            return false;
        }
        int dayValue = today.getDayOfWeek().getValue();
        if (repeatType.equals("daily")) return true;
        if (repeatType.equals("weekday")) return dayValue >= 1 && dayValue <= 5;
        if (repeatType.equals("weekend")) return dayValue >= 6 && dayValue <= 7;
        if (repeatType.startsWith("weekly-")) {
            try {
                int target = Integer.parseInt(repeatType.split("-")[1]);
                return dayValue == target;
            } catch (NumberFormatException ignored) {
                return false;
            }
        }
        return false;
    }

    private LocalDate getNextOccurrenceDaily(LocalDate baseDate, LocalDate today) {
        LocalDate next = baseDate.plusDays(1);
        while (next.isBefore(today)) {
            next = next.plusDays(1);
        }
        return next;
    }

    private LocalDate getNextOccurrenceWeekday(LocalDate baseDate, LocalDate today) {
        LocalDate next = baseDate.plusDays(1);
        while (next.isBefore(today) || next.getDayOfWeek().getValue() > 5) {
            next = next.plusDays(1);
        }
        return next;
    }

    private LocalDate getNextOccurrenceWeekend(LocalDate baseDate, LocalDate today) {
        LocalDate next = baseDate.plusDays(1);
        while (next.isBefore(today) || next.getDayOfWeek().getValue() < 6) {
            next = next.plusDays(1);
        }
        return next;
    }

    private LocalDate getNextOccurrenceWeekly(LocalDate baseDate, LocalDate today, int dayOfWeek) {
        LocalDate next = baseDate.plusDays(1);
        while (next.isBefore(today) || next.getDayOfWeek().getValue() != dayOfWeek) {
            next = next.plusDays(1);
        }
        return next;
    }

    @GetMapping("/{id}")
    public ResponseEntity<Task> getById(@PathVariable Integer id) {
        return taskRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.<Task>notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Integer id) {
        return taskRepository.findById(id)
                .map(t -> {
                    taskRepository.delete(t);
                    return ResponseEntity.noContent().build();
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    public ResponseEntity<Task> update(@PathVariable Integer id, @RequestBody Task payload) {
        return taskRepository.findById(id)
                .map(existing -> {
                    existing.setTitle(payload.getTitle());
                    existing.setDescription(payload.getDescription());
                    existing.setPriority(payload.getPriority());
                    existing.setStatus(payload.getStatus());
                    existing.setTag(payload.getTag());
                    existing.setTeam_id(payload.getTeam_id());
                    existing.setRepeat_rule(payload.getRepeat_rule());
                    existing.setRepeat_type(payload.getRepeat_type() != null
                            ? payload.getRepeat_type()
                            : payload.getRepeat_rule());
                    existing.setRemind_minutes_before(payload.getRemind_minutes_before());
                    existing.setStart_time(payload.getStart_time());
                    existing.setEnd_time(payload.getEnd_time());
                    return ResponseEntity.ok(taskRepository.save(existing));
                })
                .orElse(ResponseEntity.<Task>notFound().build());
    }

    @PutMapping("/{id}/complete")
    public ResponseEntity<?> complete(@PathVariable Integer id,
                                      @RequestParam(required = false) Integer userId) {
        return taskRepository.findById(id)
                .map(t -> {
                    LocalDateTime now = LocalDateTime.now();
                    if (isChallengeTask(t)) {
                        Integer receiverUserId = userId != null ? userId : t.getUser_id();
                        if (receiverUserId == null) {
                            return ResponseEntity.badRequest().body("挑战任务缺少用户信息");
                        }

                        boolean alreadyCompleted = challengeCompletionRepository
                                .findByTaskIdAndUserId(id, receiverUserId)
                                .isPresent();
                        if (alreadyCompleted) {
                            return ResponseEntity.ok(new CompleteResult(
                                    t.getTask_id(),
                                    t.getTitle(),
                                    true,
                                    0
                            ));
                        }

                        int configured = t.getChallenge_points() == null ? 0 : t.getChallenge_points();
                        int awardedPoints = configured > 0 ? configured : getChallengeFixedPoints();

                        TeamChallengeCompletion completion = new TeamChallengeCompletion();
                        completion.setTaskId(id);
                        completion.setUserId(receiverUserId);
                        completion.setCompletedAt(now);
                        completion.setPointsAwarded(awardedPoints);
                        challengeCompletionRepository.save(completion);

                        if (awardedPoints > 0) {
                            userRepository.findById(receiverUserId).ifPresent(u -> {
                                int current = u.getPoints() == null ? 0 : u.getPoints();
                                u.setPoints(current + awardedPoints);
                                userRepository.save(u);
                            });
                        }

                        return ResponseEntity.ok(new CompleteResult(
                                t.getTask_id(),
                                t.getTitle(),
                                true,
                                awardedPoints
                        ));
                    }

                    boolean firstComplete = t.getStatus() == null || t.getStatus() != 2;
                    // 记录今日完成时间
                    t.setLast_completed_date(LocalDate.now());
                    t.setLast_completed_time(LocalTime.now());
                    t.setStatus(2);
                    if (t.getRepeat_type() == null) {
                        t.setRepeat_type(t.getRepeat_rule());
                    }
                    taskRepository.save(t);

                    int pointsAwarded = 0;
                    if (firstComplete && isChallengeTask(t)) {
                        int configured = t.getChallenge_points() == null ? 0 : t.getChallenge_points();
                        pointsAwarded = configured > 0 ? configured : getChallengeFixedPoints();
                    }
                    final int awardedPoints = pointsAwarded;

                    Integer receiverUserId = userId != null ? userId : t.getUser_id();
                    if (awardedPoints > 0 && receiverUserId != null) {
                        userRepository.findById(receiverUserId).ifPresent(u -> {
                            int current = u.getPoints() == null ? 0 : u.getPoints();
                            u.setPoints(current + awardedPoints);
                            userRepository.save(u);
                        });
                    }
                    
                    return ResponseEntity.ok(new CompleteResult(
                            t.getTask_id(),
                            t.getTitle(),
                            isChallengeTask(t),
                            awardedPoints
                    ));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * 举报团队挑战
     */
    @PostMapping("/{id}/report")
    public ResponseEntity<?> reportChallenge(@PathVariable Integer id, @RequestBody ChallengeReportReq req) {
        return taskRepository.findById(id)
                .map(task -> {
                    if (!isChallengeTask(task)) {
                        return ResponseEntity.badRequest().body("仅支持举报团队挑战任务");
                    }
                    if (req == null || req.reporterId() == null || req.reason() == null || req.reason().isBlank()) {
                        return ResponseEntity.badRequest().body("举报参数不完整");
                    }

                    Report report = new Report();
                    report.setReporter_id(req.reporterId());
                    report.setTarget_type("CHALLENGE");
                    report.setTarget_id(id);
                    report.setReason(req.reason().trim());
                    report.setStatus(0);
                    reportRepository.save(report);
                    return ResponseEntity.ok(report);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/user/{user_id}")
    public List<Task> getTasksByUserId(@PathVariable Integer user_id,
                                       @RequestParam(required = false) String tag,
                                       @RequestParam(required = false) String start,
                                       @RequestParam(required = false) String end) {
        System.out.println("查询任务 - 用户ID: " + user_id); // 调试用
        List<Task> tasks;
        if (start != null && end != null) {
            LocalDateTime startTime = parseToDateTime(start, true);
            LocalDateTime endTime = parseToDateTime(end, false);
            tasks = taskRepository.findByUserIdAndRange(user_id, startTime, endTime);
        } else {
            tasks = taskRepository.findByUser_id(user_id);
        }

        // 合并用户所在团队的挑战任务，确保挑战发布后普通用户也可见
        List<Long> teamIds = teamMemberRepository.findByUserIdAndStatus(user_id).stream()
            .map(TeamMember::getTeam_id)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        if (!teamIds.isEmpty()) {
            List<Task> teamTasks = taskRepository.findByTeamIds(teamIds).stream()
                .filter(this::isChallengeTask)
                .toList();
            tasks = java.util.stream.Stream.concat(tasks.stream(), teamTasks.stream())
                .toList();
        }

        if (tag != null && !tag.isBlank()) {
            tasks = tasks.stream()
                    .filter(t -> Objects.equals(t.getTag(), tag))
                    .collect(Collectors.toList());
        }

        // 去重
        Set<Integer> seen = new HashSet<>();
        tasks = tasks.stream()
            .filter(t -> t.getTask_id() != null)
            .filter(t -> seen.add(t.getTask_id()))
            .collect(Collectors.toList());

        // 逾期或已完成的团队挑战不再给普通用户展示
        LocalDateTime now = LocalDateTime.now();
        tasks = tasks.stream()
                .filter(t -> {
                    if (!isChallengeTask(t)) {
                        return true;
                    }
                    if (t.getStatus() != null && t.getStatus() == 2) {
                        return false;
                    }
                    return t.getEnd_time() == null || !t.getEnd_time().isBefore(now);
                })
                .toList();

        // Stream.toList() 返回不可变集合，后续需要排序，先转为可变列表。
        tasks = new ArrayList<>(tasks);

        // 团队挑战完成状态按“当前用户”判定，避免一人完成导致全员已完成。
        List<Integer> challengeTaskIds = tasks.stream()
                .filter(this::isChallengeTask)
                .map(Task::getTask_id)
                .filter(Objects::nonNull)
                .toList();
        Map<Integer, TeamChallengeCompletion> completionByTaskId = challengeTaskIds.isEmpty()
                ? Map.of()
                : challengeCompletionRepository.findByUserIdAndTaskIdIn(user_id, challengeTaskIds).stream()
                    .collect(Collectors.toMap(TeamChallengeCompletion::getTaskId, c -> c, (a, b) -> a));

        for (Task t : tasks) {
            if (!isChallengeTask(t)) {
                continue;
            }
            TeamChallengeCompletion completion = completionByTaskId.get(t.getTask_id());
            if (completion != null) {
                t.setStatus(2);
                if (completion.getCompletedAt() != null) {
                    t.setLast_completed_date(completion.getCompletedAt().toLocalDate());
                    t.setLast_completed_time(completion.getCompletedAt().toLocalTime());
                }
            } else if (t.getEnd_time() != null && now.isAfter(t.getEnd_time())) {
                t.setStatus(3);
            } else if (t.getStart_time() != null && now.isBefore(t.getStart_time())) {
                t.setStatus(0);
            } else {
                t.setStatus(1);
            }
        }

        // 排序：1) 未完成优先 2) 距离截止时间越近越靠前 3) 优先级高靠前
        LocalDate today = LocalDate.now();
        
        // 处理重复任务与完成状态
        tasks.forEach(t -> {
            if (isChallengeTask(t)) {
                return;
            }
            String repeatType = t.getRepeat_type() != null ? t.getRepeat_type() : t.getRepeat_rule();
            boolean isRepeat = repeatType != null && !repeatType.equals("once");
            if (isRepeat) {
                boolean dueToday = isDueToday(repeatType, today);
                if (dueToday && t.getLast_completed_date() != null && t.getLast_completed_date().isEqual(today)) {
                    t.setStatus(2);
                } else {
                    t.setStatus(0);
                }
            }

            // 截止已过且未完成的任务标记为未完成（保持 status 非 2）
            if (!isRepeat && t.getEnd_time() != null && t.getEnd_time().isBefore(now)
                    && (t.getStatus() == null || t.getStatus() != 2)) {
                t.setStatus(0); // 0 视为未完成/待开始
            }
        });
        tasks.sort(taskComparator(now));
        return tasks;
    }

    @GetMapping("/user/{user_id}/today-todo-count")
    public java.util.Map<String, Object> getTodayTodoCount(@PathVariable Integer user_id) {
        LocalDate today = LocalDate.now();
        int weekday = today.getDayOfWeek().getValue();

        List<Task> ownTasks = taskRepository.findByUser_id(user_id).stream()
            .filter(t -> !isChallengeTask(t))
            .toList();

        long taskCount = ownTasks.stream()
                .filter(t -> t.getStatus() == null || t.getStatus() != 2)
                .filter(t -> {
                    String repeat = t.getRepeat_type() != null ? t.getRepeat_type() : t.getRepeat_rule();
                    if (repeat == null || "once".equals(repeat)) {
                        LocalDateTime end = t.getEnd_time();
                        return end != null && end.toLocalDate().isEqual(today);
                    }
                    if ("daily".equals(repeat)) return true;
                    if ("weekday".equals(repeat)) return weekday >= 1 && weekday <= 5;
                    if ("weekend".equals(repeat)) return weekday >= 6;
                    if (repeat.startsWith("weekly-")) {
                        try {
                            int d = Integer.parseInt(repeat.split("-")[1]);
                            return d == weekday;
                        } catch (Exception ignored) {
                            return false;
                        }
                    }
                    return false;
                })
                .count();

                long activeEventTodo = teamEventApplicantRepository.findByUserIdAndStatus(user_id, 1).stream()
                    .filter(app -> app.getEvent_id() != null)
                    .map(app -> teamEventRepository.findById(app.getEvent_id()).orElse(null))
                    .filter(Objects::nonNull)
                    .filter(ev -> ev.getStatus() != null && ev.getStatus() == 1)
                    .filter(ev -> ev.getStart_time() == null || !LocalDateTime.now().isBefore(ev.getStart_time()))
                    .filter(ev -> ev.getEnd_time() == null || !LocalDateTime.now().isAfter(ev.getEnd_time()))
                    .filter(ev -> dailyCheckinRepository
                        .findByEventIdAndUserIdAndCheckinDate(ev.getEvent_id(), user_id, today)
                        .map(c -> c.getStatus() == null || c.getStatus() != 1)
                        .orElse(true))
                    .count();

                return java.util.Map.of("count", taskCount + activeEventTodo);
    }

    @GetMapping("/user/{user_id}/due-soon")
    public List<Task> getDueSoon(@PathVariable Integer user_id,
                                 @RequestParam(defaultValue = "120") long minutes) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime end = now.plusMinutes(minutes);
        List<Task> tasks = taskRepository.findDueSoon(user_id, now, end);
        tasks.forEach(t -> {
            String repeatType = t.getRepeat_type() != null ? t.getRepeat_type() : t.getRepeat_rule();
            boolean isRepeat = repeatType != null && !repeatType.equals("once");
            if (isRepeat) {
                boolean dueToday = isDueToday(repeatType, LocalDate.now());
                if (dueToday && t.getLast_completed_date() != null && t.getLast_completed_date().isEqual(LocalDate.now())) {
                    t.setStatus(2);
                } else {
                    t.setStatus(0);
                }
            } else if (t.getEnd_time() != null && t.getEnd_time().isBefore(now)
                    && (t.getStatus() == null || t.getStatus() != 2)) {
                t.setStatus(0);
            }
        });
        tasks.sort(taskComparator(now));
        return tasks;
    }

    private LocalDateTime parseToDateTime(String value, boolean startOfDay) {
        try {
            // 兼容日期或日期时间字符串
            if (value.length() == 10) {
                LocalDate date = LocalDate.parse(value);
                return startOfDay ? date.atStartOfDay() : date.atTime(LocalTime.MAX);
            }
            return LocalDateTime.parse(value.replace(" ", "T"));
        } catch (Exception e) {
            return startOfDay ? LocalDate.now().atStartOfDay() : LocalDate.now().atTime(LocalTime.MAX);
        }
    }

    private Comparator<Task> taskComparator(LocalDateTime now) {
        return Comparator
                // 未完成优先
                .comparing((Task t) -> t.getStatus() != null && t.getStatus() == 2 ? 1 : 0)
                // 截止时间越近越靠前，空的排最后
                .thenComparing(t -> {
                    LocalDateTime end = t.getEnd_time();
                    if (end == null) return Long.MAX_VALUE;
                    return Duration.between(now, end).toMinutes();
                })
                // 优先级高靠前（数值越大越紧急）
                .thenComparing((Task t) -> t.getPriority() == null ? 0 : -t.getPriority());
    }

    public record ChallengeReportReq(Integer reporterId, String reason) {}

    public record CompleteResult(Integer taskId, String title, boolean isChallenge, Integer pointsAwarded) {}
}
