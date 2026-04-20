<template>
  <el-container class="layout-wrapper">
    <el-aside :width="isCollapse ? '60px' : '180px'" class="aside-menu">
      <div class="logo-area">
        <el-icon v-if="isCollapse" size="20"><Platform /></el-icon>
        <span v-else class="logo-text">事务管理系统</span>
      </div>

      <el-menu
        :default-active="$route.path"
        :collapse="isCollapse"
        router
        class="custom-menu"
        background-color="transparent"
        text-color="#475569"
        active-text-color="#3b82f6"
      >
        <el-menu-item index="/dashboard/home">
          <el-icon><Monitor /></el-icon>
          <template #title>首页看板</template>
        </el-menu-item>

        <el-menu-item-group
          v-if="userRole === 'USER' || userRole === 'TEAM_LEADER'"
          title="个人工作台"
        >
          <el-menu-item index="/dashboard/tasks">
            <el-icon class="icon-user"><Checked /></el-icon>
            <template #title>事务管理</template>
          </el-menu-item>
          <el-menu-item index="/dashboard/courses">
            <el-icon class="icon-user"><Notebook /></el-icon>
            <template #title>我的课表</template>
          </el-menu-item>
          <el-menu-item index="/dashboard/notes">
            <el-icon class="icon-user"><EditPen /></el-icon>
            <template #title>笔记随心记</template>
          </el-menu-item>
          <el-menu-item index="/dashboard/teams">
            <el-icon class="icon-user"><Connection /></el-icon>
            <template #title>团队协作</template>
          </el-menu-item>
          <el-menu-item index="/dashboard/events">
            <el-icon class="icon-user"><Trophy /></el-icon>
            <template #title>团队活动</template>
          </el-menu-item>
        </el-menu-item-group>

        <el-menu-item-group
          v-if="userRole === 'TEAM_LEADER'"
          title="组长管理中心"
        >
          <el-menu-item index="/dashboard/leader/members">
            <el-icon class="icon-leader"><User /></el-icon>
            <template #title>团队成员管理</template>
          </el-menu-item>

          <el-menu-item index="/dashboard/leader/events">
            <el-icon class="icon-leader"><Monitor /></el-icon>
            <template #title>活动管理</template>
          </el-menu-item>

          <el-menu-item index="/dashboard/leader/challenges">
            <el-icon class="icon-leader"><Trophy /></el-icon>
            <template #title>挑战管理</template>
          </el-menu-item>

          <el-menu-item index="/dashboard/leader/notices">
            <el-icon class="icon-leader"><BellFilled /></el-icon>
            <template #title>团队公告</template>
          </el-menu-item>

          <el-menu-item index="/dashboard/leader/board">
            <el-icon class="icon-leader"><Monitor /></el-icon>
            <template #title>活动看板</template>
          </el-menu-item>
        </el-menu-item-group>

        <el-menu-item-group v-if="userRole === 'ADMIN'" title="系统运维">
          <el-menu-item index="/dashboard/admin/users">
            <el-icon class="icon-admin"><Avatar /></el-icon>
            <template #title>用户管控</template>
          </el-menu-item>
          <el-menu-item index="/dashboard/admin/reports">
            <el-icon class="icon-admin"><WarnTriangleFilled /></el-icon>
            <template #title>安全监控</template>
          </el-menu-item>
          <el-menu-item index="/dashboard/admin/notices">
            <el-icon class="icon-admin"><BellFilled /></el-icon>
            <template #title>公告管理</template>
          </el-menu-item>
          <el-menu-item index="/dashboard/admin/challenges">
            <el-icon class="icon-admin"><Trophy /></el-icon>
            <template #title>标签与挑战管理</template>
          </el-menu-item>
        </el-menu-item-group>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="custom-header">
        <div class="header-left">
          <el-icon class="collapse-btn" @click="isCollapse = !isCollapse">
            <Expand v-if="isCollapse" /><Fold v-else />
          </el-icon>
        </div>

        <div class="header-right">
          <el-tag v-if="userRole !== 'ADMIN'" type="warning" effect="light" style="margin-right: 10px">
            总积分：{{ totalPoints }}
          </el-tag>

          <el-tag :type="roleTagType" effect="dark" style="margin-right: 15px">
            {{ roleName }}
          </el-tag>

          <el-dropdown trigger="click" @command="handleCommand">
            <div class="user-profile">
              <el-avatar :size="32" :src="userAvatar" />
              <span class="user-name">{{ username }}</span>
              <el-icon><CaretBottom /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                <el-dropdown-item command="logout" divided
                  >退出登录</el-dropdown-item
                >
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="custom-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { ref, onMounted, computed } from "vue";
import { useRouter } from "vue-router";
import {
  Monitor,
  Checked,
  Notebook,
  EditPen,
  Connection,
  User,
  Trophy,
  Avatar,
  WarnTriangleFilled,
  BellFilled,
  Fold,
  Expand,
  CaretBottom,
  Platform,
} from "@element-plus/icons-vue";

const router = useRouter();
const isCollapse = ref(false);
const username = ref("用户");
const userRole = ref("");
const userAvatar = ref(""); // 新增：响应式头像变量
const totalPoints = ref(0);

// 身份提示逻辑
const roleName = computed(() => {
  if (userRole.value === "ADMIN") return "系统管理员";
  if (userRole.value === "TEAM_LEADER") return "团队组长";
  return "普通用户";
});

const roleTagType = computed(() => {
  if (userRole.value === "ADMIN") return "danger";
  if (userRole.value === "TEAM_LEADER") return "warning";
  return "success";
});

// 初始化用户信息
const initUserInfo = () => {
  const userJson = localStorage.getItem("user");
  if (userJson) {
    const user = JSON.parse(userJson);
    username.value = user.nickname || user.username || "未知用户";
    userRole.value = user.role;
    totalPoints.value = user.points ?? 0;

    // 如果数据库有头像文件名，拼接后端静态资源地址；否则显示 Element Plus 默认图
    if (user.avatar) {
      userAvatar.value = `http://localhost:8080/uploads/${user.avatar}`;
    } else {
      userAvatar.value =
        "https://cube.elemecdn.com/0/88/03b0d39583f48206768a7534e55bcpng.png";
    }
  } else {
    router.push("/login");
  }
};

onMounted(() => {
  initUserInfo();
  // 监听自定义事件，用户信息更新后立即刷新显示
  window.addEventListener("userUpdated", initUserInfo);
});

// 统一处理下拉菜单命令
const handleCommand = (command) => {
  if (command === "logout") {
    handleLogout();
  } else if (command === "profile") {
    router.push("/dashboard/profile");
  }
};

const handleLogout = () => {
  localStorage.removeItem("user");
  router.push("/login");
};
</script>

<style scoped>
@import url("https://fonts.googleapis.com/css2?family=Poppins:wght@400;500;600;700&family=Noto+Sans+SC:wght@400;500;600;700&display=swap");

.layout-wrapper {
  height: 100vh;
  font-family:
    "Poppins",
    "Noto Sans SC",
    "Segoe UI",
    system-ui,
    -apple-system,
    sans-serif;
}

.aside-menu {
  background:
    radial-gradient(
      circle at 85% 15%,
      rgba(220, 252, 231, 0.7),
      transparent 40%
    ),
    radial-gradient(
      circle at 95% 85%,
      rgba(254, 243, 199, 0.6),
      transparent 45%
    ),
    linear-gradient(135deg, #ffffff 0%, #f0fdf4 100%);
  transition: width 0.3s;
  border-right: 1px solid rgba(226, 232, 240, 0.6);
}

.logo-area {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(255, 255, 255, 0.5);
  color: #1e293b;
  border-bottom: 1px solid rgba(226, 232, 240, 0.6);
}

.logo-text {
  font-size: 16px;
  font-weight: bold;
}

.custom-header {
  background: white;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 20px;
  border-bottom: 1px solid rgba(226, 232, 240, 0.6);
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.05);
}

.header-right {
  display: flex;
  align-items: center;
}

.user-profile {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
}

.user-name {
  font-size: 14px;
  margin: 0 5px;
  color: #6b5b73;
}

.custom-main {
  background: white;
  padding: 20px;
  box-shadow: inset 0 1px 3px rgba(0, 0, 0, 0.05);
}

.collapse-btn {
  color: #1e293b;
  cursor: pointer;
  font-size: 20px;
}

/* 自定义菜单样式 */
:deep(.el-menu-item) {
  font-size: 14px;
  padding: 0 20px;
  height: 48px;
  line-height: 48px;
}

:deep(.el-menu-item:hover) {
  background-color: rgba(59, 130, 246, 0.1) !important;
}

:deep(.el-menu-item.is-active) {
  background-color: rgba(59, 130, 246, 0.15) !important;
}

:deep(.el-menu-item-group__title) {
  font-size: 12px;
  padding: 8px 20px;
  color: #64748b;
  font-weight: 600;
}
</style>
