<template>
  <div class="member-manage-container">
    <el-tabs v-model="activeTab" type="border-card" @tab-click="handleTabClick">
      <el-tab-pane label="申请审批" name="pending">
        <div class="tab-header">
          <span class="title">待审批申请</span>
          <el-button
            type="primary"
            size="small"
            icon="Refresh"
            @click="loadPending"
            >刷新</el-button
          >
        </div>
        <el-table :data="pendingList" border stripe v-loading="loading">
          <el-table-column
            prop="username"
            label="申请人"
            align="center"
          />
          <el-table-column prop="joinTime" label="申请时间" align="center" />
          <el-table-column label="操作" align="center">
            <template #default="scope">
              <el-button
                type="success"
                size="small"
                @click="handleApprove(scope.row.id, 1)"
                >通过</el-button
              >
              <el-button
                type="danger"
                size="small"
                @click="handleApprove(scope.row.id, 2)"
                >驳回</el-button
              >
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="正式成员" name="active">
        <div class="tab-header">
          <span class="title">团队成员名单</span>
        </div>
        <div v-if="activeGroups.length === 0" class="empty-wrap">
          <el-empty description="暂无成员" />
        </div>
        <div v-else class="team-list">
          <el-card
            v-for="g in activeGroups"
            :key="g.teamId || g.team_id"
            class="team-block"
            shadow="never"
          >
            <template #header>
              <div class="team-header">
                {{
                  g.teamName || g.team_name || "团队" + (g.teamId || g.team_id)
                }}
                (ID: {{ g.teamId || g.team_id }})
              </div>
            </template>
            <el-table
              :data="g.members || []"
              border
              stripe
              size="small"
              :default-sort="{ prop: 'points', order: 'descending' }"
            >
              <el-table-column
                prop="userId"
                label="用户ID"
                align="center"
                width="120"
              />
              <el-table-column
                prop="nickname"
                label="昵称"
                align="center"
                min-width="120"
              />
              <el-table-column
                prop="points"
                label="积分"
                align="center"
                width="100"
                sortable
              />
              <el-table-column
                prop="joinTime"
                label="入队时间"
                align="center"
              />
              <el-table-column label="操作" align="center" width="120">
                <template #default="scope">
                  <el-button
                    type="danger"
                    size="small"
                    plain
                    @click="handleRemove(scope.row.id)"
                    >移除成员</el-button
                  >
                </template>
              </el-table-column>
            </el-table>
          </el-card>
        </div>
      </el-tab-pane>


    </el-tabs>
  </div>
</template>

<script setup>
import { ref, onMounted } from "vue";
import request from "../../utils/request";
import { ElMessage, ElMessageBox } from "element-plus";
import { Refresh } from "@element-plus/icons-vue";

const activeTab = ref("pending");
const pendingList = ref([]);
const activeGroups = ref([]);
const loading = ref(false);
const user = JSON.parse(localStorage.getItem("user") || "{}");

// 加载待审批
const loadPending = async () => {
  loading.value = true;
  try {
    const res = await request.get(`/leader/members/pending/${user.user_id}`);
    console.log("后端返回数据:", res);
    pendingList.value = res.data;
  } finally {
    loading.value = false;
  }
};

// 加载正式成员 (status=1)
const loadActiveMembers = async () => {
  loading.value = true;
  try {
    console.log('Loading active members for user:', user);
    if (!user.user_id) {
      console.error('User ID not found');
      activeGroups.value = [];
      return;
    }
    const res = await request.get(`/leader/members/active/${user.user_id}`);
    console.log('Active members response:', res);
    activeGroups.value = res.data || [];
  } catch (error) {
    console.error('Error loading active members:', error);
    activeGroups.value = [];
  } finally {
    loading.value = false;
  }
};

const handleTabClick = (tab) => {
  if (tab.paneName === "pending") loadPending();
  if (tab.paneName === "active") loadActiveMembers();
};

const handleApprove = async (id, status) => {
  await request.put(`/leader/members/${id}/approve/${status}`);
  ElMessage.success("操作成功");
  loadPending();
};

const handleRemove = (id) => {
  ElMessageBox.confirm("确定要将该成员移出团队吗？", "提示", {
    type: "warning",
  }).then(async () => {
    await request.delete(`/leader/members/${id}`);
    ElMessage.success("已移除");
    loadActiveMembers();
  });
};



onMounted(() => {
  loadPending();
});
</script>

<style scoped>
.member-manage-container {
  padding: 20px;
}
.tab-header {
  margin-bottom: 15px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.title {
  font-size: 15px;
  font-weight: bold;
  border-left: 4px solid #409eff;
  padding-left: 10px;
}
.team-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.team-block {
  border: 1px solid #ebeef5;
}
.team-header {
  font-weight: 600;
  color: #303133;
}
.empty-wrap {
  padding: 20px 0;
}
</style>
