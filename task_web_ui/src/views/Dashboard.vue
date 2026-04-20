<template>
  <div class="dashboard">
    <div v-if="notices.length > 0" class="notice-section">
      <el-alert
          v-for="item in notices"
          :key="item.id"
          :title="item.title"
          :description="item.content"
          type="warning"
          show-icon
          close-text="知道了"
          class="notice-item"
      />
    </div>

    <el-row :gutter="20">
      <el-col :span="12">
        <el-card>
          <template #header>
            <div class="card-header">
              <span><el-icon><List /></el-icon> 今日待办</span>
            </div>
          </template>
          <div v-for="t in todayTasks" :key="t.task_id" class="item">
            <el-checkbox :model-value="t.status === 2">{{ t.title }}</el-checkbox>
            <el-tag size="small" :type="t.priority === 2 ? 'danger' : 'info'" style="float: right">
              {{ t.tag }}
            </el-tag>
          </div>
          <el-empty v-if="todayTasks.length === 0" description="暂无待办事项" :image-size="60" />
        </el-card>
      </el-col>

      <el-col :span="12">
        <el-card>
          <template #header>
            <div class="card-header">
              <span><el-icon><Document /></el-icon> 最近笔记</span>
            </div>
          </template>
          <div v-for="n in recentNotes" :key="n.note_id" class="item">
            <el-link type="primary" @click="$router.push('/dashboard/notes')">{{ n.title }}</el-link>
            <span class="time">{{ n.create_time ? n.create_time.split(' ')[0] : '未知时间' }}</span>
          </div>
          <el-empty v-if="recentNotes.length === 0" description="暂无笔记记录" :image-size="60" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue';
import { List, Document } from '@element-plus/icons-vue';
import request from '../utils/request';

const todayTasks = ref([]);
const recentNotes = ref([]);
const notices = ref([]); // 公告列表
const user = JSON.parse(localStorage.getItem('user') || '{}');

const loadDashboardData = async () => {
  if (!user.user_id) return;

  try {
    // 同时发起三个请求：任务、笔记、公告
    const [tRes, nRes, noticeRes] = await Promise.all([
      request.get(`/tasks/user/${user.user_id}`),
      request.get(`/notes/user/${user.user_id}`),
      request.get('/admin/notices/latest') // 获取最新公告接口
    ]);

    // 逻辑处理
    todayTasks.value = tRes.data.filter(t => t.status < 2).slice(0, 5);
    recentNotes.value = nRes.data.slice(0, 5);
    notices.value = noticeRes.data || []; // 公告数据
  } catch (error) {
    console.error("加载首页数据失败", error);
  }
};

onMounted(() => {
  loadDashboardData();
});
</script>

<style scoped>
.dashboard {
  padding: 10px;
}

.notice-section {
  margin-bottom: 20px;
}

.notice-item {
  margin-bottom: 10px;
  border: 1px solid #faecd8;
}

.card-header {
  display: flex;
  align-items: center;
  font-weight: bold;
}

.item {
  margin-bottom: 15px;
  border-bottom: 1px solid #f2f6fc;
  padding-bottom: 8px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.time {
  color: #999;
  font-size: 12px;
}

/* 链接点击样式 */
.el-link {
  font-size: 14px;
}
</style>