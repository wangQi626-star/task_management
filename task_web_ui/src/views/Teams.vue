<template>
  <div class="teams-container">
    <el-tabs v-model="activeTab">
      <el-tab-pane label="我的团队" name="myTeams">
        <el-row :gutter="20">
          <el-col :span="8" v-for="team in myTeams" :key="team.id">
            <el-card class="team-card">
              <h3>{{ team.team_name }}</h3>
              <p>{{ team.description }}</p>
              <div class="team-actions">
                <el-tag :type="getTeamStatus(team).type">
                  {{ getTeamStatus(team).label }}
                </el-tag>
                <el-button
                  type="danger"
                  size="small"
                  @click="exitTeam(team.team_id)"
                  >退出团队</el-button
                >
              </div>
            </el-card>
          </el-col>
        </el-row>
        <el-empty
          v-if="myTeams.length === 0"
          description="你还没有加入任何团队"
        />
      </el-tab-pane>

      <el-tab-pane label="发现团队" name="allTeams">
        <el-table :data="allTeams" border stripe>
          <el-table-column prop="team_name" label="团队名称" />
          <el-table-column prop="description" label="团队简介" />
          <el-table-column label="操作" width="200">
            <template #default="scope">
              <el-button
                type="primary"
                size="small"
                @click="applyJoin(scope.row.team_id)"
                :disabled="isMember(scope.row.team_id)"
              >
                {{ isMember(scope.row.team_id) ? "已在队中" : "申请加入" }}
              </el-button>
              <el-button
                type="warning"
                size="small"
                plain
                @click="reportTeam(scope.row)"
                >举报</el-button
              >
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <div v-if="user.role === 'TEAM_LEADER'" class="create-btn">
      <el-button type="warning" icon="Plus" @click="showCreateDialog = true"
        >创建我的团队</el-button
      >
    </div>

    <el-dialog v-model="showCreateDialog" title="创建新团队">
      <el-form :model="newTeam" label-width="80px">
        <el-form-item label="团队名称">
          <el-input v-model="newTeam.team_name" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="newTeam.description" type="textarea" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCreateDialog = false">取消</el-button>
        <el-button type="primary" @click="handleCreateTeam">提交审核</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from "vue";
import request from "../utils/request";
import { ElMessage, ElMessageBox } from "element-plus";

const user = JSON.parse(localStorage.getItem("user") || "{}");
const activeTab = ref("myTeams");
const myTeams = ref([]);
const allTeams = ref([]);
const showCreateDialog = ref(false);
const newTeam = ref({
  team_name: "",
  description: "",
  creator_id: user.user_id,
});

const loadData = async () => {
  try {
    // 修正：将 /user/ 改为 /my/ 以匹配后端的 @GetMapping("/my/{userId}")
    const resMy = await request.get(`/teams/my/${user.user_id}`);
    myTeams.value = resMy.data;

    const resAll = await request.get("/teams/all");
    allTeams.value = resAll.data;
  } catch (error) {
    console.error("加载失败", error);
  }
};

const applyJoin = async (teamId) => {
  await request.post("/teams/join", {
    team_id: teamId,
    user_id: user.user_id,
  });
  ElMessage.success("申请已提交，请等待组长审批");
};

const handleCreateTeam = async () => {
  await request.post("/teams/add", newTeam.value);
  ElMessage.success("团队创建申请已提交给系统管理员审核");
  showCreateDialog.value = false;
};

const reportTeam = async (team) => {
  try {
    const { value } = await ElMessageBox.prompt("请输入举报原因", "举报团队", {
      confirmButtonText: "提交",
      cancelButtonText: "取消",
      inputPlaceholder: "请填写原因",
      inputValidator: (val) => !!val || "举报原因不能为空",
    });
    await request.post("/teams/report", {
      team_id: team.team_id,
      reporter_id: user.user_id,
      reason: value,
    });
    ElMessage.success("举报已提交");
  } catch (e) {
    if (e !== "cancel") {
      ElMessage.error("举报提交失败");
    }
  }
};

const getTeamStatus = (team) => {
  if (team.approval_status === 1) return { label: "已加入", type: "success" };
  if (team.approval_status === 0) return { label: "待审核", type: "warning" };
  if (team.approval_status === 2) return { label: "已拒绝", type: "danger" };
  return { label: "待审核", type: "warning" };
};

// 判断是否已经是成员
const isMember = (teamId) => {
  return myTeams.value.some((t) => t.team_id === teamId);
};

// 退出团队
const exitTeam = async (teamId) => {
  try {
    console.log("退出团队参数:", { team_id: teamId, user_id: user.user_id });
    const response = await request.delete(`/teams/exit`, {
      params: {
        team_id: teamId,
        user_id: user.user_id,
      },
    });
    console.log("退出团队成功:", response);
    ElMessage.success("已成功退出团队");
    loadData(); // 重新加载团队数据
  } catch (error) {
    console.error("退出团队失败", error);
    if (error.response) {
      console.error("错误状态码:", error.response.status);
      console.error("错误数据:", error.response.data);
      ElMessage.error(`退出团队失败: ${error.response.data || error.response.status}`);
    } else {
      ElMessage.error("退出团队失败: " + error.message);
    }
  }
};

onMounted(loadData);
</script>

<style scoped>
.teams-container {
  padding: 20px;
  position: relative;
}
.create-btn {
  position: absolute;
  top: 20px;
  right: 20px;
}
.team-card {
  margin-bottom: 20px;
}
.team-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 10px;
}
</style>
