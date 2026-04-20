<template>
  <div class="event-board">
    <div class="page-header">
      <div>
        <h2>活动看板</h2>
        <p class="muted">查看各活动参与人数与积分对比，可按时间筛选。</p>
      </div>
      <el-button type="primary" @click="loadMetrics" :loading="loading">刷新</el-button>
    </div>

    <el-card shadow="never" class="query-card">
      <div class="query-row">
        <el-select v-model="query.timeDimension" style="width: 140px">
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
        <el-button type="primary" @click="loadMetrics">查询</el-button>
        <el-button @click="resetQuery">重置</el-button>
      </div>
    </el-card>

    <el-card shadow="never" class="chart-card">
      <div ref="chartRef" class="chart"></div>
    </el-card>

    <el-card shadow="never">
      <el-table :data="metrics" border stripe v-loading="loading">
        <el-table-column prop="title" label="活动标题" min-width="160" />
        <el-table-column label="团队" min-width="120">
          <template #default="scope">
            {{ getTeamName(scope.row.teamId) }}
          </template>
        </el-table-column>
        <el-table-column prop="participantCount" label="参与人数" width="100" />
        <el-table-column prop="totalPoints" label="累计积分" width="100" />
        <el-table-column label="积分对比" min-width="180">
          <template #default="scope">
            <el-progress
              :percentage="getPointsPercent(scope.row.totalPoints)"
              :text-inside="true"
              :stroke-width="16"
            />
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!loading && metrics.length === 0" description="暂无活动数据" />
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, watch, nextTick } from "vue";
import * as echarts from "echarts";
import request from "../../utils/request";
import { ElMessage } from "element-plus";

const user = JSON.parse(localStorage.getItem("user") || "{}");
const metrics = ref([]);
const teams = ref([]);
const loading = ref(false);
const chartRef = ref(null);
let chartInstance = null;

const query = ref({
  timeDimension: "start",
  dateRange: [],
});

const teamNameMap = computed(() => {
  return teams.value.reduce((acc, team) => {
    acc[team.team_id] = team.team_name;
    return acc;
  }, {});
});

const getTeamName = (teamId) => teamNameMap.value[teamId] || `团队${teamId}`;

const loadMetrics = async () => {
  if (!user.user_id) return;
  loading.value = true;
  try {
    const params = { timeDimension: query.value.timeDimension };
    if (query.value.dateRange?.length === 2) {
      params.startDate = query.value.dateRange[0];
      params.endDate = query.value.dateRange[1];
    }

    const [metricsRes, teamsRes] = await Promise.all([
      request.get(`/leader/events/metrics/${user.user_id}`, { params }),
      request.get(`/teams/my/${user.user_id}`),
    ]);

    metrics.value = metricsRes.data || [];
    teams.value = (teamsRes.data || []).filter((t) => t.approval_status === 1);
  } catch (_) {
    ElMessage.error("加载数据失败");
  } finally {
    loading.value = false;
  }
};

const resetQuery = async () => {
  query.value.timeDimension = "start";
  query.value.dateRange = [];
  await loadMetrics();
};

const getPointsPercent = (points) => {
  const max = Math.max(...metrics.value.map((m) => m.totalPoints || 0), 1);
  return Math.round(((points || 0) / max) * 100);
};

const renderChart = () => {
  if (!chartRef.value) return;
  if (!chartInstance) {
    chartInstance = echarts.init(chartRef.value);
  }

  const titles = metrics.value.map((m) => m.title);
  const participantData = metrics.value.map((m) => m.participantCount || 0);
  const pointsData = metrics.value.map((m) => m.totalPoints || 0);

  chartInstance.setOption({
    tooltip: { trigger: "axis" },
    legend: { data: ["参与人数", "累计积分"] },
    grid: { left: "3%", right: "4%", bottom: "3%", containLabel: true },
    xAxis: { type: "category", data: titles, axisLabel: { rotate: 20 } },
    yAxis: { type: "value" },
    series: [
      { name: "参与人数", type: "bar", data: participantData },
      { name: "累计积分", type: "bar", data: pointsData },
    ],
  });
  chartInstance.resize();
};

const handleResize = () => {
  chartInstance?.resize();
};

watch(
  metrics,
  async () => {
    await nextTick();
    renderChart();
  },
  { deep: true },
);

onMounted(() => {
  loadMetrics();
  window.addEventListener("resize", handleResize);
});

onBeforeUnmount(() => {
  window.removeEventListener("resize", handleResize);
  if (chartInstance) {
    chartInstance.dispose();
    chartInstance = null;
  }
});
</script>

<style scoped>
.event-board {
  padding: 20px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.page-header h2 {
  margin: 0 0 8px 0;
}

.muted {
  color: #909399;
  margin: 0;
}

.query-card {
  margin-bottom: 12px;
}

.query-row {
  display: flex;
  align-items: center;
  gap: 10px;
}

.chart-card {
  margin-bottom: 16px;
}

.chart {
  width: 100%;
  height: 320px;
}
</style>
