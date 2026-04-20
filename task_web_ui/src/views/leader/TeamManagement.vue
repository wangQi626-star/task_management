<template>
  <div class="team-manage-container">
    <el-tabs v-model="activeTab" type="border-card">
      <el-tab-pane label="成员管理" name="members">
        <div class="tab-header">
          <h3>团队成员申请与列表</h3>
        </div>
        <el-table :data="memberList" border stripe style="width: 100%">
          <el-table-column prop="user_id" label="用户ID" width="100" />
          <el-table-column prop="join_time" label="申请时间" />
          <el-table-column label="状态" width="120">
            <template #default="scope">
              <el-tag :type="scope.row.status === 1 ? 'success' : 'warning'">
                {{ scope.row.status === 1 ? '正式成员' : '待审批' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作">
            <template #default="scope">
              <el-button
                  v-if="scope.row.status === 0"
                  type="primary"
                  size="small"
                  @click="handleApprove(scope.row.id, 1)">通过</el-button>
              <el-button
                  v-if="scope.row.status === 0"
                  type="danger"
                  size="small"
                  @click="handleApprove(scope.row.id, 2)">拒绝</el-button>
              <el-button
                  v-if="scope.row.status === 1"
                  type="info"
                  size="small"
                  @click="handleRemove(scope.row.id)">移除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="团队任务" name="tasks">
        <div class="tab-header">
          <h3>团队挑战与任务进度</h3>
        </div>
        <el-table :data="taskList" border stripe>
          <el-table-column prop="title" label="任务名称" />
          <el-table-column prop="tag" label="标签" width="120" />
          <el-table-column prop="deadline" label="截止日期" />
          <el-table-column label="进度">
            <template #default="scope">
              <el-progress :percentage="scope.row.status === 1 ? 100 : 30"
                           :status="scope.row.status === 1 ? 'success' : ''" />
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue';
import request from '../../utils/request';
import { ElMessage } from 'element-plus';

const user = JSON.parse(localStorage.getItem('user') || '{}');
const activeTab = ref('members');
const memberList = ref([]);
const taskList = ref([]);

const loadData = async () => {
  // 获取待审批和正式成员
  const resMem = await request.get(`/leader/members/pending/${user.user_id}`);
  memberList.value = resMem.data;
  // 获取团队任务
  const resTask = await request.get(`/leader/tasks/${user.user_id}`);
  taskList.value = resTask.data;
};

const handleApprove = async (id, status) => {
  await request.put(`/leader/members/${id}/approve/${status}`);
  ElMessage.success(status === 1 ? '已通过申请' : '已拒绝申请');
  loadData();
};

onMounted(loadData);
</script>

<style scoped>
.team-manage-container { padding: 20px; }
.tab-header { margin-bottom: 20px; display: flex; justify-content: space-between; align-items: center; }
</style>