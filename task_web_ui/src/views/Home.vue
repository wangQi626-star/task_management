<template>
  <div class="home-container">
    <div v-if="userRole === 'ADMIN'">
      <AdminDashboard />
    </div>

    <div v-else class="user-home">
      <div class="toolbar">
        <div><span class="title">{{ viewTitle }}</span></div>
        <div class="view-switch">
          <el-button-group>
            <el-button :type="currentView === 'timeGridDay' ? 'primary' : 'default'" @click="switchView('timeGridDay')">日视图</el-button>
            <el-button :type="currentView === 'timeGridWeek' ? 'primary' : 'default'" @click="switchView('timeGridWeek')">周视图</el-button>
            <el-button :type="currentView === 'customRange' ? 'primary' : 'default'" @click="switchView('customRange')">自定义时间段</el-button>
            <el-button :type="currentView === 'dayGridMonth' ? 'primary' : 'default'" @click="switchView('dayGridMonth')">月视图</el-button>
          </el-button-group>
        </div>
      </div>

      <div class="query-row" v-if="currentView === 'timeGridDay'">
        <span>标签筛选：</span>
        <el-select v-model="dayFilterTag" clearable placeholder="全部标签" style="width: 180px">
          <el-option v-for="t in taskTags" :key="t" :label="t" :value="t" />
        </el-select>
      </div>

      <div class="query-row" v-if="currentView === 'customRange'">
        <span>时间范围：</span>
        <el-date-picker
          v-model="customRange"
          type="daterange"
          value-format="YYYY-MM-DD"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="截止日期"
        />
      </div>

      <el-row :gutter="20">
        <el-col :span="16">
          <el-card v-if="currentView === 'timeGridDay'" shadow="hover" class="list-card">
            <div v-if="filteredDayTasks.length === 0" class="empty">今天暂无事务</div>
            <div v-else class="task-list">
              <div v-for="task in filteredDayTasks" :key="task.task_id" class="task-row" @click="openDetail(task)">
                <div class="priority-tag">
                  <el-tag size="default" :type="priorityType(task.priority)" effect="dark">{{ priorityLabel(task.priority) }}</el-tag>
                </div>
                <div class="task-main">
                  <div class="task-title">{{ task.title }}</div>
                  <div class="task-meta">
                    <el-tag size="small" :color="tagColor(task.tag)" effect="dark" style="border: none; color: #fff">{{ task.tag || "未分类" }}</el-tag>
                  </div>
                </div>
                <div class="task-action">
                  <el-button v-if="task.status !== 2" type="success" size="small" @click.stop="completeTask(task)">完成</el-button>
                  <el-button v-if="isChallengeTask(task)" type="warning" size="small" @click.stop="reportChallenge(task)">举报挑战</el-button>
                  <el-tag v-if="task.status === 2" type="success" effect="dark">已完成</el-tag>
                </div>
              </div>
            </div>
          </el-card>

          <el-card v-else-if="currentView === 'timeGridWeek'" shadow="hover" class="list-card">
            <div class="week-view">
              <div v-for="day in weekDayOrder" :key="day" class="day-section">
                <div class="day-header">{{ day }}</div>
                <div v-if="Object.keys(weekTaskTree[day] || {}).length === 0" class="empty">暂无事务</div>
                <div v-else class="tag-tree">
                  <el-collapse>
                    <el-collapse-item v-for="(tagTasks, tag) in weekTaskTree[day]" :key="`${day}-${tag}`" :title="`${tag}（${tagTasks.length}）`">
                      <div class="day-task-list">
                        <div v-for="task in tagTasks" :key="task.task_id" class="task-row" @click="openDetail(task)">
                          <div class="priority-tag">
                            <el-tag size="default" :type="priorityType(task.priority)" effect="dark">{{ priorityLabel(task.priority) }}</el-tag>
                          </div>
                          <div class="task-main">
                            <div class="task-title">{{ task.title }}</div>
                          </div>
                          <div class="task-action">
                            <el-button v-if="task.status !== 2" type="success" size="small" @click.stop="completeTask(task)">完成</el-button>
                            <el-button v-if="isChallengeTask(task)" type="warning" size="small" @click.stop="reportChallenge(task)">举报挑战</el-button>
                            <el-tag v-if="task.status === 2" type="success" effect="dark">已完成</el-tag>
                          </div>
                        </div>
                      </div>
                    </el-collapse-item>
                  </el-collapse>
                </div>
              </div>
            </div>
          </el-card>

          <el-card v-else-if="currentView === 'customRange'" shadow="hover" class="list-card">
            <div v-if="customRangeTasks.length === 0" class="empty">该时间段内暂无事务</div>
            <div v-else class="task-list">
              <div v-for="task in customRangeTasks" :key="task.task_id" class="task-row" @click="openDetail(task)">
                <div class="priority-tag">
                  <el-tag size="default" :type="priorityType(task.priority)" effect="dark">{{ priorityLabel(task.priority) }}</el-tag>
                </div>
                <div class="task-main">
                  <div class="task-title">{{ task.title }}</div>
                  <div class="task-meta">{{ formatRange(task.start_time, task.end_time) }}</div>
                </div>
                <div class="task-action">
                  <el-button v-if="task.status !== 2" type="success" size="small" @click.stop="completeTask(task)">完成</el-button>
                  <el-button v-if="isChallengeTask(task)" type="warning" size="small" @click.stop="reportChallenge(task)">举报挑战</el-button>
                  <el-tag v-if="task.status === 2" type="success" effect="dark">已完成</el-tag>
                </div>
              </div>
            </div>
          </el-card>

          <el-card v-else-if="currentView === 'dayGridMonth'" shadow="hover" body-style="padding: 0;">
            <FullCalendar :key="'month-calendar'" ref="monthCalendarRef" :options="monthCalendarOptions" />
          </el-card>
        </el-col>

        <el-col :span="8">
          <el-card shadow="hover" header="系统公告" class="list-card notice-card">
            <div v-for="notice in notices" :key="notice.id" class="notice-item">
              <el-link type="primary" :underline="false" @click="openNoticeDetail(notice)">{{ notice.title }}</el-link>
            </div>
            <el-empty v-if="notices.length === 0" :image-size="60" description="暂无公告" />
          </el-card>
        </el-col>
      </el-row>

      <el-drawer v-model="detailVisible" size="30%" title="事务详情">
        <div v-if="currentTask">
          <div class="detail-title">{{ currentTask.title }}</div>
          <p class="muted">{{ currentTask.description || "无描述" }}</p>
          <el-descriptions :column="1" border>
            <el-descriptions-item label="标签">{{ currentTask.tag || "未分类" }}</el-descriptions-item>
            <el-descriptions-item label="优先级">{{ priorityLabel(currentTask.priority) }}</el-descriptions-item>
            <el-descriptions-item label="重复">{{ repeatLabel(currentTask.repeat_rule) }}</el-descriptions-item>
            <el-descriptions-item label="时间">{{ formatRange(currentTask.start_time, currentTask.end_time) }}</el-descriptions-item>
            <el-descriptions-item label="状态">{{ statusLabel(currentTask) }}</el-descriptions-item>
          </el-descriptions>
          <div class="drawer-actions">
            <el-button v-if="currentTask.status !== 2" type="primary" @click="completeTask(currentTask)">标记完成</el-button>
            <el-button v-if="isChallengeTask(currentTask)" type="warning" @click="reportChallenge(currentTask)">举报挑战</el-button>
            <el-button @click="detailVisible = false">关闭</el-button>
          </div>
        </div>
      </el-drawer>

      <el-dialog v-model="noticeDetailVisible" :title="currentNotice?.title" width="500px">
        <p style="white-space: pre-wrap">{{ currentNotice?.content }}</p>
        <p style="color: #909399; font-size: 13px; margin-top: 16px">发布时间: {{ currentNotice?.create_time }}</p>
        <template #footer>
          <el-button @click="noticeDetailVisible = false">关闭</el-button>
        </template>
      </el-dialog>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from "vue";
import FullCalendar from "@fullcalendar/vue3";
import dayGridPlugin from "@fullcalendar/daygrid";
import timeGridPlugin from "@fullcalendar/timegrid";
import dayjs from "dayjs";
import AdminDashboard from "./admin/AdminDashboard.vue";
import request from "../utils/request";
import { ElMessage, ElNotification, ElMessageBox } from "element-plus";

const user = JSON.parse(localStorage.getItem("user") || "{}");
const userRole = ref(user.role || "");
const notices = ref([]);
const tasks = ref([]);
const dayTasks = ref([]);
const currentTask = ref(null);
const detailVisible = ref(false);
const currentView = ref("timeGridDay");
const currentNotice = ref(null);
const noticeDetailVisible = ref(false);
const monthCalendarRef = ref();
const reminderIds = ref(new Set());
let reminderTimer;
let currentViewStart = dayjs().startOf("month");
let currentViewEnd = dayjs().endOf("month");

const dayFilterTag = ref("");
const customRange = ref([]);
const weekDayOrder = ["周一", "周二", "周三", "周四", "周五", "周六", "周日"];

const taskTags = computed(() => {
  return Array.from(new Set((tasks.value || []).map((t) => t.tag).filter(Boolean)));
});

const isHiddenChallenge = (task) => {
  if (!isChallengeTask(task)) return false;
  if (task?.status === 2) return true;
  if (!task?.end_time) return false;
  return dayjs(task.end_time).isBefore(dayjs());
};

const filteredDayTasks = computed(() => {
  let result = dayTasks.value.filter((t) => t.status !== 2).filter((t) => !isHiddenChallenge(t));
  if (!dayFilterTag.value) return result;
  return result.filter((t) => t.tag === dayFilterTag.value);
});

const customRangeTasks = computed(() => {
  if (!customRange.value || customRange.value.length !== 2) return [];
  const start = dayjs(customRange.value[0]);
  const end = dayjs(customRange.value[1]);
  return (tasks.value || []).filter((t) => {
    if (t.status === 2 || isHiddenChallenge(t)) return false;
    const s = t.start_time ? dayjs(t.start_time) : null;
    const e = t.end_time ? dayjs(t.end_time) : null;
    if (s && e) return !e.isBefore(start) && !s.isAfter(end);
    if (s) return !s.isBefore(start) && !s.isAfter(end);
    if (e) return !e.isBefore(start) && !e.isAfter(end);
    return false;
  });
});

const viewTitle = computed(() => {
  const map = {
    timeGridDay: "今日事务",
    timeGridWeek: "每周事务",
    customRange: "自定义时间段事务",
    dayGridMonth: "月视图",
  };
  return map[currentView.value] || "今日事务";
});

const weekTaskTree = computed(() => {
  const result = {};
  weekDayOrder.forEach((d) => (result[d] = {}));

  const today = dayjs();
  const startOfWeek = today.startOf("week").add(1, "day");

  (tasks.value || []).forEach((task) => {
    for (let i = 0; i < 7; i++) {
      const targetDate = startOfWeek.clone().add(i, "day");
      const targetWeekday = targetDate.day();
      let shouldShow = false;

      const start = task.start_time ? dayjs(task.start_time) : null;
      const end = task.end_time ? dayjs(task.end_time) : null;

      if (task.repeat_rule && task.repeat_rule !== "once") {
        if (task.repeat_rule === "daily") shouldShow = true;
        else if (task.repeat_rule === "weekday") shouldShow = targetWeekday >= 1 && targetWeekday <= 5;
        else if (task.repeat_rule === "weekend") shouldShow = targetWeekday === 0 || targetWeekday === 6;
        else if (task.repeat_rule.startsWith("weekly-")) {
          const n = parseInt(task.repeat_rule.split("-")[1]);
          const m = n === 7 ? 0 : n;
          shouldShow = targetWeekday === m;
        }
      } else if (start || end) {
        const dayStart = targetDate.startOf("day");
        const dayEnd = targetDate.endOf("day");
        if (start && end) {
          shouldShow = !end.isBefore(dayStart) && !start.isAfter(dayEnd);
        } else if (start) {
          shouldShow = start.isSame(targetDate, "day");
        } else {
          shouldShow = end.isSame(targetDate, "day");
        }
      }

      if (shouldShow) {
        const dayIndex = targetWeekday === 0 ? 6 : targetWeekday - 1;
        const day = weekDayOrder[dayIndex];
        const tag = task.tag || "未分类";
        if (!result[day][tag]) result[day][tag] = [];
        result[day][tag].push(task);
      }
    }
  });

  Object.keys(result).forEach((day) => {
    Object.keys(result[day]).forEach((tag) => {
      result[day][tag].sort((a, b) => (b.priority || 0) - (a.priority || 0));
    });

    const ordered = {};
    const tags = Object.keys(result[day]).sort((a, b) => {
      if (a === "团队挑战" && b !== "团队挑战") return 1;
      if (a !== "团队挑战" && b === "团队挑战") return -1;
      return a.localeCompare(b, "zh-Hans-CN");
    });
    tags.forEach((tag) => {
      ordered[tag] = result[day][tag];
    });
    result[day] = ordered;
  });

  return result;
});

const switchView = (view) => {
  currentView.value = view;
  calculateDayTasks(new Date());
};

const priorityLabel = (p) => ({ 3: "紧急", 2: "重要", 1: "一般" })[p] || "一般";
const priorityType = (p) => ({ 3: "danger", 2: "warning", 1: "info" })[p] || "info";
const statusLabel = (task) => {
  if ((task?.status ?? 0) === 2) return "已完成";
  if (task?.end_time && dayjs(task.end_time).isBefore(dayjs())) return "逾期";
  return "未完成";
};
const repeatLabel = (r) => {
  const map = { once: "一次", daily: "每日", weekday: "工作日", weekend: "周末" };
  if (r?.startsWith("weekly-")) return `每周${r.split("-")[1]}`;
  return map[r] || "一次";
};

const tagColor = (tag) => {
  const map = { 学习: "#409EFF", 工作: "#67C23A", 旅游: "#E6A23C", 团队挑战: "#F56C6C" };
  return map[tag] || "#909399";
};

const priorityColor = (priority) => {
  const map = { 3: "#F56C6C", 2: "#E6A23C", 1: "#409EFF" };
  return map[priority] || "#909399";
};

const formatRange = (start, end) => {
  const s = start ? dayjs(start).format("MM-DD") : "未设";
  if (!end) return s;
  const e = dayjs(end).format("MM-DD");
  return s === e ? s : `${s} ~ ${e}`;
};

const isChallengeTask = (task) => {
  if (!task) return false;
  return task.tag === "团队挑战" || Number(task.challenge_points || 0) > 0;
};

const clampEvent = (task) => {
  let start = task.start_time ? dayjs(task.start_time) : dayjs().hour(9).minute(0);
  let end = task.end_time ? dayjs(task.end_time) : start.add(1, "hour");
  if (!end.isAfter(start)) end = start.add(1, "hour");
  if (end.diff(start, "hour") > 12) end = start.add(1, "hour");
  return { start: start.toISOString(), end: end.toISOString() };
};

const buildEvents = (list) => {
  const events = [];
  list.forEach((t) => {
    const { start, end } = clampEvent(t);
    if (t.repeat_rule && t.repeat_rule !== "once") {
      let d = currentViewStart.clone();
      while (d.isBefore(currentViewEnd)) {
        const w = d.day();
        let ok = false;
        if (t.repeat_rule === "daily") ok = true;
        else if (t.repeat_rule === "weekday") ok = w >= 1 && w <= 5;
        else if (t.repeat_rule === "weekend") ok = w === 0 || w === 6;
        else if (t.repeat_rule.startsWith("weekly-")) {
          const n = parseInt(t.repeat_rule.split("-")[1]);
          ok = (n === 7 ? 0 : n) === w;
        }
        if (ok) {
          const es = dayjs(start).year(d.year()).month(d.month()).date(d.date());
          const ee = dayjs(end).year(d.year()).month(d.month()).date(d.date());
          events.push({
            id: `${t.task_id}-${d.format("YYYY-MM-DD")}`,
            title: t.title,
            start: es.toISOString(),
            end: ee.toISOString(),
            backgroundColor: priorityColor(t.priority),
            borderColor: priorityColor(t.priority),
            allDay: false,
            extendedProps: { rawTask: t },
          });
        }
        d = d.add(1, "day");
      }
    } else {
      events.push({
        id: t.task_id,
        title: t.title,
        start,
        end,
        backgroundColor: priorityColor(t.priority),
        borderColor: priorityColor(t.priority),
        allDay: false,
        extendedProps: { rawTask: t },
      });
    }
  });
  return events;
};

const refreshTasks = async () => {
  if (!user.user_id) return;
  const res = await request.get(`/tasks/user/${user.user_id}`);
  tasks.value = (res.data || []).filter((t) => t.status !== 2).filter((t) => !isHiddenChallenge(t));

  const monthApi = monthCalendarRef.value?.getApi();
  monthApi?.removeAllEvents();
  monthApi?.addEventSource(buildEvents(tasks.value));

  calculateDayTasks(new Date());
  checkReminders();
};

const calculateDayTasks = (date) => {
  const target = dayjs(date);
  const targetWeekday = target.day();
  const filtered = (tasks.value || []).filter((t) => {
    const start = t.start_time ? dayjs(t.start_time) : null;
    const end = t.end_time ? dayjs(t.end_time) : null;
    if (t.repeat_rule && t.repeat_rule !== "once") {
      if (t.repeat_rule === "daily") return true;
      if (t.repeat_rule === "weekday") return targetWeekday >= 1 && targetWeekday <= 5;
      if (t.repeat_rule === "weekend") return targetWeekday === 0 || targetWeekday === 6;
      if (t.repeat_rule.startsWith("weekly-")) {
        const n = parseInt(t.repeat_rule.split("-")[1]);
        const m = n === 7 ? 0 : n;
        return targetWeekday === m;
      }
    }
    if (start || end) {
      const dayStart = target.startOf("day");
      const dayEnd = target.endOf("day");
      if (start && end) return !end.isBefore(dayStart) && !start.isAfter(dayEnd);
      if (start) return start.isSame(target, "day");
      return end.isSame(target, "day");
    }
    if (t.create_time) return dayjs(t.create_time).isSame(target, "day");
    return true;
  });

  const taskMap = new Map();
  filtered.forEach((task) => {
    if (task.repeat_rule && task.repeat_rule !== "once") {
      const key = `${task.title}_${task.user_id}_${task.repeat_rule}`;
      const old = taskMap.get(key);
      if (!old || new Date(task.end_time) > new Date(old.end_time)) taskMap.set(key, task);
    } else {
      taskMap.set(task.task_id, task);
    }
  });

  dayTasks.value = Array.from(taskMap.values()).sort((a, b) => (b.priority || 0) - (a.priority || 0));
};

const openDetail = (task) => {
  currentTask.value = task;
  detailVisible.value = true;
};

const openNoticeDetail = (notice) => {
  currentNotice.value = notice;
  noticeDetailVisible.value = true;
};

const completeTask = async (task) => {
  const res = await request.put(`/tasks/${task.task_id}/complete`, null, {
    params: { userId: user.user_id },
  });
  const result = res?.data;
  if (result?.isChallenge) {
    if ((result.pointsAwarded || 0) > 0) {
      const localUser = JSON.parse(localStorage.getItem("user") || "{}");
      const current = Number(localUser.points || 0);
      localUser.points = current + Number(result.pointsAwarded || 0);
      localStorage.setItem("user", JSON.stringify(localUser));
      window.dispatchEvent(new Event("userUpdated"));
    }
    ElMessage.success(
      `你的挑战：${result.title}已完成${result.pointsAwarded > 0 ? `，获得${result.pointsAwarded}积分` : ""}`,
    );
  } else {
    ElMessage.success("已完成");
  }
  detailVisible.value = false;
  await refreshTasks();
};

const reportChallenge = async (task) => {
  if (!isChallengeTask(task)) {
    ElMessage.warning("仅挑战任务可举报");
    return;
  }
  try {
    const { value } = await ElMessageBox.prompt("请输入举报原因", "举报挑战", {
      confirmButtonText: "提交",
      cancelButtonText: "取消",
      inputType: "textarea",
      inputPlaceholder: "请描述问题",
      inputValidator: (v) => {
        if (!v || !String(v).trim()) return "举报原因不能为空";
        return true;
      },
    });

    await request.post(`/tasks/${task.task_id}/report`, {
      reporterId: user.user_id,
      reason: String(value).trim(),
    });
    ElMessage.success("举报已提交，等待管理员处理");
  } catch (_) {
    // 用户取消
  }
};

const monthCalendarOptions = {
  plugins: [dayGridPlugin, timeGridPlugin],
  locale: "zh-cn",
  initialView: "dayGridMonth",
  headerToolbar: false,
  displayEventTime: false,
  dayMaxEvents: true,
  expandRows: true,
  events: [],
  navLinks: true,
  selectable: true,
  eventClick: (info) => openDetail(info.event.extendedProps.rawTask),
  dateClick: () => switchView("timeGridDay"),
  datesSet: (info) => {
    currentViewStart = dayjs(info.start);
    currentViewEnd = dayjs(info.end);
    refreshTasks();
  },
};

const checkReminders = () => {
  const now = dayjs();
  (tasks.value || []).forEach((t) => {
    if (!t.end_time || t.status === 2) return;
    const diff = dayjs(t.end_time).diff(now, "minute");
    const windowMinutes = t.remind_minutes_before || 60;
    if (diff <= windowMinutes && diff >= 0 && !reminderIds.value.has(t.task_id)) {
      reminderIds.value.add(t.task_id);
      ElNotification({ title: "事务即将截止", message: `${t.title} 将在 ${diff} 分钟后截止`, type: "warning" });
    }
  });
};

const loadNotices = async () => {
  const res = await request.get(`/leader/notices/list/${user.user_id}`);
  notices.value = res.data || [];
};

const showTodayTodoPromptIfNeeded = async () => {
  const loginToken = localStorage.getItem("loginToken");
  if (!loginToken || !user.user_id) return;

  const key = `todoPromptShown:${loginToken}`;
  if (sessionStorage.getItem(key)) return;

  try {
    const res = await request.get(`/tasks/user/${user.user_id}/today-todo-count`);
    const count = res.data?.count ?? 0;
    await ElMessageBox.alert(`你今日有 ${count} 个待办事项。`, "登录提醒", {
      confirmButtonText: "知道了",
      type: "info",
    });
    sessionStorage.setItem(key, "1");
  } catch (_) {
    // ignore
   }
 };

onMounted(async () => {
  if (userRole.value === "ADMIN") return;
  await Promise.all([refreshTasks(), loadNotices()]);
  await showTodayTodoPromptIfNeeded();
  reminderTimer = setInterval(checkReminders, 60 * 1000);
});

onUnmounted(() => {
  if (reminderTimer) clearInterval(reminderTimer);
});
</script>

<style scoped>
.home-container {
  padding: 20px;
}

.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.title {
  font-size: 18px;
  font-weight: 600;
  margin-right: 8px;
}

.view-switch {
  display: flex;
  align-items: center;
  gap: 8px;
}

.query-row {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
}

.list-card {
  margin-top: 12px;
}

.task-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.task-row {
  display: flex;
  align-items: center;
  padding: 12px 15px;
  border: 1px solid #f1f2f5;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
  gap: 12px;
  background-color: #fff;
}

.task-row:hover {
  box-shadow: 0 6px 16px rgba(0, 0, 0, 0.06);
  transform: translateY(-2px);
}

.priority-tag {
  flex-shrink: 0;
}

.task-main {
  flex: 1;
  min-width: 0;
}

.task-title {
  font-weight: 600;
  margin-bottom: 6px;
  font-size: 15px;
}

.task-meta {
  color: #606266;
  font-size: 13px;
}

.task-action {
  flex-shrink: 0;
}

.empty {
  color: #909399;
  text-align: center;
  padding: 20px 0;
}

.week-view {
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.day-section {
  border: 1px solid #ebeef5;
  border-radius: 8px;
  overflow: hidden;
}

.day-header {
  background-color: #f5f7fa;
  padding: 12px 15px;
  font-weight: 600;
  font-size: 15px;
  color: #303133;
  border-bottom: 1px solid #ebeef5;
}

.tag-tree {
  padding: 10px;
}

.day-task-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 6px 0;
}

.notice-card {
  position: sticky;
  top: 20px;
}

.notice-item {
  padding: 8px 0;
  border-bottom: 1px dashed #ebeef5;
}

.detail-title {
  font-size: 18px;
  font-weight: 700;
  margin-bottom: 10px;
}

.drawer-actions {
  margin-top: 16px;
  display: flex;
  gap: 8px;
}

.muted {
  color: #909399;
}
</style>
