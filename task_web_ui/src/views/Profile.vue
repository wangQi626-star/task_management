<template>
  <div class="profile-container">
    <el-card class="profile-card">
      <template #header>
        <div class="card-header"><span>个人资料管理</span></div>
      </template>

      <div class="avatar-section">
        <el-upload
          class="avatar-uploader"
          :action="uploadUrl"
          :auto-upload="true"
          :on-success="handleAvatarSuccess"
          :show-file-list="false"
        >
          <img v-if="userForm.avatar" :src="avatarUrl" class="avatar" />
          <el-icon v-else class="avatar-uploader-icon"><Plus /></el-icon>
        </el-upload>
        <p class="tip">点击头像更换 (支持JPG/PNG, 不超过2MB)</p>
      </div>

      <el-form
        :model="userForm"
        label-width="100px"
        style="max-width: 460px; margin: 0 auto"
      >
        <el-form-item label="用户名">
          <el-input v-model="userForm.username" disabled />
        </el-form-item>
        <el-form-item label="我的昵称">
          <el-input v-model="userForm.nickname" />
        </el-form-item>
        <el-form-item label="隐私级别">
          <el-select v-model="userForm.privacy_level" style="width: 100%">
            <el-option :value="0" label="公开（大家能看到我的笔记）" />
            <el-option :value="1" label="私密（仅自己可见）" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="saveProfile">保存修改</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from "vue";
import { Plus } from "@element-plus/icons-vue";
import request from "../utils/request";
import { ElMessage } from "element-plus";

const userForm = ref({
  user_id: null,
  username: "",
  nickname: "",
  avatar: "",
  privacy_level: 0,
});

const uploadUrl = computed(() => {
  return `http://localhost:8080/api/user/profile/avatar/${userForm.value.user_id}`;
});

const avatarUrl = computed(() => {
  if (!userForm.value.avatar) return "";
  return `http://localhost:8080/uploads/${userForm.value.avatar}`;
});

const loadUserInfo = () => {
  const user = JSON.parse(localStorage.getItem("user") || "{}");
  userForm.value = { ...user };
};

const handleAvatarSuccess = (res) => {
  userForm.value.avatar = res; // 拿到后端返回的文件名
  // 立即更新 localStorage 中的用户信息
  const userJson = localStorage.getItem("user");
  if (userJson) {
    const user = JSON.parse(userJson);
    user.avatar = res;
    localStorage.setItem("user", JSON.stringify(user));
    // 触发自定义事件，通知 Layout 组件更新
    window.dispatchEvent(new CustomEvent("userUpdated"));
  }
  ElMessage.success("头像上传成功");
};

const saveProfile = async () => {
  const res = await request.put("/user/profile/update", userForm.value);
  // 1. 重要：将后端返回的带有新头像信息的 User 对象存入 localStorage
  localStorage.setItem("user", JSON.stringify(res.data));
  ElMessage.success("资料更新成功");
  // 触发自定义事件，通知 Layout 组件更新
  window.dispatchEvent(new CustomEvent("userUpdated"));
};

onMounted(loadUserInfo);
</script>

<style scoped>
.profile-container {
  padding: 20px;
  display: flex;
  justify-content: center;
}
.profile-card {
  width: 600px;
}
.avatar-section {
  text-align: center;
  margin-bottom: 30px;
}
.avatar-uploader {
  width: 100px;
  height: 100px;
  border: 1px dashed #d9d9d9;
  border-radius: 50%;
  cursor: pointer;
  position: relative;
  overflow: hidden;
  margin: 0 auto;
}
.avatar {
  width: 100px;
  height: 100px;
  border-radius: 50%;
  object-fit: cover;
}
.avatar-uploader-icon {
  font-size: 28px;
  color: #8c939d;
  line-height: 100px;
}
.tip {
  font-size: 12px;
  color: #999;
  margin-top: 10px;
}
</style>
