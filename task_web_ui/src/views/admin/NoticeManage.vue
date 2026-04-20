<template>
  <div class="notice-manage">
    <el-card>
      <template #header><span>发布系统公告</span></template>
      <el-form :model="form" label-width="80px">
        <el-form-item label="标题">
          <el-input v-model="form.title" placeholder="公告标题" />
        </el-form-item>
        <el-form-item label="内容">
          <el-input type="textarea" :rows="5" v-model="form.content" placeholder="公告内容" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handlePublish">确认发布</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue';
import request from '../../utils/request';
import { ElMessage } from 'element-plus';

const user = JSON.parse(localStorage.getItem('user') || '{}');
const form = ref({ title: '', content: '', admin_id: user.user_id });

const handlePublish = async () => {
  if (!form.value.title || !form.value.content) {
    return ElMessage.warning('内容不能为空');
  }
  await request.post('/admin/notices/publish', form.value);
  ElMessage.success('公告已发布');
  form.value.title = '';
  form.value.content = '';
};
</script>