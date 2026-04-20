<template>
  <div class="event-manage">
    <div class="page-header">
      <div>
        <h2>团队活动管理</h2>
        <p class="muted">创建活动并查看自动审批结果，可按开始/结束时间查询。</p>
      </div>
      <el-button type="primary" @click="loadEvents" :loading="loadingEvents">刷新</el-button>
    </div>

    <el-row :gutter="16">
      <el-col :span="10">
        <el-card shadow="never" class="card-block">
          <template #header>创建活动</template>
          <el-form :model="form" label-width="110px" :rules="rules" ref="formRef">
            <el-form-item label="所属团队" prop="team_id">
              <el-select v-model="form.team_id" placeholder="选择团队" filterable>
                <el-option
                  v-for="t in teams"
                  :key="t.team_id"
                  :label="t.team_name"
                  :value="t.team_id"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="标题" prop="title">
              <el-input v-model="form.title" maxlength="80" show-word-limit />
            </el-form-item>
            <el-form-item label="简介">
              <el-input v-model="form.description" type="textarea" :rows="3" />
            </el-form-item>
            <el-form-item label="开始日期" prop="start_time">
              <el-date-picker
                v-model="form.start_time"
                type="date"
                value-format="YYYY-MM-DD"
              />
            </el-form-item>
            <el-form-item label="结束日期" prop="end_time">
              <el-date-picker
                v-model="form.end_time"
                type="date"
                value-format="YYYY-MM-DD"
              />
            </el-form-item>
            <el-form-item label="奖励积分">
              <el-input-number v-model="form.points" :min="0" />
            </el-form-item>
            <el-form-item label="报名门槛积分">
              <el-input-number v-model="form.min_points_required" :min="0" />
            </el-form-item>
            <el-form-item label="人数限制模式">
              <el-radio-group v-model="limitMode">
                <el-radio value="unlimited">不限人数</el-radio>
                <el-radio value="limited">限制人数</el-radio>
              </el-radio-group>
            </el-form-item>
            <el-form-item label="限制人数" v-if="limitMode === 'limited'">
              <el-input-number v-model="form.max_participants" :min="1" />
            </el-form-item>
            <el-form-item label="入场扣分" v-if="limitMode === 'limited'">
              <el-input-number v-model="form.entry_fee_points" :min="0" />
            </el-form-item>

            <el-alert
              title="自动审批规则：不限人数活动报名即通过；限人数活动按用户总积分自动排序录取。"
              type="info"
              :closable="false"
              class="m-b-10"
            />

            <el-form-item>
              <el-button type="primary" @click="submit" :loading="creating">发布活动</el-button>
              <el-button @click="resetForm">重置</el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>

      <el-col :span="14">
        <el-card shadow="never" class="card-block" v-loading="loadingEvents">
          <template #header>
            <div class="table-header">
              <span>我创建的活动</span>
              <div class="filters">
                <el-select v-model="query.timeDimension" style="width: 120px">
                  <el-option label="按开始时间" value="start" />
                  <el-option label="按结束时间" value="end" />
                </el-select>
                <el-date-picker
                  v-model="query.dateRange"
                  type="daterange"
                  value-format="YYYY-MM-DD"
                  range-separator="至"
                  start-placeholder="开始日期"
                  end-placeholder="结束日期"
                />
                <el-button type="primary" @click="loadEvents">查询</el-button>
                <el-button @click="resetQuery">重置</el-button>
              </div>
            </div>
          </template>

          <el-table :data="events" @row-click="selectEvent" highlight-current-row height="420">
            <el-table-column prop="title" label="标题" min-width="160" />
            <el-table-column label="团队" min-width="120">
              <template #default="scope">
                {{ getTeamName(scope.row.team_id) }}
              </template>
            </el-table-column>
            <el-table-column label="人数限制" width="110">
              <template #default="scope">
                {{ scope.row.max_participants && scope.row.max_participants > 0 ? scope.row.max_participants : "不限" }}
              </template>
            </el-table-column>
            <el-table-column label="门槛" width="90">
              <template #default="scope">
                {{ scope.row.min_points_required || 0 }}
              </template>
            </el-table-column>
            <el-table-column label="入场扣分" width="100">
              <template #default="scope">
                {{ scope.row.entry_fee_points || 0 }}
              </template>
            </el-table-column>
            <el-table-column prop="status" label="状态" width="100">
              <template #default="scope">
                <el-tag :type="displayStatusTag(scope.row)">
                  {{ displayStatusText(scope.row) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="points" label="奖励积分" width="90" />
            <el-table-column label="时间" min-width="180">
              <template #default="scope">
                <div>{{ formatTime(scope.row.start_time) }}</div>
                <div class="muted">{{ formatTime(scope.row.end_time) }}</div>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="180" align="center">
              <template #default="scope">
                <el-button
                  v-if="!isEventEnded(scope.row) && scope.row.status === 0"
                  size="small"
                  type="success"
                  @click.stop="publishEvent(scope.row)"
                  :loading="actionLoading === scope.row.event_id"
                >
                  发布
                </el-button>
                <el-button
                  v-if="!isEventEnded(scope.row) && scope.row.status === 1"
                  size="small"
                  type="warning"
                  @click.stop="remindEvent(scope.row)"
                  :loading="actionLoading === scope.row.event_id"
                >
                  提醒
                </el-button>
                <el-button size="small" type="info" plain @click.stop="openRanking(scope.row)">
                  查看排名
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="card-block" v-if="selectedEvent">
      <template #header>
        <div class="header-actions">
          <span>报名列表 - {{ selectedEvent.title }}</span>
          <div class="actions">
            <el-button
              size="small"
              type="warning"
              plain
              @click="cancelEvent"
              :loading="actionLoading"
              :disabled="isSelectedEventEnded"
              >取消活动</el-button
            >
            <el-button
              size="small"
              type="danger"
              plain
              @click="deleteEvent"
              :loading="actionLoading"
              :disabled="isSelectedEventEnded"
              >删除活动</el-button
            >
          </div>
        </div>
      </template>

      <el-alert
        v-if="selectedEvent.max_participants && selectedEvent.max_participants > 0"
        type="info"
        :closable="false"
        title="限人数活动自动录取：开始前按总积分排序录取；开始后默认不再录入新报名，仅踢人后补录。"
        class="m-b-10"
      />

      <el-table :data="applicants" v-loading="loadingApplicants" stripe>
        <el-table-column prop="user_id" label="用户ID" width="100" />
        <el-table-column prop="status" label="状态" width="120">
          <template #default="scope">
            <el-tag :type="statusTag(scope.row.status)">{{ applicantStatus(scope.row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="用户总积分" width="110">
          <template #default="scope">
            {{ scope.row.userTotalPoints || 0 }}
          </template>
        </el-table-column>
        <el-table-column prop="points" label="活动奖励积分" width="110" />
        <el-table-column label="已扣入场分" width="100">
          <template #default="scope">
            {{ scope.row.deducted_points || 0 }}
          </template>
        </el-table-column>
        <el-table-column prop="apply_time" label="申请时间" min-width="160" />
        <el-table-column prop="finish_time" label="完成时间" min-width="160" />
        <el-table-column label="操作" width="160" align="center">
          <template #default="scope">
            <template v-if="isSelectedEventEnded">
              <span class="muted">已结束</span>
            </template>
            <template v-else-if="scope.row.status === 1 || scope.row.status === 3">
              <el-button size="small" type="danger" plain @click="kick(scope.row)">
                踢出活动
              </el-button>
            </template>
            <template v-else>
              <span class="muted">自动审批中</span>
            </template>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!loadingApplicants && applicants.length === 0" description="暂无报名" />
    </el-card>

    <el-dialog
      v-model="rankingVisible"
      width="640px"
      :title="rankingEvent?.title ? rankingEvent.title + ' - 打卡排名' : '打卡排名'"
    >
      <el-table :data="ranking" v-loading="rankingLoading" stripe>
        <el-table-column prop="rank" label="排名" width="80" align="center" />
        <el-table-column prop="username" label="用户" min-width="120" />
        <el-table-column prop="totalPoints" label="总积分" width="100" align="center" />
        <el-table-column prop="totalDays" label="打卡天数" width="100" align="center" />
      </el-table>
      <template #footer>
        <el-button @click="rankingVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from "vue";
import dayjs from "dayjs";
import request from "../../utils/request";
import { ElMessage, ElMessageBox } from "element-plus";

const user = JSON.parse(localStorage.getItem("user") || "{}");
const teams = ref([]);
const events = ref([]);
const applicants = ref([]);
const selectedEvent = ref(null);
const loadingEvents = ref(false);
const loadingApplicants = ref(false);
const creating = ref(false);
const actionLoading = ref(false);
const rankingVisible = ref(false);
const rankingLoading = ref(false);
const ranking = ref([]);
const rankingEvent = ref(null);

const formRef = ref();
const limitMode = ref("unlimited");
const form = ref({
  team_id: null,
  title: "",
  description: "",
  start_time: "",
  end_time: "",
  points: 0,
  max_participants: null,
  min_points_required: 0,
  entry_fee_points: 0,
});

const query = ref({
  timeDimension: "start",
  dateRange: [],
});

const rules = {
  team_id: [{ required: true, message: "请选择团队", trigger: "change" }],
  title: [{ required: true, message: "请输入标题", trigger: "blur" }],
  start_time: [{ required: true, message: "请选择开始日期", trigger: "change" }],
  end_time: [{ required: true, message: "请选择结束日期", trigger: "change" }],
};

const teamNameMap = computed(() => {
  return teams.value.reduce((acc, team) => {
    acc[team.team_id] = team.team_name;
    return acc;
  }, {});
});

const getTeamName = (teamId) => teamNameMap.value[teamId] || `团队${teamId}`;

const statusText = (s) => {
  if (s === 1) return "进行中";
  if (s === 2) return "已结束";
  if (s === 3) return "已取消";
  return "待发布";
};

const statusTag = (s) => {
  if (s === 0) return "warning";
  if (s === 1) return "success";
  if (s === 2) return "info";
  if (s === 3) return "danger";
  return "warning";
};

const isEventEnded = (event) => {
  if (!event?.end_time) return false;
  return dayjs().isAfter(dayjs(event.end_time));
};

const displayStatusText = (event) => (isEventEnded(event) ? "已结束" : statusText(event.status));
const displayStatusTag = (event) => (isEventEnded(event) ? "info" : statusTag(event.status));
const isSelectedEventEnded = computed(() => isEventEnded(selectedEvent.value));

const applicantStatus = (s) => {
  if (s === 1) return "已录取";
  if (s === 2) return "已拒绝/移出";
  if (s === 3) return "已完成";
  return "待自动筛选";
};

const formatTime = (t) => (t ? dayjs(t).format("MM-DD HH:mm") : "--");

const loadTeams = async () => {
  const res = await request.get(`/teams/my/${user.user_id}`);
  teams.value = (res.data || []).filter((t) => t.approval_status === 1);
  if (!form.value.team_id && teams.value.length > 0) {
    form.value.team_id = teams.value[0].team_id;
  }
  if (!teams.value.some((t) => t.team_id === form.value.team_id)) {
    form.value.team_id = teams.value[0]?.team_id || null;
  }
};

const loadEvents = async () => {
  loadingEvents.value = true;
  try {
    await loadTeams();

    const params = { timeDimension: query.value.timeDimension };
    if (query.value.dateRange?.length === 2) {
      params.startDate = query.value.dateRange[0];
      params.endDate = query.value.dateRange[1];
    }

    const res = await request.get(`/events/creator/${user.user_id}`, { params });
    events.value = res.data || [];

    if (events.value.length > 0) {
      await selectEvent(events.value[0]);
    } else {
      selectedEvent.value = null;
      applicants.value = [];
    }
  } catch (e) {
    ElMessage.error("加载活动失败");
  } finally {
    loadingEvents.value = false;
  }
};

const resetQuery = async () => {
  query.value.timeDimension = "start";
  query.value.dateRange = [];
  await loadEvents();
};

const selectEvent = async (row) => {
  selectedEvent.value = row;
  await loadApplicants(row.event_id);
};

const loadApplicants = async (eventId) => {
  loadingApplicants.value = true;
  try {
    const res = await request.get(`/events/${eventId}/applicants`);
    const list = res.data || [];

    const userIds = [...new Set(list.map((i) => i.user_id).filter(Boolean))];
    const totalPointMap = {};
    await Promise.all(
      userIds.map(async (uid) => {
        try {
          const userRes = await request.get(`/auth/user/${uid}`);
          totalPointMap[uid] = userRes.data?.points ?? 0;
        } catch (_) {
          totalPointMap[uid] = 0;
        }
      }),
    );

    applicants.value = list.map((a) => ({
      ...a,
      userTotalPoints: totalPointMap[a.user_id] || 0,
    }));
  } catch (e) {
    ElMessage.error("加载报名失败");
  } finally {
    loadingApplicants.value = false;
  }
};

const submit = () => {
  formRef.value.validate(async (valid) => {
    if (!valid) return;
    creating.value = true;
    try {
      const normalizeDateTime = (v, endOfDay = false) => {
        if (!v) return "";
        if (String(v).length === 10) {
          return `${v} ${endOfDay ? "23:59:59" : "00:00:00"}`;
        }
        return v;
      };

      const payload = {
        ...form.value,
        start_time: normalizeDateTime(form.value.start_time, false),
        end_time: normalizeDateTime(form.value.end_time, true),
        creator_id: user.user_id,
        status: 0,
        points: form.value.points || 0,
        min_points_required: form.value.min_points_required || 0,
        max_participants:
          limitMode.value === "limited"
            ? Math.max(1, form.value.max_participants || 1)
            : null,
        entry_fee_points:
          limitMode.value === "limited" ? form.value.entry_fee_points || 0 : 0,
      };
      await request.post("/events", payload);
      ElMessage.success("活动创建成功");
      resetForm();
      await loadEvents();
    } catch (e) {
      ElMessage.error(e?.response?.data || "创建失败");
    } finally {
      creating.value = false;
    }
  });
};

const resetForm = () => {
  limitMode.value = "unlimited";
  form.value = {
    team_id: teams.value[0]?.team_id || null,
    title: "",
    description: "",
    start_time: "",
    end_time: "",
    points: 0,
    max_participants: null,
    min_points_required: 0,
    entry_fee_points: 0,
  };
};

const kick = async (row) => {
  if (!selectedEvent.value) return;
  try {
    await ElMessageBox.confirm("确认将该成员踢出活动吗？", "提示", { type: "warning" });
    await request.delete(
      `/events/${selectedEvent.value.event_id}/applicants/${row.id}/kick`,
      { params: { operatorId: user.user_id } },
    );
    ElMessage.success("成员已移出活动");
    await loadApplicants(selectedEvent.value.event_id);
  } catch (_) {
    // ignore
  }
};

const cancelEvent = async () => {
  if (!selectedEvent.value) return;
  try {
    await ElMessageBox.confirm("确认取消该活动吗？", "提示", { type: "warning" });
    actionLoading.value = true;
    await request.put(`/events/${selectedEvent.value.event_id}/cancel`, null, {
      params: { operatorId: user.user_id },
    });
    ElMessage.success("已取消活动");
    await loadEvents();
  } catch (_) {
    // ignore
  } finally {
    actionLoading.value = false;
  }
};

const publishEvent = async (event) => {
  actionLoading.value = event.event_id;
  try {
    await request.put(
      `/events/${event.event_id}`,
      { status: 1 },
      { params: { operatorId: user.user_id } },
    );
    ElMessage.success("活动已发布");
    await loadEvents();
  } catch (e) {
    ElMessage.error("发布失败");
  } finally {
    actionLoading.value = false;
  }
};

const deleteEvent = async () => {
  if (!selectedEvent.value) return;
  try {
    await ElMessageBox.confirm("确认删除该活动吗？此操作不可恢复", "提示", {
      type: "warning",
    });
    actionLoading.value = true;
    await request.delete(`/events/${selectedEvent.value.event_id}`, {
      params: { operatorId: user.user_id },
    });
    ElMessage.success("已删除活动");
    await loadEvents();
  } catch (_) {
    // ignore
  } finally {
    actionLoading.value = false;
  }
};

const remindEvent = async (event) => {
  actionLoading.value = event.event_id;
  try {
    const remindRes = await request.post(`/leader/tasks/remind`, {
      event_id: event.event_id,
      leaderId: user.user_id,
      message: `请记得完成活动"${event.title}"的打卡任务！`,
    });
    ElMessage.success(remindRes.data || "提醒已发送");
  } catch (e) {
    if (e.response && e.response.data === "暂无已通过审核的报名者") {
      ElMessage.warning("暂无已通过审核的报名者");
    } else {
      ElMessage.error("发送提醒失败");
    }
  } finally {
    actionLoading.value = false;
  }
};

const openRanking = async (event) => {
  rankingEvent.value = event;
  rankingVisible.value = true;
  rankingLoading.value = true;
  try {
    const res = await request.get(`/events/${event.event_id}/checkin/ranking`);
    ranking.value = res.data || [];
  } catch (e) {
    ElMessage.error("获取排名失败");
  } finally {
    rankingLoading.value = false;
  }
};

onMounted(() => {
  loadEvents();
});
</script>

<style scoped>
.event-manage {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.muted {
  color: #909399;
  margin: 0;
}

.card-block {
  height: 100%;
}

.table-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
}

.filters {
  display: flex;
  align-items: center;
  gap: 8px;
}

.header-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.actions {
  display: flex;
  gap: 8px;
}

.m-b-10 {
  margin-bottom: 10px;
}
</style>
