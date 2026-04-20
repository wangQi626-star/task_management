<template>
  <div class="calendar-app">
    <el-card>
      <FullCalendar :options="calendarOptions" />
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import FullCalendar from '@fullcalendar/vue3'
import dayGridPlugin from '@fullcalendar/daygrid'
import timeGridPlugin from '@fullcalendar/timegrid'
import request from '../utils/request'

const events = ref([]);
const user = JSON.parse(localStorage.getItem('user') || '{}');
const currentRange = ref({ start: null, end: null });

const calendarOptions = {
  plugins: [dayGridPlugin, timeGridPlugin],
  initialView: 'dayGridMonth', // 默认月视图
  locale: 'zh-cn',
  headerToolbar: {
    left: 'prev,next today',
    center: 'title',
    right: 'dayGridMonth,timeGridWeek,timeGridDay' // 提供月、周、日视图切换
  },
  datesSet: (info) => {
    currentRange.value = { start: info.start, end: info.end };
    loadCalendarData();
  },
  events: events // 数据源
};

const loadCalendarData = async () => {
  // 闪电集成：同时抓取任务和课表
  const [taskRes, courseRes] = await Promise.all([
    request.get(`/tasks/user/${user.user_id}`),
    request.get(`/courses/user/${user.user_id}`)
  ]);

  const rangeStart = currentRange.value.start || new Date();
  const rangeEnd = currentRange.value.end || new Date();
  const taskEvents = buildTaskEvents(taskRes.data || [], rangeStart, rangeEnd);

  // 将课程转换为日历事件（简化版）
  const courseEvents = courseRes.data.map(item => ({
    title: `[课] ${item.course_name}`,
    daysOfWeek: [convertWeek(item.week)], // 这样每周都会显示
    color: '#67c23a'
  }));

  events.value = [...taskEvents, ...courseEvents];
};

const buildTaskEvents = (tasks, rangeStart, rangeEnd) => {
  const result = [];
  const startDate = new Date(rangeStart);
  const endDate = new Date(rangeEnd);

  tasks.forEach(item => {
    const repeatType = item.repeat_type || item.repeat_rule || 'once';
    if (repeatType !== 'once') {
      const cursor = new Date(startDate);
      while (cursor < endDate) {
        const dayStr = cursor.toISOString().split('T')[0];
        const nextDay = new Date(cursor);
        nextDay.setDate(nextDay.getDate() + 1);
        const nextDayStr = nextDay.toISOString().split('T')[0];
        if (shouldRenderRepeat(repeatType, cursor)) {
          result.push({
            title: `[任务] ${item.title}`,
            start: dayStr,
            end: nextDayStr,
            color: item.priority === 1 ? '#f56c6c' : '#409eff'
          });
        }
        cursor.setDate(cursor.getDate() + 1);
      }
      return;
    }

    result.push({
      title: `[任务] ${item.title}`,
      start: item.start_time,
      end: item.end_time,
      color: item.priority === 1 ? '#f56c6c' : '#409eff'
    });
  });

  return result;
};

const shouldRenderRepeat = (repeatType, dateObj) => {
  const day = dateObj.getDay();
  if (repeatType === 'daily') return true;
  if (repeatType === 'weekday') return day >= 1 && day <= 5;
  if (repeatType === 'weekend') return day === 0 || day === 6;
  if (repeatType.startsWith('weekly-')) {
    const target = parseInt(repeatType.split('-')[1], 10);
    if (Number.isNaN(target)) return false;
    const mapped = day === 0 ? 7 : day;
    return mapped === target;
  }
  return false;
};

const convertWeek = (w) => {
  const m = { '周一': 1, '周二': 2, '周三': 3, '周四': 4, '周五': 5, '周六': 6, '周日': 0 };
  return m[w];
};

onMounted(loadCalendarData);
</script>