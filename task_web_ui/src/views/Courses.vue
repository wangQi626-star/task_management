<template>
  <div class="course-container">
    <div class="header">
      <el-button type="primary" @click="openAdd">录入新课表</el-button>
    </div>

    <div class="timetable-wrapper">
      <table class="course-table">
        <thead>
        <tr>
          <th>节次</th>
          <th v-for="day in weekDays" :key="day">{{ day }}</th>
        </tr>
        </thead>
        <tbody>
        <tr v-for="section in 12" :key="section">
          <td class="section-num">第{{ section }}节</td>
          <td v-for="day in weekDays" :key="day">
            <div v-if="getCourseAt(day, section)" class="course-item">
              <div class="name">{{ getCourseAt(day, section).course_name }}</div>
              <div class="loc">{{ getCourseAt(day, section).location }}</div>
              <el-button link type="danger" icon="Delete" @click="delCourse(getCourseAt(day, section).course_id)" />
            </div>
          </td>
        </tr>
        </tbody>
      </table>
    </div>

    <el-dialog v-model="visible" title="添加课程">
      <el-form :model="form" label-width="80px">
        <el-form-item label="课程名称"><el-input v-model="form.course_name" /></el-form-item>
        <el-form-item label="上课地点"><el-input v-model="form.location" /></el-form-item>
        <el-form-item label="星期">
          <el-select v-model="form.week">
            <el-option v-for="d in weekDays" :key="d" :label="d" :value="d" />
          </el-select>
        </el-form-item>
        <el-form-item label="上课节次">
          <el-input v-model="form.start_time" placeholder="如: 1" style="width: 100px" />
          至
          <el-input v-model="form.end_time" placeholder="如: 2" style="width: 100px" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue';
import request from '../utils/request';
import { ElMessage } from 'element-plus';

const weekDays = ['周一', '周二', '周三', '周四', '周五', '周六', '周日'];
const courses = ref([]);
const visible = ref(false);
const user = JSON.parse(localStorage.getItem('user') || '{}');
const form = ref({ course_name: '', location: '', week: '周一', start_time: '', end_time: '', user_id: user.user_id });

const loadData = async () => {
  const res = await request.get(`/courses/user/${user.user_id}`);
  courses.value = res.data;
};

// 核心匹配函数：检查当前格子是否有课
const getCourseAt = (day, section) => {
  return courses.value.find(c => {
    // 逻辑：星期匹配 且 节次在开始和结束之间
    return c.week === day &&
        parseInt(section) >= parseInt(c.start_time) &&
        parseInt(section) <= parseInt(c.end_time);
  });
};

const openAdd = () => {
  form.value = { course_name: '', location: '', week: '周一', start_time: '', end_time: '', user_id: user.user_id };
  visible.value = true;
};

const submit = async () => {
  await request.post('/courses/add', form.value);
  ElMessage.success('保存成功');
  visible.value = false;
  loadData();
};

const delCourse = async (id) => {
  await request.delete(`/courses/${id}`);
  loadData();
};

onMounted(loadData);
</script>

<style scoped>
.course-container { padding: 20px; }
.header { margin-bottom: 20px; display: flex; gap: 10px; }
.timetable-wrapper { margin-top: 20px; overflow-x: auto; }
.course-table { width: 100%; border-collapse: collapse; table-layout: fixed; background: #fff; }
.course-table th, .course-table td { border: 1px solid #ebeef5; padding: 10px; text-align: center; }
.section-num { background: #f5f7fa; font-weight: bold; width: 80px; }
.course-item { background: #f0f9eb; color: #67c23a; border-radius: 4px; padding: 5px; font-size: 12px; }
.name { font-weight: bold; }
</style>
