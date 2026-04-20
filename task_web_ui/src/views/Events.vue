<template>
  <div class="events-page">
    <div class="page-header">
      <div>
        <div class="header-title">
          <h2>团队活动</h2>
          <el-tag type="warning" effect="dark" class="points-tag">
            总积分：{{ totalPoints }}
          </el-tag>
        </div>
        <p class="muted">查看你所在团队的活动，直接报名参与。</p>
      </div>
      <el-button type="primary" :loading="loading" @click="loadData"
        >刷新</el-button
      >
    </div>

    <el-card shadow="never">
      <el-table :data="events" v-loading="loading" stripe>
        <el-table-column prop="title" label="活动标题" min-width="160" />
        <el-table-column prop="team_id" label="团队ID" width="90" />
        <el-table-column
          prop="description"
          label="简介"
          min-width="180"
          show-overflow-tooltip
        />
        <el-table-column label="时间" min-width="200">
          <template #default="scope">
            <div>
              {{ formatTime(scope.row.start_time) }} ~
              {{ formatTime(scope.row.end_time) }}
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="110">
          <template #default="scope">
            <el-tag :type="statusTag(scope.row.status)">{{
              statusText(scope.row.status)
            }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="points" label="积分" width="80" />
        <el-table-column label="操作" width="360" align="center">
          <template #default="scope">
            <el-button
              v-if="!applicantStatusMap[scope.row.event_id]"
              size="small"
              type="primary"
              plain
              @click="apply(scope.row)"
              :loading="applyLoading === scope.row.event_id"
            >
              报名
            </el-button>
            <el-button
              v-if="
                scope.row.status === 1 &&
                isEventStarted(scope.row) &&
                applicantStatusMap[scope.row.event_id]
              "
              size="small"
              :type="
                getCheckinStatus(scope.row.event_id) ? 'success' : 'warning'
              "
              plain
              @click="handleCheckin(scope.row)"
              :loading="checkinLoading === scope.row.event_id"
              :disabled="getCheckinStatus(scope.row.event_id)"
            >
              {{ 
                getCheckinStatus(scope.row.event_id) ? "今日已完成" : "完成打卡"
              }}
            </el-button>
            <el-button
              size="small"
              type="info"
              plain
              @click="openRanking(scope.row)"
            >
              查看排名
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!loading && events.length === 0" description="暂无活动" />
    </el-card>

    <el-dialog
      v-model="rankingVisible"
      width="640px"
      :title="
        selectedEvent?.title ? selectedEvent.title + ' - 打卡排名' : '打卡排名'
      "
    >
      <div class="my-rank">
        <el-tag type="info">我的排名</el-tag>
        <span v-if="myRank"
          >第 {{ myRank.rank }} 名 · {{ myRank.totalPoints }} 分 ·
          {{ myRank.totalDays }} 天</span
        >
        <span v-else>暂未上榜</span>
      </div>
      <el-table :data="ranking" v-loading="rankingLoading" stripe>
        <el-table-column prop="rank" label="排名" width="80" align="center" />
        <el-table-column prop="username" label="用户" min-width="120" />
        <el-table-column
          prop="totalPoints"
          label="总积分"
          width="100"
          align="center"
        />
        <el-table-column
          prop="totalDays"
          label="打卡天数"
          width="100"
          align="center"
        />
      </el-table>
      <template #footer>
        <el-button @click="rankingVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from "vue";
import dayjs from "dayjs";
import request from "../utils/request";
import { ElMessage } from "element-plus";

const user = JSON.parse(localStorage.getItem("user") || "{}");
const teams = ref([]);
const events = ref([]);
const totalPoints = ref(0);
const loading = ref(false);
const applyLoading = ref(null);
const rankingVisible = ref(false);
const rankingLoading = ref(false);
const ranking = ref([]);
const selectedEvent = ref(null);
const myRank = ref(null);
const checkinLoading = ref(null);
const checkinStatusMap = ref({}); // 存储每个活动的今日打卡状态

const statusText = (s) => {
  if (s === 1) return "进行中";
  if (s === 2) return "已结束";
  if (s === 3) return "已取消";
  return "待发布";
};

const statusTag = (s) => {
  if (s === 1) return "success";
  if (s === 2) return "info";
  if (s === 3) return "danger";
  return "warning";
};

const applicantStatusText = (s) => {
  if (s === 1) return "已通过";
  if (s === 2) return "已拒绝";
  if (s === 3) return "已完成";
  return "待审核";
};

const applicantStatusTag = (s) => {
  if (s === 1) return "success";
  if (s === 2) return "danger";
  if (s === 3) return "info";
  return "warning";
};

const formatTime = (t) => (t ? dayjs(t).format("MM-DD HH:mm") : "--");

// 存储用户报名状态
const applicantStatusMap = ref({});

// 加载活动列表
  const loadEvents = async () => {
    loading.value = true;
    const userId = parseInt(user.user_id) || user.user_id;
    try {
      const resTeams = await request.get(`/teams/my/${userId}`);
      teams.value = resTeams.data || [];
      const eventPromises = teams.value.map((t) =>
        request.get(`/events/team/${t.team_id}`),
      );
      const resEvents = await Promise.all(eventPromises);
      let allEvents = resEvents.flatMap((r) => r.data || []);
        events.value = allEvents.filter((event) => event.status === 1);
    } catch (e) {
      console.error("Load events error:", e);
      ElMessage.error("加载活动失败");
    } finally {
      loading.value = false;
    }
  };

// 加载用户报名状态
const loadApplicantStatus = async () => {
  const userId = parseInt(user.user_id) || user.user_id;
  for (const event of events.value) {
    if (event.status === 1 && isEventStarted(event)) {
      try {
        // 确保 event_id 是数字类型
        const eventId = parseInt(event.event_id) || event.event_id;
        const res = await request.get(`/events/${eventId}/applicants`, {
          params: {
            status: 1, // 只获取已通过的报名
          },
        });
        const applicants = res.data || [];
        const isAppliedAndApproved = applicants.some(
          (app) => app.user_id === userId,
        );
        applicantStatusMap.value[eventId] = isAppliedAndApproved;
      } catch (e) {
        console.error(`获取活动 ${event.event_id} 报名状态失败`, e);
        applicantStatusMap.value[event.event_id] = false;
      }
    }
  }
};

// 加载所有活动的打卡状态
const loadCheckinStatus = async () => {
  const userId = parseInt(user.user_id) || user.user_id;
  for (const event of events.value) {
    if (event.status === 1 && isEventStarted(event)) {
      try {
        // 确保 event_id 是数字类型
        const eventId = parseInt(event.event_id) || event.event_id;
        const res = await request.get(`/events/${eventId}/checkin/today`, {
          params: { userId: userId },
        });
        checkinStatusMap.value[eventId] = res.data?.status === 1;
      } catch (e) {
        console.error(`获取活动 ${event.event_id} 打卡状态失败`, e);
      }
    }
  }
};

// 加载数据和打卡状态
const loadData = async () => {
  await loadUserPoints();
  await loadEvents();
  await loadApplicantStatus();
  await loadCheckinStatus();
};

const loadUserPoints = async () => {
  const userId = parseInt(user.user_id) || user.user_id;
  if (!userId) return;
  try {
    const res = await request.get(`/auth/user/${userId}`);
    totalPoints.value = res.data?.points ?? 0;
  } catch (e) {
    totalPoints.value = 0;
  }
};

const apply = async (row) => {
  applyLoading.value = row.event_id;
  const userId = parseInt(user.user_id) || user.user_id;
  try {
    await request.post(`/events/${row.event_id}/apply`, {
      user_id: userId,
    });
    ElMessage.success("报名成功，等待审批");
    await loadData();
  } catch (e) {
    if (e?.response?.status === 409) {
      ElMessage.warning(e.response.data || "已申请或已加入");
    } else {
      ElMessage.error("报名失败");
    }
  } finally {
    applyLoading.value = null;
  }
};

const openRanking = async (row) => {
  selectedEvent.value = row;
  rankingVisible.value = true;
  rankingLoading.value = true;
  myRank.value = null;
  const userId = parseInt(user.user_id) || user.user_id;
  try {
    // 使用新的每日打卡排名接口
    const res = await request.get(`/events/${row.event_id}/checkin/ranking`);
    ranking.value = res.data || [];
    myRank.value = ranking.value.find((r) => r.userId === userId) || null;
  } catch (e) {
    ElMessage.error("获取排名失败");
  } finally {
    rankingLoading.value = false;
  }
};

// 检查活动是否已开始
const isEventStarted = (event) => {
  if (!event.start_time) return false;
  return dayjs().isAfter(dayjs(event.start_time));
};

// 获取活动的今日打卡状态
const getCheckinStatus = (eventId) => {
  return checkinStatusMap.value[eventId] || false;
};

// 处理打卡
const handleCheckin = async (row) => {
  checkinLoading.value = row.event_id;
  const userId = parseInt(user.user_id) || user.user_id;
  try {
    // 确保 event_id 是数字类型
    const eventId = parseInt(row.event_id) || row.event_id;
    const res = await request.post(`/events/${eventId}/checkin`, null, {
      params: { userId: userId },
    });
    checkinStatusMap.value[eventId] = true;
    ElMessage.success(`打卡成功！获得 ${res.data?.pointsAwarded || 0} 积分`);
  } catch (e) {
    console.error("Checkin error:", e);
    if (e?.response?.data) {
      ElMessage.warning(e.response.data);
    } else {
      ElMessage.error("打卡失败");
    }
  } finally {
    checkinLoading.value = null;
  }
};

onMounted(loadData);
</script>

<style scoped>
.events-page {
  padding: 20px;
}
.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}
.header-title {
  display: flex;
  align-items: center;
  gap: 12px;
}
.points-tag {
  font-size: 13px;
}
.page-header h2 {
  margin: 0 0 8px 0;
}
.muted {
  color: #909399;
  margin: 0;
}
.my-rank {
  margin-bottom: 16px;
  display: flex;
  align-items: center;
  gap: 12px;
}
</style>
