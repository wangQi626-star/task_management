<template>
  <div class="leader-notices">
    <div class="page-header">
      <div>
        <h2>团队公告</h2>
        <p class="muted">发布团队通知，可选择单个团队或全部团队。</p>
      </div>
    </div>

    <el-card shadow="never" class="card-block">
      <el-form :model="form" label-width="90px">
        <el-form-item label="公告标题">
          <el-input v-model="form.title" placeholder="请输入公告标题" />
        </el-form-item>
        <el-form-item label="公告内容">
          <el-input
            v-model="form.content"
            type="textarea"
            :rows="4"
            placeholder="请输入公告内容"
          />
        </el-form-item>
        <el-form-item label="发布范围">
          <el-select v-model="form.team_id" placeholder="选择团队">
            <el-option :value="null" label="全部团队" />
            <el-option
              v-for="t in teams"
              :key="t.team_id"
              :label="t.team_name"
              :value="t.team_id"
            />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="publishNotice" :loading="publishing">
            发布公告
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never" class="card-block list-block">
      <template #header>公告列表</template>
      <el-table :data="noticeList" border stripe v-loading="loading">
        <el-table-column prop="title" label="标题" min-width="160" />
        <el-table-column prop="team_name" label="发布范围" width="120" />
        <el-table-column prop="create_time" label="发布时间" width="170" />
        <el-table-column prop="content" label="内容" min-width="220" />
      </el-table>
      <el-empty v-if="!loading && noticeList.length === 0" description="暂无公告" />
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from "vue";
import request from "../../utils/request";
import { ElMessage } from "element-plus";

const user = JSON.parse(localStorage.getItem("user") || "{}");
const teams = ref([]);
const publishing = ref(false);
const loading = ref(false);
const noticeList = ref([]);
const form = ref({
  title: "",
  content: "",
  team_id: null,
});

const loadTeams = async () => {
  if (!user.user_id) return;
  const res = await request.get(`/teams/my/${user.user_id}`);
  teams.value = res.data || [];
};

const publishNotice = async () => {
  if (!form.value.title || !form.value.content) {
    ElMessage.warning("请填写标题和内容");
    return;
  }
  publishing.value = true;
  try {
    await request.post("/leader/notices/publish", {
      leaderId: user.user_id,
      title: form.value.title,
      content: form.value.content,
      team_id: form.value.team_id,
    });
    ElMessage.success("公告已发布");
    form.value.title = "";
    form.value.content = "";
    form.value.team_id = null;
    loadNotices();
  } catch (e) {
    ElMessage.error("发布失败");
  } finally {
    publishing.value = false;
  }
};

const loadNotices = async () => {
  if (!user.user_id) return;
  loading.value = true;
  try {
    const res = await request.get(`/leader/notices/list/${user.user_id}`);
    noticeList.value = res.data || [];
  } catch (e) {
    ElMessage.error("加载公告失败");
  } finally {
    loading.value = false;
  }
};

onMounted(() => {
  loadTeams();
  loadNotices();
});
</script>

<style scoped>
.leader-notices {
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
  max-width: 720px;
}

.list-block {
  margin-top: 16px;
  max-width: none;
}
</style>
