<template>
  <div class="auth-page">
    <div class="auth-card">
      <div class="form-panel">
        <div class="panel-header">
          <h3>创建新账号 ✨</h3>
          <span>填写以下信息完成注册</span>
        </div>

        <el-form
          :model="regForm"
          :rules="rules"
          ref="regFormRef"
          label-position="top"
          class="register-form"
          autocomplete="off"
        >
          <el-form-item label="用户名" prop="username">
            <el-input
              v-model="regForm.username"
              size="large"
              prefix-icon="User"
              placeholder="请输入登录账号"
              autocomplete="off"
            />
          </el-form-item>

          <el-form-item label="密码" prop="password">
            <el-input
              v-model="regForm.password"
              type="password"
              show-password
              size="large"
              prefix-icon="Lock"
              placeholder="设置登录密码"
              autocomplete="new-password"
            />
          </el-form-item>

          <el-form-item label="确认密码" prop="confirmPassword">
            <el-input
              v-model="regForm.confirmPassword"
              type="password"
              show-password
              size="large"
              prefix-icon="Lock"
              placeholder="再次输入密码"
              autocomplete="new-password"
            />
          </el-form-item>

          <el-form-item label="昵称" prop="nickname">
            <el-input
              v-model="regForm.nickname"
              size="large"
              prefix-icon="UserFilled"
              placeholder="想让大家怎么称呼你？"
              autocomplete="off"
            />
          </el-form-item>

          <el-button
            type="primary"
            size="large"
            class="btn-block"
            @click="handleRegister"
            :loading="loading"
            >立即注册</el-button
          >
          <div class="login-link" @click="$router.push('/login')">
            已有账号？返回登录
          </div>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from "vue";
import { useRouter } from "vue-router";
import request from "../utils/request";
import { ElMessage } from "element-plus";
import { User, Lock, UserFilled } from "@element-plus/icons-vue";

const router = useRouter();
const regFormRef = ref(null);
const loading = ref(false);

const regForm = reactive({
  username: "",
  password: "",
  confirmPassword: "",
  nickname: "",
  role: "USER",
});

onMounted(() => {
  Object.assign(regForm, {
    username: "",
    password: "",
    confirmPassword: "",
    nickname: "",
    role: "USER",
  });
});

const rules = {
  username: [{ required: true, message: "请输入用户名", trigger: "blur" }],
  password: [
    { required: true, message: "请输入密码", trigger: "blur" },
    { min: 6, message: "密码不能少于6位", trigger: "blur" },
  ],
  confirmPassword: [
    { required: true, message: "请再次输入密码", trigger: "blur" },
    {
      validator: (rule, value, callback) => {
        if (value !== regForm.password)
          callback(new Error("两次输入密码不一致"));
        else callback();
      },
      trigger: "blur",
    },
  ],
};

const handleRegister = async () => {
  await regFormRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true;
      try {
        const submitData = {
          username: regForm.username,
          password: regForm.password,
          nickname: regForm.nickname,
          role: regForm.role,
        };
        await request.post("/auth/register", submitData);
        ElMessage.success("注册成功，请登录");
        localStorage.setItem("registeredUsername", regForm.username);
        router.push("/login");
      } catch (error) {
        ElMessage.error("注册失败，用户名可能已存在");
      } finally {
        loading.value = false;
      }
    }
  });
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
  width: min(420px, 95vw);
  padding: 20px 28px;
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

.form-panel {
  background: transparent;
}

.panel-header {
  margin-bottom: 16px;
  text-align: center;
}

.panel-header h3 {
  margin: 0 0 8px 0;
  color: #1e293b;
  font-size: 26px;
  font-weight: 700;
  letter-spacing: 0.5px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
}

.panel-header span {
  color: #64748b;
  font-size: 15px;
  font-weight: 500;
  display: block;
  text-align: center;
}

.register-form :deep(.el-form-item__label) {
  color: #475569;
  font-weight: 600;
  font-size: 15px;
}

.register-form :deep(.el-input__wrapper) {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  box-shadow: none;
  transition: all 0.2s ease;
}

.register-form :deep(.el-input__wrapper:hover) {
  border-color: #cbd5e1;
}

.register-form :deep(.el-input__wrapper.is-focus) {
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

.login-link {
  margin-top: 14px;
  text-align: center;
  color: #1e3a8a;
  font-size: 16px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.3s ease;
}

.login-link:hover {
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

@media (max-width: 640px) {
  .auth-card {
    padding: 28px 24px;
  }
}
</style>
