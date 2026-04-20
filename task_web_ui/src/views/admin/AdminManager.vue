<template>
  <div class="admin-manager-container">
    <el-tabs v-model="activeTab" type="card">
      <el-tab-pane label="用户账户管理" name="users">
        <div class="tab-actions">
          <el-button type="primary" size="small" @click="openCreateLeader">
            新建团队组长
          </el-button>
        </div>
        <el-table :data="users" border>
          <el-table-column prop="user_id" label="ID" width="80" />
          <el-table-column prop="username" label="用户名" />
          <el-table-column prop="nickname" label="昵称" />
          <el-table-column label="角色" width="120">
            <template #default="scope">
              <el-tag
                :type="
                  scope.row.role === 'ADMIN'
                    ? 'danger'
                    : scope.row.role === 'TEAM_LEADER'
                      ? 'warning'
                      : 'info'
                "
              >
                {{
                  scope.row.role === "ADMIN"
                    ? "管理员"
                    : scope.row.role === "TEAM_LEADER"
                      ? "组长"
                      : "用户"
                }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="120">
            <template #default="scope">
              <el-tag :type="scope.row.status === 1 ? 'success' : 'danger'">
                {{ scope.row.status === 1 ? "正常" : "禁用" }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="150">
            <template #default="scope">
              <el-button
                size="small"
                :type="scope.row.status === 1 ? 'danger' : 'success'"
                @click="toggleUserStatus(scope.row)"
              >
                {{ scope.row.status === 1 ? "禁用" : "启用" }}
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="团队组织管理" name="teams">
        <el-table :data="pendingTeams" border>
          <el-table-column prop="team_id" label="ID" width="80" />
          <el-table-column prop="team_name" label="团队名称" />
          <el-table-column prop="description" label="简介" />
          <el-table-column label="创建者" width="120">
            <template #default="scope">
              {{ scope.row.creator_name || "未知" }}
            </template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="scope">
              <el-tag
                :type="
                  scope.row.approval_status === 0
                    ? 'warning'
                    : scope.row.approval_status === 1
                      ? 'success'
                      : 'danger'
                "
              >
                {{
                  scope.row.approval_status === 0
                    ? "待审批"
                    : scope.row.approval_status === 1
                      ? "已通过"
                      : "已拒绝"
                }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="150">
            <template #default="scope">
              <el-button
                size="small"
                type="success"
                link
                @click="approveTeam(scope.row.team_id, 1)"
                >通过</el-button
              >
              <el-button
                size="small"
                type="danger"
                link
                @click="approveTeam(scope.row.team_id, 2)"
                >拒绝</el-button
              >
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="标签与挑战管理" name="challenge">
        <el-row :gutter="16">
          <el-col :span="14">
            <el-card shadow="never">
              <template #header>
                <div class="section-header">
                  <span>常用标签管理</span>
                  <el-button type="primary" size="small" @click="openTagDialog()"
                    >新增标签</el-button
                  >
                </div>
              </template>

              <el-table :data="commonTags" border v-loading="loadingTags">
                <el-table-column prop="id" label="ID" width="70" />
                <el-table-column prop="tagName" label="标签名称" min-width="140" />
                <el-table-column prop="sortOrder" label="排序" width="90" />
                <el-table-column label="状态" width="90">
                  <template #default="scope">
                    <el-tag :type="scope.row.enabled === 1 ? 'success' : 'info'">
                      {{ scope.row.enabled === 1 ? "启用" : "停用" }}
                    </el-tag>
                  </template>
                </el-table-column>
                <el-table-column label="操作" width="180">
                  <template #default="scope">
                    <el-button link type="primary" @click="openTagDialog(scope.row)">
                      编辑
                    </el-button>
                    <el-button link type="danger" @click="deleteTag(scope.row)">
                      删除
                    </el-button>
                  </template>
                </el-table-column>
              </el-table>
            </el-card>
          </el-col>

          <el-col :span="10">
            <el-card shadow="never">
              <template #header>
                <span>挑战积分统一配置</span>
              </template>
              <el-form label-width="120px">
                <el-form-item label="固定积分">
                  <el-input-number v-model="challengeConfig.fixedPoints" :min="0" :step="1" />
                </el-form-item>
                <el-form-item>
                  <el-button type="primary" @click="saveChallengeConfig">
                    保存配置
                  </el-button>
                </el-form-item>
              </el-form>
              <div class="tip-text">
                说明：组长发布新的团队挑战时，将自动使用该固定积分。
              </div>
            </el-card>
          </el-col>
        </el-row>
      </el-tab-pane>
    </el-tabs>

    <el-dialog
      v-model="createLeaderVisible"
      title="新建团队组长"
      width="480px"
      @closed="handleCreateLeaderDialogClosed"
    >
      <el-form
        ref="createLeaderFormRef"
        :model="createLeaderForm"
        :rules="createLeaderRules"
        label-width="90px"
        autocomplete="off"
      >
        <input
          class="autofill-trap"
          type="text"
          autocomplete="username"
          tabindex="-1"
        />
        <input
          class="autofill-trap"
          type="password"
          autocomplete="new-password"
          tabindex="-1"
        />
        <el-form-item label="用户名" prop="username">
          <el-input
            v-model="createLeaderForm.username"
            autocomplete="new-username"
            name="create-leader-username"
          />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input
            v-model="createLeaderForm.password"
            show-password
            autocomplete="new-password"
            name="create-leader-password"
          />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input
            v-model="createLeaderForm.confirmPassword"
            show-password
            autocomplete="new-password"
            name="create-leader-confirm-password"
          />
        </el-form-item>
        <el-form-item label="昵称" prop="nickname">
          <el-input v-model="createLeaderForm.nickname" />
        </el-form-item>
        <el-form-item label="角色">
          <el-input value="团队组长" disabled />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createLeaderVisible = false">取消</el-button>
        <el-button type="primary" @click="submitCreateLeader">
          创建
        </el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="tagDialogVisible" :title="tagDialogTitle" width="420px">
      <el-form :model="tagForm" label-width="90px">
        <el-form-item label="标签名称">
          <el-input v-model="tagForm.tagName" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="tagForm.sortOrder" :min="0" :step="1" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch
            v-model="tagForm.enabled"
            :active-value="1"
            :inactive-value="0"
            active-text="启用"
            inactive-text="停用"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="tagDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveTag">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, watch, reactive, nextTick } from "vue";
import { useRoute } from "vue-router";
import request from "../../utils/request";
import { ElMessage, ElMessageBox } from "element-plus";

const route = useRoute();
const resolveTabByPath = (path) => {
  if (path?.includes("/admin/teams")) return "teams";
  if (path?.includes("/admin/challenges")) return "challenge";
  return "users";
};
const activeTab = ref(resolveTabByPath(route.path));
const users = ref([]);
const pendingTeams = ref([]);
const createLeaderVisible = ref(false);
const createLeaderFormRef = ref(null);

const commonTags = ref([]);
const loadingTags = ref(false);
const challengeConfig = ref({ fixedPoints: 10 });
const tagDialogVisible = ref(false);
const tagDialogTitle = ref("新增标签");
const editingTagId = ref(null);
const tagForm = reactive({ tagName: "", sortOrder: 0, enabled: 1 });

const createLeaderForm = reactive({
  username: "",
  password: "",
  confirmPassword: "",
  nickname: "",
});

const createLeaderRules = {
  username: [
    {
      validator: (rule, value, callback) => {
        if (!value || !String(value).trim()) {
          callback(new Error("请输入用户名"));
        } else {
          callback();
        }
      },
      trigger: "blur",
    },
  ],
  password: [
    {
      validator: (rule, value, callback) => {
        if (!value || !String(value).trim()) {
          callback(new Error("请输入密码"));
        } else {
          callback();
        }
      },
      trigger: "blur",
    },
    { min: 6, message: "密码不能少于6位", trigger: "blur" },
  ],
  confirmPassword: [
    { required: true, message: "请再次输入密码", trigger: "blur" },
    {
      validator: (rule, value, callback) => {
        if (value !== createLeaderForm.password) {
          callback(new Error("两次输入密码不一致"));
        } else {
          callback();
        }
      },
      trigger: "blur",
    },
  ],
  nickname: [{ required: true, message: "请输入昵称", trigger: "blur" }],
};

watch(
  () => route.fullPath,
  () => {
    activeTab.value = resolveTabByPath(route.path);
    loadTabContent(activeTab.value);
  },
);

watch(activeTab, (tab) => {
  loadTabContent(tab);
});

const loadUsers = async () => {
  const res = await request.get("/admin/users");
  users.value = res.data;
};

const toggleUserStatus = async (user) => {
  const newStatus = user.status === 1 ? 0 : 1;
  await request.put(`/admin/users/${user.user_id}/status/${newStatus}`);
  ElMessage.success("操作成功");
  loadUsers();
};

const loadPendingTeams = async () => {
  const res = await request.get("/admin/teams");
  pendingTeams.value = res.data;
};

const approveTeam = async (teamId, status) => {
  await request.put(`/admin/teams/${teamId}/approve/${status}`);
  ElMessage.success("审批成功");
  loadPendingTeams();
};

const loadCommonTags = async () => {
  loadingTags.value = true;
  try {
    const res = await request.get("/admin/common-tags");
    commonTags.value = res.data || [];
  } finally {
    loadingTags.value = false;
  }
};

const loadChallengeConfig = async () => {
  const res = await request.get("/admin/challenge/config");
  challengeConfig.value = res.data || { fixedPoints: 10 };
};

const saveChallengeConfig = async () => {
  await request.put("/admin/challenge/config", challengeConfig.value);
  ElMessage.success("挑战固定积分已更新");
};

const openTagDialog = (row) => {
  if (row) {
    tagDialogTitle.value = "编辑标签";
    editingTagId.value = row.id;
    tagForm.tagName = row.tagName;
    tagForm.sortOrder = row.sortOrder ?? 0;
    tagForm.enabled = row.enabled ?? 1;
  } else {
    tagDialogTitle.value = "新增标签";
    editingTagId.value = null;
    tagForm.tagName = "";
    tagForm.sortOrder = 0;
    tagForm.enabled = 1;
  }
  tagDialogVisible.value = true;
};

const saveTag = async () => {
  if (!tagForm.tagName || !String(tagForm.tagName).trim()) {
    ElMessage.warning("标签名称不能为空");
    return;
  }

  const payload = {
    tagName: String(tagForm.tagName).trim(),
    sortOrder: tagForm.sortOrder,
    enabled: tagForm.enabled,
  };

  if (editingTagId.value) {
    await request.put(`/admin/common-tags/${editingTagId.value}`, payload);
    ElMessage.success("标签已更新");
  } else {
    await request.post("/admin/common-tags", payload);
    ElMessage.success("标签已新增");
  }
  tagDialogVisible.value = false;
  loadCommonTags();
};

const deleteTag = async (row) => {
  try {
    await ElMessageBox.confirm(`确认删除标签“${row.tagName}”吗？`, "提示", {
      type: "warning",
    });
    await request.delete(`/admin/common-tags/${row.id}`);
    ElMessage.success("标签已删除");
    loadCommonTags();
  } catch (_) {
    // ignore
  }
};

const resetCreateLeaderForm = () => {
  createLeaderForm.username = "";
  createLeaderForm.password = "";
  createLeaderForm.confirmPassword = "";
  createLeaderForm.nickname = "";
};

const openCreateLeader = () => {
  resetCreateLeaderForm();
  createLeaderVisible.value = true;
};

const handleCreateLeaderDialogClosed = () => {
  resetCreateLeaderForm();
  createLeaderFormRef.value?.clearValidate();
};

watch(createLeaderVisible, async (visible) => {
  if (visible) {
    await nextTick();
    resetCreateLeaderForm();
    createLeaderFormRef.value?.clearValidate();
  }
});

const submitCreateLeader = async () => {
  await createLeaderFormRef.value.validate(async (valid) => {
    if (!valid) return;
    try {
      const username = createLeaderForm.username.trim();
      const password = createLeaderForm.password.trim();
      if (!username || !password) {
        ElMessage.warning("用户名和密码不能为空");
        return;
      }

      await request.post("/auth/register", {
        username,
        password,
        nickname: createLeaderForm.nickname.trim(),
        role: "TEAM_LEADER",
      });
      ElMessage.success("创建成功");
      createLeaderVisible.value = false;
      loadUsers();
    } catch (e) {
      ElMessage.error("创建失败，用户名可能已存在");
    }
  });
};

const loadTabContent = (tabName) => {
  if (tabName === "users") loadUsers();
  else if (tabName === "teams") loadPendingTeams();
  else if (tabName === "challenge") {
    loadCommonTags();
    loadChallengeConfig();
  }
};

onMounted(() => {
  loadTabContent(activeTab.value);
});
</script>

<style scoped>
.admin-manager-container {
  padding: 20px;
}

.tab-actions {
  display: flex;
  justify-content: flex-end;
  margin-bottom: 12px;
}

.autofill-trap {
  position: absolute;
  opacity: 0;
  pointer-events: none;
  height: 0;
  width: 0;
  border: 0;
  padding: 0;
}

.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.tip-text {
  font-size: 13px;
  color: #909399;
}
</style>
