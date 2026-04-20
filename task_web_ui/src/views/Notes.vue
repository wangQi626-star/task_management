<template>
  <div class="notes-container">
    <div style="margin-bottom: 20px; display: flex; gap: 10px;">
      <el-button type="primary" @click="openAdd">发布新笔记</el-button>
      <el-radio-group v-model="filterType" @change="loadNotes">
        <el-radio-button label="my">我的笔记</el-radio-button>
        <el-radio-button label="public">公共笔记</el-radio-button>
      </el-radio-group>
    </div>

    <el-table :data="noteList" border stripe v-loading="loading">
      <el-table-column prop="title" label="标题" />
      <el-table-column prop="content" label="内容" show-overflow-tooltip />
      <el-table-column label="发布人" width="120">
        <template #default="scope">
          {{ scope.row.user ? scope.row.user.nickname : '未知' }}
        </template>
      </el-table-column>
      <el-table-column prop="create_time" label="发布时间" width="160" />
      <el-table-column label="操作" width="200">
        <template #default="scope">
          <el-button v-if="scope.row.user_id === currentUser.user_id" size="small" type="primary" link @click="editNote(scope.row)">编辑</el-button>
          <el-button v-if="scope.row.user_id === currentUser.user_id" size="small" type="danger" link @click="deleteNote(scope.row.id)">删除</el-button>

          <el-button v-if="scope.row.user_id !== currentUser.user_id && scope.row.privacy_level === 0"
                     size="small" type="warning" link @click="openReportDialog(scope.row)">举报</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑笔记' : '发布新笔记'" width="500px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="标题"><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="内容"><el-input type="textarea" v-model="form.content" :rows="4" /></el-form-item>
        <el-form-item label="隐私">
          <el-radio-group v-model="form.privacy_level">
            <el-radio-button :value="0">公开</el-radio-button>
            <el-radio-button :value="1">私密</el-radio-button>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSave">确认</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="reportDialogVisible" title="举报笔记" width="400px">
      <el-form :model="reportForm" label-width="80px">
        <el-form-item label="笔记标题">
          <el-input v-model="reportedNote.title" disabled />
        </el-form-item>
        <el-form-item label="举报原因">
          <el-input type="textarea" v-model="reportForm.reason" :rows="3" placeholder="请填写具体原因" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reportDialogVisible = false">取消</el-button>
        <el-button type="danger" @click="submitReport">确认举报</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue';
import request from '../utils/request';
import { ElMessage, ElMessageBox } from 'element-plus';

const noteList = ref([]);
const loading = ref(false);
const dialogVisible = ref(false);
const form = ref({});
const currentUser = JSON.parse(localStorage.getItem('user') || '{}');
const filterType = ref('my'); // my:我的笔记, public:公共笔记

// 举报相关
const reportDialogVisible = ref(false);
const reportedNote = ref({}); // 存放当前被举报的笔记信息
const reportForm = ref({
  reporter_id: currentUser.user_id,
  note_id: null,
  reason: ''
});

const loadNotes = async () => {
  loading.value = true;
  try {
    let res;
    if (filterType.value === 'my') {
      res = await request.get(`/notes/user/${currentUser.user_id}`);
    } else {
      res = await request.get('/notes/all'); // 获取所有笔记，包括公开和私密
      // 过滤掉私密笔记，只显示公开笔记（包括自己的）
      res.data = res.data.filter(note => note.privacy_level === 0);
    }
    noteList.value = res.data;
  } catch (e) {
    ElMessage.error('加载笔记失败');
  } finally {
    loading.value = false;
  }
};

const openAdd = () => {
  form.value = { title: '', content: '', privacy_level: 0, user_id: currentUser.user_id };
  dialogVisible.value = true;
};

const editNote = (row) => {
  form.value = { ...row };
  dialogVisible.value = true;
};

const handleSave = async () => {
  try {
    if (form.value.id) {
      // 如果是编辑，使用之前定义的 save 接口或专门的 update 接口
      await request.post('/notes/save', form.value);
    } else {
      // 如果是新增，确保这里是 /add
      await request.post('/notes/add', form.value);
    }
    ElMessage.success('保存成功');
    dialogVisible.value = false;
    loadNotes();
  } catch (e) {
    console.error(e);
    ElMessage.error('保存失败，请检查网络或后端接口');
  }
};

const deleteNote = async (id) => {
  ElMessageBox.confirm('确认删除这条笔记吗？', '提示', { type: 'warning' }).then(async () => {
    await request.delete(`/notes/${id}`);
    ElMessage.success('删除成功');
    loadNotes();
  }).catch(() => {});
};

// 举报相关方法
const openReportDialog = (note) => {
  reportedNote.value = note;
  reportForm.value.note_id = note.id;
  reportForm.value.reason = ''; // 清空上次的举报理由
  reportDialogVisible.value = true;
};

const submitReport = async () => {
  if (!reportForm.value.reason) {
    ElMessage.warning('请填写举报原因');
    return;
  }
  try {
    await request.post('/notes/report', reportForm.value);
    ElMessage.success('举报成功，感谢您的监督！');
    reportDialogVisible.value = false;
  } catch (e) {
    ElMessage.error('举报失败');
  }
};

onMounted(loadNotes);
</script>

<style scoped>
.notes-container { padding: 20px; }
</style>