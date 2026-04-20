<template>
  <div class="tasks-container">
    <div class="action-section" style="margin-bottom: 15px">
      <el-button type="primary" @click="openAdd">新增个人事务</el-button>
    </div>

    <div class="filter-section" style="margin-bottom: 20px">
      <span style="margin-right: 10px; font-weight: 500">标签：</span>
      <el-select
        v-model="filterTag"
        placeholder="按标签筛选"
        clearable
        filterable
        @change="loadTasks"
        style="width: 200px"
      >
        <el-option
          v-for="opt in tagOptions"
          :key="opt"
          :label="opt"
          :value="opt"
        />
      </el-select>
    </div>

    <el-table :data="taskList" border stripe v-loading="loading">
      <el-table-column prop="title" label="任务标题" />

      <el-table-column label="优先级" width="120" align="center">
        <template #default="scope">
          <el-tag
            :color="getPriorityColor(scope.row.priority)"
            effect="dark"
            style="border: none; color: white"
          >
            {{ getPriorityLabel(scope.row.priority) }}
          </el-tag>
        </template>
      </el-table-column>

      <el-table-column prop="tag" label="标签" width="100" />

      <el-table-column label="状态" width="120">
        <template #default="scope">
          <el-tag :type="statusTag(scope.row)">{{
            statusText(scope.row)
          }}</el-tag>
        </template>
      </el-table-column>

      <el-table-column label="完成时间" width="140">
        <template #default="scope">
          {{ completionTimeText(scope.row) }}
        </template>
      </el-table-column>

      <el-table-column label="操作" width="220">
        <template #default="scope">
          <el-button
            v-if="canComplete(scope.row)"
            size="small"
            type="primary"
            link
            @click="moveNext(scope.row)"
          >
            {{ actionLabel(scope.row) }}
          </el-button>
          <el-button
            v-if="!isEventRow(scope.row) && !isChallengeRow(scope.row)"
            size="small"
            type="primary"
            link
            @click="edit(scope.row)"
            >编辑</el-button
          >
          <el-button
            v-if="!isEventRow(scope.row) && !isChallengeRow(scope.row)"
            size="small"
            type="danger"
            link
            @click="del(scope.row.task_id)"
            >删除</el-button
          >
          <el-button
            v-if="isChallengeRow(scope.row)"
            size="small"
            type="warning"
            link
            @click="reportChallenge(scope.row)"
            >举报挑战</el-button
          >
        </template>
      </el-table-column>
    </el-table>

    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="600px"
      :close-on-click-modal="false"
      :append-to-body="true"
      top="5vh"
      class="task-dialog"
    >
      <el-form :model="form" label-width="80px">
        <el-form-item label="任务标题"
          ><el-input v-model="form.title"
        /></el-form-item>
        <el-form-item label="标签">
          <el-select
            v-model="form.tag"
            filterable
            allow-create
            default-first-option
          >
            <el-option
              v-for="opt in tagOptions"
              :key="opt"
              :label="opt"
              :value="opt"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="优先级">
          <el-select v-model="form.priority" style="width: 100%">
            <el-option :value="3" label="紧急" />
            <el-option :value="2" label="重要" />
            <el-option :value="1" label="一般" />
          </el-select>
        </el-form-item>
        <el-form-item label="重复">
          <el-select v-model="form.repeat_rule" style="width: 100%">
            <el-option value="once" label="一次" />
            <el-option value="daily" label="每日" />
            <el-option value="weekday" label="工作日" />
            <el-option value="weekend" label="周末" />
            <el-option
              v-for="d in 7"
              :key="d"
              :value="`weekly-${d}`"
              :label="`每周${d}`"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="开始日期">
          <el-date-picker
            v-model="form.start_time"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="选择开始日期"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="结束日期">
          <el-date-picker
            v-model="form.end_time"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="选择结束日期"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSave">确认</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from "vue";
import request from "../utils/request";
import { ElMessage, ElMessageBox } from "element-plus";
import dayjs from "dayjs";

const taskList = ref([]);
const loading = ref(false);
const filterTag = ref("");
const dialogVisible = ref(false);
const dialogTitle = ref("新增事务");
const user = JSON.parse(localStorage.getItem("user") || "{}");
const editingId = ref(null);
const tagOptions = ref(["学习", "工作", "旅游", "团队活动"]);

const getLocalDateString = () => {
  const now = new Date();
  const year = now.getFullYear();
  const month = String(now.getMonth() + 1).padStart(2, "0");
  const day = String(now.getDate()).padStart(2, "0");
  return `${year}-${month}-${day}`;
};

const mapEventTasks = (items) => {
  return (items || []).map((item) => ({
    item_type: "event",
    event_id: item.eventId,
    title: item.title,
    description: item.description,
    start_time: item.startTime,
    end_time: item.endTime,
    event_status: item.eventStatus,
    points: item.points || 0,
    today_checkin_status: item.todayCheckinStatus || 0,
    today_checkin_time: item.todayCheckinTime || "",
    tag: "团队活动",
    priority: 1,
  }));
};

// 初始值：一般优先级(1)
const form = ref({
  title: "",
  tag: "学习",
  priority: 1,
  status: 0,
  user_id: user.user_id,
  repeat_rule: "once",
});

const loadTasks = async () => {
  if (!user.user_id) return;
  loading.value = true;
  try {
    // 增加标签筛选参数（如果后端支持）
    const url = filterTag.value
      ? `/tasks/user/${user.user_id}?tag=${filterTag.value}`
      : `/tasks/user/${user.user_id}`;
    const res = await request.get(url);

    // 对重复任务进行去重，只保留最新的实例
    const taskMap = new Map();
    res.data.forEach((task) => {
      // 对于重复任务，只保留最新的实例
      if (task.repeat_rule && task.repeat_rule !== "once") {
        const key = `${task.title}_${task.user_id}_${task.repeat_rule}`;
        const existingTask = taskMap.get(key);
        if (
          !existingTask ||
          new Date(task.end_time) > new Date(existingTask.end_time)
        ) {
          taskMap.set(key, task);
        }
      } else {
        // 对于非重复任务，直接添加
        taskMap.set(task.task_id, task);
      }
    });

    let eventTasks = [];
    if (!filterTag.value || filterTag.value === "团队活动") {
      const eventRes = await request.get(`/events/user/${user.user_id}/approved`);
      eventTasks = mapEventTasks(eventRes.data).filter((e) => e.event_status === 1 && e.today_checkin_status !== 1);
    }

    const mergedRows = [...Array.from(taskMap.values()), ...eventTasks].filter((row) => {
      if (isEventRow(row)) {
        return row.event_status === 1 && row.today_checkin_status !== 1;
      }

      if (isChallengeRow(row)) {
        if (row.status === 2) return false;
        if (isOverdue(row)) return false;
      }
      return true;
    });

    // 转换为数组并排序：未完成在前，距离截止越近越前，其次优先级
    taskList.value = mergedRows.sort((a, b) => {
      const statusWeight = (t) => (isDoneRow(t) ? 1 : 0);
      const timeWeight = (t) => {
        if (!t.end_time) return Number.MAX_SAFE_INTEGER;
        return new Date(t.end_time) - new Date();
      };
      const challengeWeight = (t) => (isChallengeRow(t) ? 1 : 0);
      return (
        statusWeight(a) - statusWeight(b) ||
        timeWeight(a) - timeWeight(b) ||
        challengeWeight(a) - challengeWeight(b) ||
        (b.priority || 0) - (a.priority || 0)
      );
    });

    // 收集标签选项
    const dynamicTags = Array.from(
      new Set(res.data.map((t) => t.tag).filter(Boolean)),
    );
    tagOptions.value = Array.from(
      new Set([...tagOptions.value, ...dynamicTags]),
    );
  } catch (error) {
    console.error("加载列表失败：", error);
  } finally {
    loading.value = false;
  }
};

const openAdd = () => {
  const todayStr = getLocalDateString();
  form.value = {
    title: "",
    tag: "学习",
    priority: 1,
    status: 0,
    user_id: user.user_id,
    repeat_rule: "once",
    start_time: todayStr,
    end_time: "",
  };
  editingId.value = null;
  dialogTitle.value = "新增事务";
  dialogVisible.value = true;
};

const edit = (row) => {
  editingId.value = row.task_id;
  const newForm = { ...row };
  // 只保留日期部分（YYYY-MM-DD），去掉时间
  if (newForm.start_time && typeof newForm.start_time === "string") {
    newForm.start_time = newForm.start_time.split(" ")[0];
  }
  if (newForm.end_time && typeof newForm.end_time === "string") {
    newForm.end_time = newForm.end_time.split(" ")[0];
  }
  form.value = newForm;
  dialogTitle.value = "编辑事务";
  dialogVisible.value = true;
};

const handleSave = async () => {
  const formatDateTime = (dateStr) => {
    if (!dateStr) return null;
    // 如果只有日期（YYYY-MM-DD），添加时间部分
    if (dateStr.length === 10) {
      return dateStr + " 00:00:00";
    }
    return dateStr;
  };

  const postData = {
    ...form.value,
    user_id: user.user_id,
    repeat_type: form.value.repeat_rule,
    start_time: formatDateTime(form.value.start_time),
    end_time: formatDateTime(form.value.end_time),
  };

  if (postData.tag && !tagOptions.value.includes(postData.tag)) {
    tagOptions.value.push(postData.tag);
  }

  try {
    if (editingId.value) {
      await request.put(`/tasks/${editingId.value}`, postData);
      ElMessage.success("更新成功");
    } else {
      await request.post("/tasks/add", postData);
      ElMessage.success("保存成功");
    }
    dialogVisible.value = false;
    loadTasks();
  } catch (e) {
    ElMessage.error("保存/更新失败");
  }
};

const moveNext = async (row) => {
  try {
    if (row.item_type === "event") {
      await request.post(`/events/${row.event_id}/checkin`, null, {
        params: { userId: user.user_id },
      });
      ElMessage.success(`打卡成功！获得 ${row.points || 0} 积分`);
    } else {
      // 调用处理重复任务的完成接口
      const res = await request.put(`/tasks/${row.task_id}/complete`, null, {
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
        ElMessage.success("任务已完成");
      }
    }
    loadTasks();
  } catch (error) {
    console.error("完成任务失败:", error);
    ElMessage.error("完成任务失败，请稍后重试");
  }
};

const del = async (id) => {
  await request.delete(`/tasks/${id}`);
  ElMessage.success("删除成功");
  loadTasks();
};

// 优先级文字映射：3-紧急, 2-重要, 1-一般
const getPriorityLabel = (priority) => {
  const labels = { 3: "紧急", 2: "重要", 1: "一般" };
  return labels[priority] || "一般";
};

// 优先级颜色映射：红色、橙色、蓝色
const getPriorityColor = (priority) => {
  const colors = {
    3: "#F56C6C", // 红色
    2: "#E6A23C", // 橙色
    1: "#409EFF", // 蓝色
  };
  return colors[priority] || "#409EFF";
};

const isOverdue = (row) => {
  if (!row.end_time) return false;
  const today = new Date();
  today.setHours(0, 0, 0, 0);
  let endDate;
  if (typeof row.end_time === "string") {
    endDate = new Date(row.end_time.split(" ")[0]);
  } else {
    endDate = new Date(row.end_time);
  }
  endDate.setHours(0, 0, 0, 0);
  return endDate < today && row.status !== 2;
};

const statusText = (row) => {
  if (isEventRow(row)) {
    return getEventStatusText(row);
  }
  if (isRepeatCompletedToday(row)) return "已完成";
  if (isOverdue(row)) return "逾期";
  return "未完成";
};

const statusTag = (row) => {
  if (isEventRow(row)) {
    return getEventStatusTag(row);
  }
  if (isRepeatCompletedToday(row)) return "success";
  if (isOverdue(row)) return "danger";
  return "info";
};

const getRepeatType = (row) => {
  return row.repeat_type || row.repeat_rule || "once";
};

const isRepeatCompletedToday = (row) => {
  if (isEventRow(row)) {
    return row.today_checkin_status === 1;
  }
  const repeatType = getRepeatType(row);
  if (repeatType === "once") return row.status === 2;
  const today = getLocalDateString();
  return row.last_completed_date === today;
};

const isDueToday = (row) => {
  const repeatType = getRepeatType(row);
  if (repeatType === "once") return true;
  const day = new Date().getDay(); // 0=周日, 1=周一...6=周六
  if (repeatType === "daily") return true;
  if (repeatType === "weekday") return day >= 1 && day <= 5;
  if (repeatType === "weekend") return day === 0 || day === 6;
  if (repeatType.startsWith("weekly-")) {
    const target = parseInt(repeatType.split("-")[1], 10);
    if (Number.isNaN(target)) return false;
    const mapped = day === 0 ? 7 : day;
    return mapped === target;
  }
  return true;
};

const canComplete = (row) => {
  if (isEventRow(row)) {
    return canCompleteEvent(row);
  }
  const repeatType = getRepeatType(row);
  if (repeatType === "once") return row.status < 2;
  if (!isDueToday(row)) return false;
  return !isRepeatCompletedToday(row);
};

const completionTimeText = (row) => {
  if (!isRepeatCompletedToday(row)) return "--";
  const formatDisplayDateTime = (value) => {
    if (!value) return "--";
    const raw = String(value).trim();
    const normalized = raw
      .replace("T", " ")
      .replace(/\.\d+$/, "");
    const parsed = dayjs(normalized);
    return parsed.isValid() ? parsed.format("YYYY-MM-DD HH:mm:ss") : normalized;
  };

  if (isEventRow(row)) {
    return formatDisplayDateTime(row.today_checkin_time);
  }
  return formatDisplayDateTime(row.last_completed_time);
};

const actionLabel = (row) => {
  return isRepeatCompletedToday(row) ? "已完成" : "完成";
};

const isDoneRow = (row) => {
  if (isEventRow(row)) {
    return isRepeatCompletedToday(row) || getEventStatusText(row) === "已结束";
  }
  return isRepeatCompletedToday(row) || row.status === 2;
};

const isEventRow = (row) => {
  return row.item_type === "event";
};

const isChallengeRow = (row) => {
  return (
    !isEventRow(row) &&
    (row.tag === "团队挑战" || Number(row.challenge_points || 0) > 0)
  );
};

const reportChallenge = async (row) => {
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

    await request.post(`/tasks/${row.task_id}/report`, {
      reporterId: user.user_id,
      reason: String(value).trim(),
    });
    ElMessage.success("举报已提交，等待管理员处理");
  } catch (_) {
    // 用户取消
  }
};

const getEventStatusText = (row) => {
  if (row.event_status === 3) return "已取消";
  if (row.end_time && new Date(row.end_time) < new Date()) return "已结束";
  if (row.today_checkin_status === 1) return "已完成";
  return "未完成";
};

const getEventStatusTag = (row) => {
  const text = getEventStatusText(row);
  if (text === "已完成") return "success";
  if (text === "已结束" || text === "已取消") return "info";
  return "warning";
};

const canCompleteEvent = (row) => {
  if (row.event_status !== 1) return false;
  if (row.end_time && new Date(row.end_time) < new Date()) return false;
  if (row.start_time && new Date(row.start_time) > new Date()) return false;
  return row.today_checkin_status !== 1;
};

onMounted(loadTasks);
</script>

<style>
.task-dialog .el-dialog__body {
  max-height: 70vh;
  overflow-y: auto;
}

.filter-section {
  display: flex;
  align-items: center;
  padding: 10px 0;
  border-bottom: 1px solid #f0f0f0;
}

.action-section {
  display: flex;
  align-items: center;
  padding: 10px 0;
}
</style>
