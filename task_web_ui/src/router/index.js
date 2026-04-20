import { createRouter, createWebHistory } from 'vue-router';

const routes = [
    { path: '/login', component: () => import('../views/Login.vue') },
    { path: '/register', component: () => import('../views/Register.vue') },
    {
        path: '/dashboard',
        component: () => import('../views/Layout.vue'),
        children: [
            // 修改后的首页逻辑：建议在 Home.vue 中根据角色判断显示统计图还是任务列表
            {
                path: 'home',
                component: () => import('../views/Home.vue'),
                meta: { title: '首页看板' }
            },

            // USER 路由
            { path: 'tasks', component: () => import('../views/Tasks.vue'), meta: { title: '事务管理' } },
            { path: 'courses', component: () => import('../views/Courses.vue'), meta: { title: '我的课表' } },
            { path: 'notes', component: () => import('../views/Notes.vue'), meta: { title: '笔记管理' } },
            { path: 'teams', component: () => import('../views/Teams.vue'), meta: { title: '团队管理' } },
            { path: 'events', component: () => import('../views/Events.vue'), meta: { title: '团队活动' } },

            // --- ADMIN 路由 ---
            {
                path: 'admin/users',
                component: () => import('../views/admin/AdminManager.vue'),
                props: { tab: 'users' },
                meta: { title: '用户账户管理' }
            },
            {
                path: 'admin/reports',
                component: () => import('../views/admin/SafetyReports.vue'),
                meta: { title: '内容安全监控' }
            },
            {
                path: 'admin/teams',
                component: () => import('../views/admin/AdminManager.vue'),
                props: { tab: 'teams' },
                meta: { title: '团队组织管理' }
            },
            {
                path: 'admin/challenges',
                component: () => import('../views/admin/AdminManager.vue'),
                props: { tab: 'challenge' },
                meta: { title: '标签与挑战管理' }
            },
            {
                path: 'admin/notices',
                component: () => import('../views/admin/NoticeManage.vue'),
                meta: { title: '公告管理' }
            },

            // --- TEAM_LEADER 路由 ---
            // 成员审批（已整合正式成员管理）
            {
                path: 'leader/members',
                component: () => import('../views/leader/MemberManage.vue'),
                meta: { title: '团队成员管理' }
            },

            {
                path: 'leader/events',
                component: () => import('../views/leader/EventManage.vue'),
                meta: { title: '团队活动管理' }
            },
            {
                path: 'leader/challenges',
                component: () => import('../views/leader/Challenges.vue'),
                meta: { title: '挑战管理' }
            },
            {
                path: 'leader/notices',
                component: () => import('../views/leader/LeaderNotices.vue'),
                meta: { title: '团队公告' }
            },
            {
                path: 'leader/board',
                component: () => import('../views/leader/EventBoard.vue'),
                meta: { title: '活动看板' }
            },

            {
                path: 'profile',
                name: 'Profile',
                component: () => import('../views/Profile.vue'),
                meta: { title: '个人中心' }
            }

        ]
    },
    { path: '/', redirect: '/login' }
];

const router = createRouter({
    history: createWebHistory(),
    routes
});

// 路由守卫：增加简单的角色权限简单校验（可选增强）
router.beforeEach((to, from, next) => {
    const userJson = localStorage.getItem('user');
    const user = userJson ? JSON.parse(userJson) : null;

    // 1. 未登录跳转
    if (!user && to.path !== '/login' && to.path !== '/register') {
        next('/login');
    }
    // 2. 权限校验（防止普通用户通过 URL 进入 admin 页面）
    else if (to.path.includes('/admin/') && user?.role !== 'ADMIN') {
        next('/dashboard/home');
    }
    else {
        next();
    }
});

export default router;