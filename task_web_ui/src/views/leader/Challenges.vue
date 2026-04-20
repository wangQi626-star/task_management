<template>
  <div class="challenges-management">
    <div class="page-header">
      <div>
        <h2>挑战管理</h2>
        <p class="muted">发布和管理团队挑战任务</p>
      </div>
    </div>

    <el-card shadow="never">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="发布挑战" name="publish">
          <el-form :model="form" label-width="100px" style="max-width: 600px">
            <el-form-item label="所属团队">
              <el-select v-model="form.team_id" placeholder="请选择发布团队" style="width: 100%" filterable>
                <el-option
                  v-for="team in teams"
                  :key="team.team_id"
                  :label="team.team_name"
                  :value="team.team_id"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="挑战标题">
              <el-input v-model="form.title" placeholder="如：一个月读完一本书" />
            </el-form-item>
            <el-form-item label="详细目标">
              <el-input type="textarea" v-model="form.description" />
            </el-form-item>
            <el-form-item label="截止日期">
              <el-date-picker v-model="form.end_time" type="date" value-format="YYYY-MM-DD" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="handlePublish" :loading="publishing">立即发布挑战</el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>
        <el-tab-pane label="挑战进度" name="progress">
          <div class="tab-header">
            <el-button type="primary" @click="refreshChallenges" :loading="loading">刷新</el-button>
          </div>
          <el-table :data="challenges" v-loading="loading" stripe>
            <el-table-column prop="title" label="任务名称" min-width="180" />
            <el-table-column prop="tag" label="标签" width="100">
              <template #default="scope">
                <el-tag size="small" :type="scope.row.tag === '团队挑战' ? 'success' : 'info'">
                  {{ scope.row.tag }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="status" label="状态" width="100">
              <template #default="scope">
                <el-tag size="small" :type="getStatusTag(scope.row.status)">
                  {{ getStatusText(scope.row) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="end_time" label="截止日期" min-width="160">
              <template #default="scope">
                {{ formatTime(scope.row.end_time) }}
              </template>
            </el-table-column>
            <el-table-column label="提醒" width="120" align="center">
              <template #default="scope">
                <el-button size="small" type="primary" plain @click="remindComplete(scope.row)">
                  提醒完成
                </el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-empty v-if="!loading && challenges.length === 0" description="暂无挑战任务" />
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue';
import dayjs from 'dayjs';
import request from '../../utils/request';
import { ElMessage } from 'element-plus';

const user = JSON.parse(localStorage.getItem('user') || '{}');
const teams = ref([]);
const form = ref({
  team_id: null,
  title: '',
  description: '',
  end_time: '',
  user_id: user.user_id,
  priority: 2 // 默认重要
});

const activeTab = ref('publish');
const challenges = ref([]);
const loading = ref(false);
const publishing = ref(false);

const getStatusText = (task) => {
  const status = task?.status;
  if (status === 0 || status === 1) return '未完成';
  if (status === 2) return '已完成';
  if (status === 3) return '逾期';
  return '未知';
};

const getStatusTag = (status) => {
  if (status === 0 || status === 1) return 'warning';
  if (status === 2) return 'success';
  if (status === 3) return 'danger';
  return '';
};

const formatTime = (time) => {
  return time ? dayjs(time).format('YYYY-MM-DD HH:mm') : '--';
};

const refreshChallenges = async () => {
  loading.value = true;
  try {
    const res = await request.get(`/leader/tasks/${user.user_id}`);
    challenges.value = (res.data || []).filter((item) => item.tag === '团队挑战' && item.status !== 2 && item.status !== 3);
  } catch (e) {
    ElMessage.error('加载挑战任务失败');
  } finally {
    loading.value = false;
  }
};

const loadTeams = async () => {
  try {
    const res = await request.get(`/teams/my/${user.user_id}`);
    teams.value = (res.data || []).filter((t) => t.approval_status === 1);
    if (!form.value.team_id && teams.value.length > 0) {
      form.value.team_id = teams.value[0].team_id;
    }
  } catch (e) {
    ElMessage.error('加载团队列表失败');
  }
};

const handlePublish = async () => {
  if (!form.value.title) {
    ElMessage.warning('请输入挑战标题');
    return;
  }
  if (!form.value.end_time) {
    ElMessage.warning('请选择截止日期');
    return;
  }
  if (!form.value.team_id) {
    ElMessage.warning('请选择所属团队');
    return;
  }
  
  publishing.value = true;
  try {
    const payload = {
      ...form.value,
      end_time: form.value.end_time ? `${form.value.end_time} 23:59:59` : '',
    };
    await request.post('/leader/challenges/add', payload);
    ElMessage.success('团队挑战发布成功！');
    form.value = {
      team_id: teams.value[0]?.team_id || null,
      title: '',
      description: '',
      end_time: '',
      user_id: user.user_id,
      priority: 2,
    };
    await refreshChallenges();
  } catch (e) {
    ElMessage.error(e?.response?.data || '发布挑战失败');
  } finally {
    publishing.value = false;
  }
};

const remindComplete = async (challenge) => {
  try {
    await request.post(`/leader/tasks/${challenge.task_id}/remind`, null, {
      params: {
        leaderId: user.user_id
      }
    });
    ElMessage.success('提醒已发送');
  } catch (e) {
    ElMessage.error('发送提醒失败');
  }
};

onMounted(() => {
  loadTeams();
  refreshChallenges();
});
</script>

<style scoped>
.challenges-management {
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

.card-block {
  height: 100%;
}

.tab-header {
  display: flex;
  justify-content: flex-end;
  margin-bottom: 16px;
}
</style>