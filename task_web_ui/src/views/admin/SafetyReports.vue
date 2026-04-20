<template>
  <div class="safety-reports">
    <el-card shadow="never">
      <template #header>内容安全监控</template>
      <el-tabs v-model="activeTab" type="card">
        <el-tab-pane label="笔记举报" name="NOTE">
          <el-table :data="noteReports" border v-loading="loadingReports">
            <el-table-column prop="id" label="举报ID" width="80" />
            <el-table-column prop="targetTitle" label="笔记主题" min-width="180" />
            <el-table-column
              prop="reason"
              label="举报原因"
              show-overflow-tooltip
            />
            <el-table-column prop="createTime" label="举报时间" width="160" />
            <el-table-column label="操作" width="240">
              <template #default="scope">
                <el-button
                  size="small"
                  type="primary"
                  link
                  @click="viewNoteDetail(scope.row.noteId)"
                  >查看笔记</el-button
                >
                <el-button
                  size="small"
                  type="danger"
                  link
                  @click="processReport(scope.row.id, scope.row.noteId, 'delete')"
                  >删除笔记</el-button
                >
                <el-button
                  size="small"
                  type="info"
                  link
                  @click="processReport(scope.row.id, scope.row.noteId, 'ignore')"
                  >标记已处理</el-button
                >
              </template>
            </el-table-column>
          </el-table>
          <el-empty
            v-if="noteReports.length === 0 && !loadingReports"
            description="暂无待处理笔记举报"
          />
        </el-tab-pane>

        <el-tab-pane label="团队举报" name="TEAM">
          <el-table :data="teamReports" border v-loading="loadingReports">
            <el-table-column prop="id" label="举报ID" width="80" />
            <el-table-column prop="targetTitle" label="团队名称" min-width="180" />
            <el-table-column
              prop="reason"
              label="举报原因"
              show-overflow-tooltip
            />
            <el-table-column prop="createTime" label="举报时间" width="160" />
            <el-table-column label="操作" width="240">
              <template #default="scope">
                <el-button
                  size="small"
                  type="primary"
                  link
                  @click="viewTeamDetail(scope.row.targetId)"
                  >查看团队</el-button
                >
                <el-button
                  size="small"
                  type="danger"
                  link
                  @click="banTeam(scope.row.targetId)"
                  >封禁团队</el-button
                >
                <el-button
                  size="small"
                  type="info"
                  link
                  @click="processReport(scope.row.id, null, 'ignore')"
                  >标记已处理</el-button
                >
              </template>
            </el-table-column>
          </el-table>
          <el-empty
            v-if="teamReports.length === 0 && !loadingReports"
            description="暂无待处理团队举报"
          />
        </el-tab-pane>

        <el-tab-pane label="挑战举报" name="CHALLENGE">
          <el-table :data="challengeReports" border v-loading="loadingReports">
            <el-table-column prop="id" label="举报ID" width="80" />
            <el-table-column prop="targetTitle" label="挑战标题" min-width="180" />
            <el-table-column prop="reason" label="举报原因" show-overflow-tooltip />
            <el-table-column prop="createTime" label="举报时间" width="160" />
            <el-table-column label="操作" width="280">
              <template #default="scope">
                <el-button
                  size="small"
                  type="primary"
                  link
                  @click="viewChallengeDetail(scope.row.targetId)"
                  >查看挑战</el-button
                >
                <el-button
                  size="small"
                  type="success"
                  link
                  @click="approveChallengeReport(scope.row.id)"
                  >通过</el-button
                >
                <el-button
                  size="small"
                  type="warning"
                  link
                  @click="rejectChallengeReport(scope.row.id)"
                  >驳回</el-button
                >
                <el-button
                  size="small"
                  type="danger"
                  link
                  @click="removeChallenge(scope.row.id, scope.row.targetId)"
                  >下架挑战</el-button
                >
              </template>
            </el-table-column>
          </el-table>
          <el-empty
            v-if="challengeReports.length === 0 && !loadingReports"
            description="暂无待处理挑战举报"
          />
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <el-dialog
      v-model="noteDetailDialogVisible"
      title="被举报笔记详情"
      width="600px"
    >
      <h3>{{ currentNoteDetail.title }}</h3>
      <p style="white-space: pre-wrap">{{ currentNoteDetail.content }}</p>
      <p style="color: #909399; font-size: 13px">
        发布人:
        {{ currentNoteDetail.user ? currentNoteDetail.user.nickname : "未知" }}
      </p>
      <p style="color: #909399; font-size: 13px">
        发布时间: {{ currentNoteDetail.create_time }}
      </p>
      <template #footer>
        <el-button @click="noteDetailDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="teamDetailDialogVisible"
      title="被举报团队详情"
      width="520px"
    >
      <div v-if="teamDetail">
        <p><strong>团队名称:</strong> {{ teamDetail.team_name }}</p>
        <p><strong>团队简介:</strong> {{ teamDetail.description || "--" }}</p>
        <p><strong>创建者:</strong> {{ teamDetail.creator_name || "--" }}</p>
      </div>
      <template #footer>
        <el-button @click="teamDetailDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="challengeDetailDialogVisible"
      title="被举报挑战详情"
      width="560px"
    >
      <div v-if="challengeDetail">
        <p><strong>挑战标题:</strong> {{ challengeDetail.title }}</p>
        <p><strong>所属团队:</strong> {{ challengeDetail.teamName || "--" }}</p>
        <p><strong>描述:</strong> {{ challengeDetail.description || "--" }}</p>
        <p><strong>开始时间:</strong> {{ challengeDetail.startTime || "--" }}</p>
        <p><strong>截止时间:</strong> {{ challengeDetail.endTime || "--" }}</p>
        <p><strong>固定积分:</strong> {{ challengeDetail.challengePoints ?? 0 }}</p>
      </div>
      <template #footer>
        <el-button @click="challengeDetailDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from "vue";
import request from "../../utils/request";
import { ElMessage, ElMessageBox } from "element-plus";

const pendingReports = ref([]);
const activeTab = ref("NOTE");
const noteReports = computed(() =>
  pendingReports.value.filter((r) => r.targetType === "NOTE"),
);
const teamReports = computed(() =>
  pendingReports.value.filter((r) => r.targetType === "TEAM"),
);
const challengeReports = computed(() =>
  pendingReports.value.filter((r) => r.targetType === "CHALLENGE"),
);

const loadingReports = ref(false);
const noteDetailDialogVisible = ref(false);
const currentNoteDetail = ref({});
const teamDetailDialogVisible = ref(false);
const teamDetail = ref(null);
const challengeDetailDialogVisible = ref(false);
const challengeDetail = ref(null);

const loadPendingReports = async () => {
  loadingReports.value = true;
  try {
    const res = await request.get("/admin/reports/pending");
    pendingReports.value = res.data || [];
  } catch (e) {
    ElMessage.error("加载举报列表失败");
  } finally {
    loadingReports.value = false;
  }
};

const viewNoteDetail = async (noteId) => {
  try {
    const res = await request.get(`/notes/${noteId}`);
    currentNoteDetail.value = res.data;
    noteDetailDialogVisible.value = true;
  } catch (e) {
    ElMessage.error("获取笔记详情失败");
  }
};

const processReport = async (reportId, noteId, action) => {
  let confirmMsg = "";

  if (action === "delete") {
    confirmMsg = "确认删除此笔记并标记举报为已处理吗？此操作不可逆！";
  } else if (action === "ignore") {
    confirmMsg = "确认忽略此举报并标记为已处理吗？";
  } else {
    return;
  }

  try {
    await ElMessageBox.confirm(confirmMsg, "提示", { type: "warning" });
    if (action === "delete") {
      await request.delete(`/admin/reports/${reportId}/deleteNote/${noteId}`);
    } else {
      await request.put(`/admin/reports/${reportId}/ignore`);
    }
    ElMessage.success("处理成功");
    loadPendingReports();
  } catch (_) {
    // ignore
  }
};

const viewTeamDetail = async (teamId) => {
  try {
    const res = await request.get(`/admin/teams/${teamId}`);
    teamDetail.value = res.data;
    teamDetailDialogVisible.value = true;
  } catch (e) {
    ElMessage.error("获取团队详情失败");
  }
};

const banTeam = async (teamId) => {
  try {
    await ElMessageBox.confirm("确认封禁该团队吗？", "提示", { type: "warning" });
    await request.put(`/admin/teams/${teamId}/ban`);
    ElMessage.success("团队已封禁");
    loadPendingReports();
  } catch (_) {
    // ignore
  }
};

const viewChallengeDetail = async (challengeId) => {
  try {
    const res = await request.get(`/admin/challenges/${challengeId}`);
    challengeDetail.value = res.data;
    challengeDetailDialogVisible.value = true;
  } catch (e) {
    ElMessage.error("获取挑战详情失败");
  }
};

const approveChallengeReport = async (reportId) => {
  try {
    await ElMessageBox.confirm("确认通过该挑战举报并结案吗？", "提示", {
      type: "warning",
    });
    await request.put(`/admin/reports/${reportId}/challenge/approve`);
    ElMessage.success("举报已通过");
    loadPendingReports();
  } catch (_) {
    // ignore
  }
};

const rejectChallengeReport = async (reportId) => {
  try {
    await ElMessageBox.confirm("确认驳回该挑战举报吗？", "提示", {
      type: "warning",
    });
    await request.put(`/admin/reports/${reportId}/challenge/reject`);
    ElMessage.success("举报已驳回");
    loadPendingReports();
  } catch (_) {
    // ignore
  }
};

const removeChallenge = async (reportId, challengeId) => {
  try {
    await ElMessageBox.confirm("确认下架该挑战并结案吗？", "提示", {
      type: "warning",
    });
    await request.delete(`/admin/reports/${reportId}/challenge/remove/${challengeId}`);
    ElMessage.success("挑战已下架");
    loadPendingReports();
  } catch (_) {
    // ignore
  }
};

onMounted(loadPendingReports);
</script>

<style scoped>
.safety-reports {
  padding: 20px;
}
</style>
