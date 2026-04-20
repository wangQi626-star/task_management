<template>
  <div class="auth-page">
    <div class="auth-card">
      <div class="hero">
        <p class="eyebrow">Task Management ✨</p>
        <h1>欢迎回来，继续推进你的进度。</h1>
        <p class="subtitle">专注、协作、按期完成，让学习和项目都更高效。</p>
        <ul class="highlights">
          <li>实时团队协作与事务跟踪</li>
          <li>日程、笔记、公告一站式查看</li>
          <li>简洁清新设计，舒适高效</li>
        </ul>
      </div>

      <div class="form-panel">
        <div class="panel-header">
          <h3>登录账户 🌸</h3>
          <span>请使用平台账号登录</span>
        </div>

        <el-form
          :model="form"
          label-position="top"
          class="login-form"
          autocomplete="off"
        >
          <el-form-item label="账号">
            <el-input
              v-model="form.username"
              size="large"
              prefix-icon="User"
              placeholder="输入账号"
              autocomplete="off"
              @keyup.enter="handleLogin"
            />
          </el-form-item>

          <el-form-item label="密码">
            <el-input
              v-model="form.password"
              size="large"
              prefix-icon="Lock"
              type="password"
              placeholder="输入密码"
              show-password
              autocomplete="new-password"
              @keyup.enter="handleLogin"
            />
          </el-form-item>

          <el-button
            type="primary"
            size="large"
            class="btn-block"
            @click="handleLogin"
            >立即登录</el-button
          >
          <div class="register-link" @click="handleRegister">
            还没有账号？去注册
          </div>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from "vue";
import request from "../utils/request";
import { useRouter } from "vue-router";
import { ElMessage } from "element-plus";
import { User, Lock } from "@element-plus/icons-vue";

const form = ref({ username: "", password: "" });
const router = useRouter();

onMounted(() => {
  const registeredUsername = localStorage.getItem("registeredUsername");
  if (registeredUsername) {
    form.value = { username: registeredUsername, password: "" };
    localStorage.removeItem("registeredUsername");
  } else {
    form.value = { username: "", password: "" };
  }
});

const handleLogin = async () => {
  try {
    const res = await request.post("/auth/login", form.value);
    if (res.data && (res.data.code === 200 || res.data.user_id)) {
      const userData = res.data.data || res.data;
      localStorage.setItem("user", JSON.stringify(userData));
      localStorage.setItem("loginToken", `${Date.now()}-${userData.user_id || userData.userId || "u"}`);
      ElMessage.success("登录成功");
      router.push("/dashboard/home");
    } else {
      ElMessage.error(res.data.msg || "登录失败");
    }
  } catch (err) {
    console.error(err);
    ElMessage.error("网络错误或服务器未启动");
  }
};

const handleRegister = () => {
  router.push("/register");
};
</script>

<style scoped>
@import url("https://fonts.googleapis.com/css2?family=Poppins:wght@400;500;600;700&family=Noto+Sans+SC:wght@400;500;600;700&display=swap");

.auth-page {
  min-height: 100vh;
  display: grid;
  place-items: center;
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
  font-family:
    "Poppins",
    "Noto Sans SC",
    "Segoe UI",
    system-ui,
    -apple-system,
    sans-serif;
  position: relative;
  overflow: hidden;
  padding: 24px;
}

.auth-card {
  width: min(900px, 95vw);
  display: grid;
  grid-template-columns: 1.1fr 0.9fr;
  gap: 28px;
  padding: 30px;
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.5);
  backdrop-filter: blur(10px);
  border: 1px solid rgba(226, 232, 240, 0.6);
  box-shadow:
    0 4px 6px -1px rgba(0, 0, 0, 0.05),
    0 10px 15px -3px rgba(0, 0, 0, 0.03);
  color: #1e293b;
  position: relative;
  z-index: 1;
}

.hero .eyebrow {
  letter-spacing: 0.12em;
  text-transform: uppercase;
  color: #64748b;
  font-weight: 700;
  margin-bottom: 12px;
}

.hero h1 {
  font-size: clamp(28px, 4vw, 38px);
  line-height: 1.25;
  margin: 0 0 12px;
  color: #1e293b;
}

.hero .subtitle {
  color: #64748b;
  margin-bottom: 18px;
  max-width: 520px;
}

.highlights {
  list-style: none;
  padding: 0;
  margin: 0;
  display: grid;
  gap: 10px;
  color: #475569;
}

.highlights li {
  display: flex;
  align-items: center;
  gap: 8px;
}

.highlights li::before {
  content: "•";
  color: #22c55e;
  font-size: 18px;
}

.form-panel {
  background: transparent;
}

.panel-header {
  margin-bottom: 24px;
  text-align: center;
}

.panel-header h3 {
  margin: 0 0 8px 0;
  color: #1e293b;
  font-size: 26px;
  font-weight: 700;
}

.panel-header span {
  color: #64748b;
  font-size: 15px;
  font-weight: 500;
}

.login-form :deep(.el-form-item__label) {
  color: #475569;
  font-weight: 600;
  font-size: 15px;
}

.login-form :deep(.el-input__wrapper) {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  box-shadow: none;
  transition: all 0.2s ease;
}

.login-form :deep(.el-input__wrapper:hover) {
  border-color: #cbd5e1;
}

.login-form :deep(.el-input__wrapper.is-focus) {
  border-color: #3b82f6;
  box-shadow: 0 0 0 3px rgba(59, 130, 246, 0.1);
}

.btn-block {
  width: 100%;
  margin-top: 5px;
  border-radius: 14px;
  font-weight: 600;
  height: 46px;
  font-size: 16px;
}

.btn-block :deep(.el-button__inner) {
  display: flex;
  align-items: center;
  justify-content: center;
}

.register-link {
  margin-top: 14px;
  text-align: center;
  color: #1e3a8a;
  font-size: 16px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.3s ease;
}

.register-link:hover {
  font-size: 17px;
  font-weight: 600;
  color: #1e40af;
}

:deep(.el-button--primary) {
  background: #1e293b;
  border: none;
}

:deep(.el-button--primary:hover) {
  background: #334155;
  transform: translateY(-1px);
}

@media (max-width: 960px) {
  .auth-card {
    grid-template-columns: 1fr;
    padding: 28px;
  }

  .hero {
    text-align: center;
  }

  .hero .subtitle,
  .highlights {
    margin-left: auto;
    margin-right: auto;
  }
}

@media (max-width: 640px) {
  .auth-card {
    padding: 22px;
  }
}
</style>
