<template>
  <div class="admin-dashboard">
    <el-row :gutter="20" class="m-b-20">
      <el-col :span="24">
        <el-card shadow="hover" class="date-picker-card">
          <div class="date-picker-container">
            <span class="date-label">选择时间段：</span>
            <el-date-picker
              v-model="dateRange"
              type="daterange"
              range-separator="至"
              start-placeholder="开始日期"
              end-placeholder="结束日期"
              value-format="YYYY-MM-DD"
            />
            <el-button type="primary" @click="handleQuery">查询</el-button>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" class="m-b-20">
      <el-col :span="8" v-for="card in statsCards" :key="card.title">
        <el-card shadow="hover" class="data-card">
          <div class="card-title">{{ card.title }}</div>
          <div class="card-value">{{ card.value }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20">
      <el-col :span="12">
        <el-card header="团队活跃度排行">
          <div class="logic-line">计算依据：正式成员、挑战完成/进行中、活动打卡次数、进行中活动</div>
          <div ref="barChartRef" style="height: 320px"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card header="任务完成分布">
          <div ref="pieChartRef" style="height: 350px"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-card class="m-t-20">
      <template #header>
        <div class="card-header">
          <span>系统访问趋势</span>
          <div class="trend-controls">
            <el-button type="primary" size="small" @click="toggleView">
              {{ isMonthView ? "切换到周访问趋势" : "切换到月访问趋势" }}
            </el-button>

            <template v-if="isMonthView">
              <el-select v-model="selectedMonthYear" size="small" style="width: 120px" @change="loadTrendData">
                <el-option v-for="y in yearOptions" :key="y" :label="`${y}年`" :value="y" />
              </el-select>
            </template>

            <template v-else>
              <el-select v-model="selectedWeekYear" size="small" style="width: 120px" @change="loadTrendData">
                <el-option v-for="y in yearOptions" :key="y" :label="`${y}年`" :value="y" />
              </el-select>
              <el-select v-model="selectedWeek" size="small" style="width: 120px" @change="loadTrendData">
                <el-option v-for="w in weekOptions" :key="w" :label="`第${w}周`" :value="w" />
              </el-select>
            </template>
          </div>
        </div>
      </template>
      <div ref="lineChartRef" style="height: 300px"></div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, nextTick } from "vue";
import * as echarts from "echarts";
import request from "../../utils/request";

const barChartRef = ref(null);
const pieChartRef = ref(null);
const lineChartRef = ref(null);

let barChart = null;
let pieChart = null;
let lineChart = null;

const statsCards = ref([
  { title: "总用户数", value: 0 },
  { title: "总团队数", value: 0 },
  { title: "笔记总数", value: 0 },
]);

const dateRange = ref([]);
const isMonthView = ref(false);

const currentYear = new Date().getFullYear();
const yearOptions = [currentYear - 2, currentYear - 1, currentYear, currentYear + 1];
const weekOptions = Array.from({ length: 53 }, (_, i) => i + 1);

const selectedMonthYear = ref(currentYear);
const selectedWeekYear = ref(currentYear);
const selectedWeek = ref(getISOWeek(new Date()));

const initBaseCharts = () => {
  if (barChartRef.value && !barChart) barChart = echarts.init(barChartRef.value);
  if (pieChartRef.value && !pieChart) pieChart = echarts.init(pieChartRef.value);
  if (lineChartRef.value && !lineChart) lineChart = echarts.init(lineChartRef.value);
};

const renderRankAndPie = (data) => {
  initBaseCharts();
  if (!barChart || !pieChart) return;

  barChart.setOption({
    tooltip: {},
    xAxis: {
      data: data.teamRankNames || [],
      axisLabel: {
        interval: 0,
        rotate: 45,
        fontSize: 12,
      },
    },
    yAxis: {},
    series: [
      {
        type: "bar",
        data: data.teamRankValues || [],
        itemStyle: { color: "#67C23A" },
      },
    ],
    grid: {
      left: "3%",
      right: "4%",
      bottom: "15%",
      containLabel: true,
    },
  });

  pieChart.setOption({
    tooltip: { trigger: "item" },
    legend: { bottom: "0" },
    series: [
      {
        type: "pie",
        radius: "60%",
        data: data.taskStatusData || [],
        emphasis: {
          itemStyle: {
            shadowBlur: 10,
            shadowOffsetX: 0,
            shadowColor: "rgba(0, 0, 0, 0.5)",
          },
        },
      },
    ],
  });
};

const renderTrend = (trendData) => {
  initBaseCharts();
  if (!lineChart) return;

  lineChart.setOption({
    xAxis: { type: "category", data: trendData.labels || [] },
    yAxis: { type: "value" },
    series: [
      {
        data: trendData.data || [],
        type: "line",
        smooth: true,
        areaStyle: {},
      },
    ],
  });
};

const loadDashboardData = async () => {
  let url = "/admin/dashboard/stats";
  if (dateRange.value && dateRange.value.length === 2) {
    url += `?startDate=${dateRange.value[0]}&endDate=${dateRange.value[1]}`;
  }
  const res = await request.get(url);

  statsCards.value[0].value = res.data.userCount;
  statsCards.value[1].value = res.data.teamCount;
  statsCards.value[2].value = res.data.noteCount;

  renderRankAndPie(res.data);
};

const loadTrendData = async () => {
  let res;
  if (isMonthView.value) {
    res = await request.get("/admin/dashboard/trend/month", {
      params: { year: selectedMonthYear.value },
    });
  } else {
    res = await request.get("/admin/dashboard/trend/week", {
      params: {
        year: selectedWeekYear.value,
        week: selectedWeek.value,
      },
    });
  }
  renderTrend(res.data || {});
};

const handleQuery = async () => {
  await loadDashboardData();
};

const toggleView = async () => {
  isMonthView.value = !isMonthView.value;
  // 切换趋势仅刷新折线图，不触发团队排行重算，避免联动 bug
  await loadTrendData();
};

function getISOWeek(date) {
  const d = new Date(Date.UTC(date.getFullYear(), date.getMonth(), date.getDate()));
  const dayNum = d.getUTCDay() || 7;
  d.setUTCDate(d.getUTCDate() + 4 - dayNum);
  const yearStart = new Date(Date.UTC(d.getUTCFullYear(), 0, 1));
  return Math.ceil(((d - yearStart) / 86400000 + 1) / 7);
}

onMounted(async () => {
  await nextTick();
  await loadDashboardData();
  await loadTrendData();

  window.addEventListener("resize", () => {
    barChart?.resize();
    pieChart?.resize();
    lineChart?.resize();
  });
});
</script>

<style scoped>
.admin-dashboard {
  padding: 20px;
}

.m-b-20 {
  margin-bottom: 20px;
}

.m-t-20 {
  margin-top: 20px;
}

.data-card {
  text-align: center;
  border-left: 5px solid #409eff;
}

.card-title {
  color: #909399;
  font-size: 14px;
}

.card-value {
  font-size: 24px;
  font-weight: bold;
  margin-top: 10px;
  color: #303133;
}

.date-picker-card {
  border-left: 5px solid #67c23a;
}

.date-picker-container {
  display: flex;
  align-items: center;
  gap: 15px;
}

.date-label {
  font-size: 14px;
  color: #606266;
  font-weight: 500;
}

.el-date-picker {
  width: 300px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
}

.trend-controls {
  display: flex;
  align-items: center;
  gap: 10px;
}

.logic-line {
  margin-bottom: 8px;
  font-size: 12px;
  color: #909399;
}
</style>
