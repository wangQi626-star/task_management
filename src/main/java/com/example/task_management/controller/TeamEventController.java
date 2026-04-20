package com.example.task_management.controller;

import com.example.task_management.entity.Team;
import com.example.task_management.entity.TeamEvent;
import com.example.task_management.entity.TeamEventApplicant;
import com.example.task_management.entity.TeamEventDailyCheckin;
import com.example.task_management.entity.User;
import com.example.task_management.repository.TeamEventApplicantRepository;
import com.example.task_management.repository.TeamEventDailyCheckinRepository;
import com.example.task_management.repository.TeamEventRepository;
import com.example.task_management.repository.TeamRepository;
import com.example.task_management.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/events")
@CrossOrigin
public class TeamEventController {

    @Autowired
    private TeamEventRepository eventRepository;

    @Autowired
    private TeamEventApplicantRepository applicantRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TeamRepository teamRepository;

    @Autowired
    private TeamEventDailyCheckinRepository dailyCheckinRepository;

    private boolean isActiveTeam(Long teamId) {
        if (teamId == null) {
            return false;
        }
        return teamRepository.findById(teamId)
                .map(t -> t.getApproval_status() != null && t.getApproval_status() == 1)
                .orElse(false);
    }

    private boolean isTeamCreatorOrLeader(TeamEvent event, Integer userId) {
        if (userId == null || event == null) {
            return false;
        }
        if (userId.equals(event.getCreator_id())) {
            return true;
        }
        Long teamId = event.getTeam_id();
        if (teamId == null) {
            return false;
        }
        return teamRepository.findById(teamId)
                .map(team -> userId.equals(team.getCreator_id()))
                .orElse(false);
    }

    private boolean isLimitedEvent(TeamEvent event) {
        return event.getMax_participants() != null && event.getMax_participants() > 0;
    }

    private int getMinPointsRequired(TeamEvent event) {
        return event.getMin_points_required() == null ? 0 : Math.max(0, event.getMin_points_required());
    }

    private int getEntryFeePoints(TeamEvent event) {
        return event.getEntry_fee_points() == null ? 0 : Math.max(0, event.getEntry_fee_points());
    }

    private boolean hasStartedAndLocked(TeamEvent event, LocalDateTime now) {
        if (!isLimitedEvent(event) || event.getStart_time() == null) {
            return false;
        }
        return !now.isBefore(event.getStart_time());
    }

    private boolean inAdmissionLockWindow(TeamEvent event, LocalDateTime now) {
        if (!isLimitedEvent(event) || event.getStart_time() == null) {
            return false;
        }
        LocalDateTime start = event.getStart_time();
        LocalDateTime preLockStart = start.minusDays(1);
        LocalDateTime postLockEnd = start.plusDays(5);
        return !now.isBefore(preLockStart) && now.isBefore(postLockEnd);
    }

    private boolean canRebalance(TeamEvent event, LocalDateTime now, boolean force) {
        if (!isLimitedEvent(event)) {
            return false;
        }
        if (event.getStart_time() == null) {
            return true;
        }
        if (force) {
            return true;
        }
        return !inAdmissionLockWindow(event, now);
    }

    private boolean meetsEligibility(User user, TeamEvent event) {
        int userPoints = user != null && user.getPoints() != null ? user.getPoints() : 0;
        int minRequired = getMinPointsRequired(event);
        int fee = getEntryFeePoints(event);
        if (userPoints < minRequired) {
            return false;
        }
        return !isLimitedEvent(event) || userPoints >= fee;
    }

    private boolean chargeEntryFeeIfNeeded(TeamEventApplicant app, TeamEvent event) {
        int fee = getEntryFeePoints(event);
        if (!isLimitedEvent(event) || fee <= 0) {
            return true;
        }
        if (app.getDeducted_points() != null && app.getDeducted_points() > 0) {
            return true;
        }
        Optional<User> userOpt = userRepository.findById(app.getUser_id());
        if (userOpt.isEmpty()) {
            return false;
        }
        User user = userOpt.get();
        int current = user.getPoints() == null ? 0 : user.getPoints();
        if (current < fee) {
            return false;
        }
        user.setPoints(current - fee);
        userRepository.save(user);
        app.setDeducted_points(fee);
        return true;
    }

    private void refundEntryFeeIfNeeded(TeamEventApplicant app, TeamEvent event, boolean refundable) {
        if (!refundable) {
            return;
        }
        int deducted = app.getDeducted_points() == null ? 0 : app.getDeducted_points();
        if (!isLimitedEvent(event) || deducted <= 0) {
            return;
        }
        userRepository.findById(app.getUser_id()).ifPresent(u -> {
            int current = u.getPoints() == null ? 0 : u.getPoints();
            u.setPoints(current + deducted);
            userRepository.save(u);
        });
        app.setDeducted_points(0);
    }

    private void rebalanceLimitedApplicants(TeamEvent event, boolean force) {
        LocalDateTime now = LocalDateTime.now();
        if (!canRebalance(event, now, force)) {
            return;
        }

        int limit = event.getMax_participants() == null ? 0 : event.getMax_participants();
        if (limit <= 0) {
            return;
        }

        List<TeamEventApplicant> all = applicantRepository.findByEventId(event.getEvent_id());
        List<TeamEventApplicant> candidates = all.stream()
                .filter(a -> a.getStatus() != null && (a.getStatus() == 0 || a.getStatus() == 1))
                .toList();

        if (candidates.isEmpty()) {
            return;
        }

        Map<Integer, User> userMap = userRepository.findAllById(
                        candidates.stream().map(TeamEventApplicant::getUser_id).distinct().toList())
                .stream()
                .collect(Collectors.toMap(User::getUser_id, u -> u));

        List<TeamEventApplicant> eligible = candidates.stream()
                .filter(a -> meetsEligibility(userMap.get(a.getUser_id()), event))
                .sorted(Comparator
                        .comparing((TeamEventApplicant a) -> {
                            User u = userMap.get(a.getUser_id());
                            return u != null && u.getPoints() != null ? u.getPoints() : 0;
                        })
                        .reversed()
                        .thenComparing(a -> a.getApply_time() == null ? LocalDateTime.MAX : a.getApply_time())
                        .thenComparing(TeamEventApplicant::getId))
                .toList();

        boolean changed = false;
        Set<Integer> admitted = new HashSet<>();
        int admittedCount = 0;

        for (TeamEventApplicant app : eligible) {
            if (admittedCount >= limit) {
                break;
            }

            boolean allow = true;
            if (app.getStatus() == null || app.getStatus() != 1) {
                allow = chargeEntryFeeIfNeeded(app, event);
                if (allow) {
                    app.setStatus(1);
                    changed = true;
                }
            }

            if (allow) {
                admitted.add(app.getId());
                admittedCount++;
            }
        }

        for (TeamEventApplicant app : candidates) {
            if (app.getStatus() != null && app.getStatus() == 1 && !admitted.contains(app.getId())) {
                app.setStatus(0);
                // 替换时回退入场扣分
                refundEntryFeeIfNeeded(app, event, true);
                changed = true;
            }
        }

        if (changed) {
            applicantRepository.saveAll(candidates);
        }
    }

    private void autoApproveIfUnlimited(TeamEvent event, TeamEventApplicant applicant) {
        if (isLimitedEvent(event)) {
            return;
        }
        applicant.setStatus(1);
        applicant.setDeducted_points(0);
        applicantRepository.save(applicant);
    }

    @PostMapping
    public TeamEvent createEvent(@RequestBody TeamEvent event) {
        if (event.getTeam_id() == null) {
            throw new RuntimeException("团队不能为空");
        }

        Team team = teamRepository.findById(event.getTeam_id())
                .orElseThrow(() -> new RuntimeException("团队不存在"));

        if (team.getApproval_status() == null || team.getApproval_status() != 1) {
            throw new RuntimeException("该团队已被禁用或删除，无法发布活动");
        }

        if (event.getStatus() == null) {
            event.setStatus(0);
        }
        if (event.getPoints() == null) {
            event.setPoints(0);
        }
        if (event.getMax_participants() != null && event.getMax_participants() <= 0) {
            event.setMax_participants(null);
        }
        if (event.getMin_points_required() == null) {
            event.setMin_points_required(0);
        }
        if (event.getEntry_fee_points() == null) {
            event.setEntry_fee_points(0);
        }

        event.setCreate_time(LocalDateTime.now());
        event.setUpdate_time(LocalDateTime.now());
        return eventRepository.save(event);
    }

    @PutMapping("/{id}")
    public ResponseEntity<TeamEvent> updateEvent(@PathVariable Integer id,
                                                 @RequestParam Integer operatorId,
                                                 @RequestBody TeamEvent patch) {
        Optional<TeamEvent> optional = eventRepository.findById(id);
        if (optional.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
        TeamEvent event = optional.get();
        if (!isTeamCreatorOrLeader(event, operatorId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        if (patch.getTitle() != null) event.setTitle(patch.getTitle());
        if (patch.getDescription() != null) event.setDescription(patch.getDescription());
        if (patch.getStart_time() != null) event.setStart_time(patch.getStart_time());
        if (patch.getEnd_time() != null) event.setEnd_time(patch.getEnd_time());
        if (patch.getStatus() != null) event.setStatus(patch.getStatus());
        if (patch.getPoints() != null) event.setPoints(patch.getPoints());
        if (patch.getMax_participants() != null) {
            event.setMax_participants(patch.getMax_participants() <= 0 ? null : patch.getMax_participants());
        }
        if (patch.getMin_points_required() != null) event.setMin_points_required(Math.max(0, patch.getMin_points_required()));
        if (patch.getEntry_fee_points() != null) event.setEntry_fee_points(Math.max(0, patch.getEntry_fee_points()));

        event.setUpdate_time(LocalDateTime.now());
        TeamEvent saved = eventRepository.save(event);

        if (isLimitedEvent(saved)) {
            rebalanceLimitedApplicants(saved, false);
        }

        return ResponseEntity.ok(saved);
    }

    @GetMapping("/team/{teamId}")
    public List<TeamEvent> listByTeam(@PathVariable Long teamId) {
        if (!isActiveTeam(teamId)) {
            return new ArrayList<>();
        }
        return eventRepository.findActiveByTeamId(teamId, LocalDateTime.now());
    }

    @GetMapping("/creator/{creatorId}")
    public List<TeamEvent> listByCreator(@PathVariable Integer creatorId,
                                         @RequestParam(required = false) String startDate,
                                         @RequestParam(required = false) String endDate,
                                         @RequestParam(required = false, defaultValue = "start") String timeDimension) {
        List<TeamEvent> list = eventRepository.findByCreatorId(creatorId).stream()
                .filter(ev -> isActiveTeam(ev.getTeam_id()))
                .toList();

        LocalDateTime start = parseDateTime(startDate, true);
        LocalDateTime end = parseDateTime(endDate, false);
        if (start != null && end != null) {
            list = list.stream().filter(ev -> {
                LocalDateTime t = "end".equalsIgnoreCase(timeDimension) ? ev.getEnd_time() : ev.getStart_time();
                return t != null && !t.isBefore(start) && !t.isAfter(end);
            }).toList();
        }

        return list;
    }

    @GetMapping("/{id}")
    public ResponseEntity<TeamEvent> getEvent(@PathVariable Integer id) {
        return eventRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    @PutMapping("/{id}/cancel")
    public ResponseEntity<?> cancel(@PathVariable Integer id, @RequestParam Integer operatorId) {
        Optional<TeamEvent> optional = eventRepository.findById(id);
        if (optional.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Event not found");
        }
        TeamEvent event = optional.get();
        if (!isTeamCreatorOrLeader(event, operatorId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        event.setStatus(3);
        event.setUpdate_time(LocalDateTime.now());
        eventRepository.save(event);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Integer id, @RequestParam Integer operatorId) {
        Optional<TeamEvent> optional = eventRepository.findById(id);
        if (optional.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Event not found");
        }
        TeamEvent event = optional.get();
        if (!isTeamCreatorOrLeader(event, operatorId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        eventRepository.delete(event);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{eventId}/apply")
    public ResponseEntity<?> apply(@PathVariable Integer eventId, @RequestBody TeamEventApplicant req) {
        Integer userId = req.getUser_id();
        if (userId == null) {
            return ResponseEntity.badRequest().body("user_id is required");
        }

        Optional<TeamEvent> eventOpt = eventRepository.findById(eventId);
        if (eventOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Event not found");
        }
        TeamEvent event = eventOpt.get();

        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found");
        }
        User user = userOpt.get();

        if (!meetsEligibility(user, event)) {
            return ResponseEntity.badRequest().body("积分未达到活动报名门槛");
        }

        LocalDateTime now = LocalDateTime.now();
        boolean locked = hasStartedAndLocked(event, now);

        Optional<TeamEventApplicant> existingOpt = applicantRepository.findByEventIdAndUserId(eventId, userId);
        TeamEventApplicant applicant = existingOpt.orElseGet(TeamEventApplicant::new);

        if (existingOpt.isPresent()) {
            Integer st = applicant.getStatus();
            if (st != null && (st == 1 || st == 3)) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body("Already applied");
            }
            if (locked && (st == null || st != 1)) {
                return ResponseEntity.badRequest().body("活动已锁定，不能新增报名");
            }
        } else {
            if (locked) {
                return ResponseEntity.badRequest().body("活动已锁定，不能新增报名");
            }
            applicant.setId(null);
            applicant.setEvent_id(eventId);
            applicant.setUser_id(userId);
            applicant.setApply_time(LocalDateTime.now());
            applicant.setDeducted_points(0);
        }

        applicant.setStatus(0);
        applicant.setApply_time(LocalDateTime.now());
        applicant = applicantRepository.save(applicant);

        if (!isLimitedEvent(event)) {
            autoApproveIfUnlimited(event, applicant);
            return ResponseEntity.ok(applicantRepository.findById(applicant.getId()).orElse(applicant));
        }

        rebalanceLimitedApplicants(event, false);
        TeamEventApplicant latest = applicantRepository.findById(applicant.getId()).orElse(applicant);
        return ResponseEntity.ok(latest);
    }

    @DeleteMapping("/{eventId}/applicants/{applicantId}/kick")
    public ResponseEntity<?> kickApplicant(@PathVariable Integer eventId,
                                           @PathVariable Integer applicantId,
                                           @RequestParam Integer operatorId) {
        Optional<TeamEvent> eventOpt = eventRepository.findById(eventId);
        if (eventOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Event not found");
        }
        TeamEvent event = eventOpt.get();
        if (!isTeamCreatorOrLeader(event, operatorId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        Optional<TeamEventApplicant> appOpt = applicantRepository.findById(applicantId);
        if (appOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Applicant not found");
        }
        TeamEventApplicant app = appOpt.get();
        if (!eventId.equals(app.getEvent_id())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("eventId mismatch");
        }

        boolean beforeStart = event.getStart_time() == null || LocalDateTime.now().isBefore(event.getStart_time());
        if (app.getStatus() != null && app.getStatus() == 1) {
            refundEntryFeeIfNeeded(app, event, beforeStart);
        }

        app.setStatus(2);
        app.setFinish_time(LocalDateTime.now());
        applicantRepository.save(app);

        if (isLimitedEvent(event)) {
            rebalanceLimitedApplicants(event, true);
        }

        return ResponseEntity.ok().build();
    }

    @PutMapping("/{eventId}/applicants/{applicantId}/approve/{status}")
    public ResponseEntity<?> approve(@PathVariable Integer eventId,
                                     @PathVariable Integer applicantId,
                                     @PathVariable Integer status,
                                     @RequestParam Integer operatorId) {
        Optional<TeamEvent> evOpt = eventRepository.findById(eventId);
        if (evOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Event not found");
        }
        TeamEvent event = evOpt.get();

        if (!isTeamCreatorOrLeader(event, operatorId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        if (!isLimitedEvent(event)) {
            return ResponseEntity.badRequest().body("不限人数活动已自动通过，无需手动审批");
        }

        Optional<TeamEventApplicant> optional = applicantRepository.findById(applicantId);
        if (optional.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Applicant not found");
        }

        TeamEventApplicant app = optional.get();
        if (!eventId.equals(app.getEvent_id())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("eventId mismatch");
        }

        if (status != null && status == 2) {
            app.setStatus(2);
            refundEntryFeeIfNeeded(app, event, true);
            applicantRepository.save(app);
            rebalanceLimitedApplicants(event, false);
            return ResponseEntity.ok().build();
        }

        rebalanceLimitedApplicants(event, false);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{eventId}/applicants/{applicantId}/complete")
    public ResponseEntity<?> complete(@PathVariable Integer eventId,
                                      @PathVariable Integer applicantId,
                                      @RequestParam(required = false) Integer points,
                                      @RequestParam Integer operatorId) {
        Optional<TeamEventApplicant> optional = applicantRepository.findById(applicantId);
        if (optional.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Applicant not found");
        }
        TeamEventApplicant app = optional.get();
        if (!eventId.equals(app.getEvent_id())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("eventId mismatch");
        }
        Optional<TeamEvent> evOpt = eventRepository.findById(eventId);
        if (evOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Event not found");
        }
        if (!isTeamCreatorOrLeader(evOpt.get(), operatorId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        int award = points != null ? points : 0;
        if (award == 0 && evOpt.get().getPoints() != null) {
            award = evOpt.get().getPoints();
        }
        final int awardedPoints = award;

        app.setPoints(awardedPoints);
        app.setStatus(3);
        app.setFinish_time(LocalDateTime.now());
        applicantRepository.save(app);

        userRepository.findById(app.getUser_id()).ifPresent(u -> {
            int current = u.getPoints() == null ? 0 : u.getPoints();
            u.setPoints(current + awardedPoints);
            userRepository.save(u);
        });

        return ResponseEntity.ok().build();
    }

    @GetMapping("/{eventId}/applicants")
    public List<TeamEventApplicant> listApplicants(@PathVariable Integer eventId,
                                                   @RequestParam(required = false) Integer status) {
        Optional<TeamEvent> eventOpt = eventRepository.findById(eventId);
        eventOpt.ifPresent(event -> rebalanceLimitedApplicants(event, false));

        List<TeamEventApplicant> applicants;
        if (status == null) {
            applicants = applicantRepository.findByEventId(eventId);
        } else {
            applicants = applicantRepository.findByEventIdAndStatus(eventId, status);
        }

        eventOpt.ifPresent(event -> {
            for (TeamEventApplicant applicant : applicants) {
                if (applicant.getPoints() == null) {
                    applicant.setPoints(event.getPoints() != null ? event.getPoints() : 0);
                }
            }
        });

        return applicants;
    }

    @GetMapping("/{eventId}/ranking")
    public ResponseEntity<List<RankingItem>> ranking(@PathVariable Integer eventId) {
        if (!eventRepository.existsById(eventId)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }

        List<TeamEventApplicant> participants = applicantRepository.findByEventId(eventId).stream()
                .filter(a -> {
                    Integer st = a.getStatus();
                    return st != null && (st == 1 || st == 3);
                })
                .toList();

        List<RankingItem> items = new ArrayList<>();
        participants.stream()
                .sorted(Comparator
                        .comparing((TeamEventApplicant a) -> a.getPoints() == null ? 0 : a.getPoints()).reversed()
                        .thenComparing(a -> a.getFinish_time() == null ? LocalDateTime.MAX : a.getFinish_time()))
                .forEachOrdered(new java.util.function.Consumer<>() {
                    private int index = 0;
                    private int currentRank = 0;
                    private Integer lastPoints = null;

                    @Override
                    public void accept(TeamEventApplicant a) {
                        int pts = a.getPoints() == null ? 0 : a.getPoints();
                        if (lastPoints == null || pts != lastPoints) {
                            currentRank = index + 1;
                            lastPoints = pts;
                        }
                        index++;

                        String username = userRepository.findById(a.getUser_id())
                                .map(u -> u.getNickname() != null ? u.getNickname() : u.getUsername())
                                .orElse("用户" + a.getUser_id());

                        items.add(new RankingItem(currentRank, a.getUser_id(), username, pts,
                                a.getStatus(), a.getFinish_time()));
                    }
                });

        return ResponseEntity.ok(items);
    }

    public record RankingItem(int rank, Integer userId, String username, Integer points, Integer status,
                              LocalDateTime finishTime) {}

    @GetMapping("/{eventId}/checkin/today")
    public ResponseEntity<?> getTodayCheckinStatus(@PathVariable Integer eventId,
                                                   @RequestParam Integer userId) {
        if (!eventRepository.existsById(eventId)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("活动不存在");
        }

        LocalDate today = LocalDate.now();
        Optional<TeamEventDailyCheckin> checkin = dailyCheckinRepository
                .findByEventIdAndUserIdAndCheckinDate(eventId, userId, today);

        if (checkin.isPresent()) {
            return ResponseEntity.ok(checkin.get());
        }

        TeamEventDailyCheckin emptyCheckin = new TeamEventDailyCheckin();
        emptyCheckin.setEventId(eventId);
        emptyCheckin.setUserId(userId);
        emptyCheckin.setCheckinDate(today);
        emptyCheckin.setStatus(0);
        emptyCheckin.setPointsAwarded(0);
        return ResponseEntity.ok(emptyCheckin);
    }

    @PostMapping("/{eventId}/checkin")
    public ResponseEntity<?> dailyCheckin(@PathVariable Integer eventId,
                                          @RequestParam Integer userId) {
        Optional<TeamEvent> eventOpt = eventRepository.findById(eventId);
        if (eventOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("活动不存在");
        }

        TeamEvent event = eventOpt.get();
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = LocalDate.now();

        if (event.getStatus() == null || event.getStatus() != 1) {
            return ResponseEntity.badRequest().body("活动未开始或已结束");
        }

        if (event.getStart_time() != null && now.isBefore(event.getStart_time())) {
            return ResponseEntity.badRequest().body("活动尚未开始");
        }
        if (event.getEnd_time() != null && now.isAfter(event.getEnd_time())) {
            return ResponseEntity.badRequest().body("活动已结束");
        }

        Optional<TeamEventApplicant> applicant = applicantRepository.findByEventIdAndUserId(eventId, userId);
        if (applicant.isEmpty() || applicant.get().getStatus() != 1) {
            return ResponseEntity.badRequest().body("您未报名或报名未通过审核");
        }

        Optional<TeamEventDailyCheckin> existingCheckin = dailyCheckinRepository
                .findByEventIdAndUserIdAndCheckinDate(eventId, userId, today);

        if (existingCheckin.isPresent() && existingCheckin.get().getStatus() == 1) {
            return ResponseEntity.badRequest().body("今日已完成打卡");
        }

        TeamEventDailyCheckin checkin = existingCheckin.orElse(new TeamEventDailyCheckin());
        checkin.setEventId(eventId);
        checkin.setUserId(userId);
        checkin.setCheckinDate(today);
        checkin.setStatus(1);
        checkin.setCheckinTime(now);

        int pointsToAward = event.getPoints() != null ? event.getPoints() : 0;
        checkin.setPointsAwarded(pointsToAward);
        dailyCheckinRepository.save(checkin);

        if (pointsToAward > 0) {
            userRepository.findById(userId).ifPresent(u -> {
                int currentPoints = u.getPoints() != null ? u.getPoints() : 0;
                u.setPoints(currentPoints + pointsToAward);
                userRepository.save(u);
            });
        }

        return ResponseEntity.ok(checkin);
    }

    @GetMapping("/{eventId}/checkin/history")
    public ResponseEntity<?> getCheckinHistory(@PathVariable Integer eventId,
                                               @RequestParam Integer userId) {
        if (!eventRepository.existsById(eventId)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("活动不存在");
        }

        List<TeamEventDailyCheckin> history = dailyCheckinRepository.findByEventIdAndUserId(eventId, userId);
        return ResponseEntity.ok(history);
    }

    @GetMapping("/{eventId}/checkin/ranking")
    public ResponseEntity<?> getDailyCheckinRanking(@PathVariable Integer eventId) {
        if (!eventRepository.existsById(eventId)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("活动不存在");
        }

        List<Object[]> rawRanking = dailyCheckinRepository.findRankingByEventId(eventId);

        List<DailyRankingItem> ranking = new ArrayList<>();
        int lastPoints = -1;
        int displayRank = 0;

        for (int i = 0; i < rawRanking.size(); i++) {
            Object[] row = rawRanking.get(i);
            Integer userId = (Integer) row[0];
            Integer totalPoints = ((Number) row[1]).intValue();
            Long totalDays = ((Number) row[2]).longValue();

            if (totalPoints != lastPoints) {
                displayRank = i + 1;
                lastPoints = totalPoints;
            }

            String username = userRepository.findById(userId)
                    .map(u -> u.getNickname() != null ? u.getNickname() : u.getUsername())
                    .orElse("用户" + userId);

            ranking.add(new DailyRankingItem(displayRank, userId, username, totalPoints, totalDays.intValue()));
        }

        return ResponseEntity.ok(ranking);
    }

    @GetMapping("/{eventId}/checkin/stats")
    public ResponseEntity<?> getUserCheckinStats(@PathVariable Integer eventId,
                                                 @RequestParam Integer userId) {
        if (!eventRepository.existsById(eventId)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("活动不存在");
        }

        Long completedDays = dailyCheckinRepository.countCompletedDaysByEventIdAndUserId(eventId, userId);
        Integer totalPoints = dailyCheckinRepository.sumPointsByEventIdAndUserId(eventId, userId);

        LocalDate today = LocalDate.now();
        Optional<TeamEventDailyCheckin> todayCheckin = dailyCheckinRepository
                .findByEventIdAndUserIdAndCheckinDate(eventId, userId, today);

        CheckinStats stats = new CheckinStats(
                completedDays != null ? completedDays.intValue() : 0,
                totalPoints != null ? totalPoints : 0,
                todayCheckin.isPresent() && todayCheckin.get().getStatus() == 1
        );

        return ResponseEntity.ok(stats);
    }

    public record DailyRankingItem(int rank, Integer userId, String username, Integer totalPoints, int totalDays) {}

    public record CheckinStats(int completedDays, int totalPoints, boolean todayCompleted) {}

    @GetMapping("/user/{userId}/approved")
    public ResponseEntity<List<UserEventTask>> getApprovedEventsForUser(@PathVariable Integer userId) {
        List<TeamEventApplicant> applicants = applicantRepository.findByUserIdAndStatus(userId, 1);
        if (applicants.isEmpty()) {
            return ResponseEntity.ok(new ArrayList<>());
        }

        LocalDate today = LocalDate.now();
        List<UserEventTask> result = new ArrayList<>();
        for (TeamEventApplicant app : applicants) {
            Optional<TeamEvent> evOpt = eventRepository.findById(app.getEvent_id());
            if (evOpt.isEmpty()) continue;
            TeamEvent ev = evOpt.get();
            if (!isActiveTeam(ev.getTeam_id())) continue;
            if (ev.getStatus() == null || ev.getStatus() != 1) continue;
            if (ev.getEnd_time() != null && LocalDateTime.now().isAfter(ev.getEnd_time())) continue;

            Optional<TeamEventDailyCheckin> todayCheckin = dailyCheckinRepository
                    .findByEventIdAndUserIdAndCheckinDate(ev.getEvent_id(), userId, today);
            int todayStatus = todayCheckin.map(c -> c.getStatus() != null ? c.getStatus() : 0).orElse(0);
            LocalDateTime todayTime = todayCheckin.map(TeamEventDailyCheckin::getCheckinTime).orElse(null);

            result.add(new UserEventTask(
                    ev.getEvent_id(),
                    ev.getTitle(),
                    ev.getDescription(),
                    ev.getStart_time(),
                    ev.getEnd_time(),
                    ev.getStatus(),
                    ev.getPoints(),
                    todayStatus,
                    todayTime
            ));
        }

        return ResponseEntity.ok(result);
    }

    public record UserEventTask(Integer eventId, String title, String description,
                                LocalDateTime startTime, LocalDateTime endTime,
                                Integer eventStatus, Integer points,
                                Integer todayCheckinStatus, LocalDateTime todayCheckinTime) {}

    private LocalDateTime parseDateTime(String value, boolean startOfDay) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            if (value.length() == 10) {
                LocalDate d = LocalDate.parse(value);
                return startOfDay ? d.atStartOfDay() : d.atTime(23, 59, 59);
            }
            return LocalDateTime.parse(value.replace(" ", "T"));
        } catch (DateTimeParseException ignored) {
            return null;
        }
    }
}
