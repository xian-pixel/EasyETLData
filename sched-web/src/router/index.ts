import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import DefaultLayout from '@/layouts/DefaultLayout.vue'

export interface RouteMeta {
  title: string
  desc: string
  icon: string
  group: string
}

export const menuRoutes: (RouteRecordRaw & { meta: RouteMeta })[] = [
  {
    path: 'dashboard',
    name: 'dashboard',
    component: () => import('@/views/DashboardView.vue'),
    meta: { title: '仪表盘', desc: '平台运行概览与最近动态', icon: 'Odometer', group: '概览' }
  },
  {
    path: 'task',
    name: 'task',
    component: () => import('@/views/SyncTaskView.vue'),
    meta: { title: '同步任务', desc: '维护源表到目标表的同步配置', icon: 'Connection', group: '数据同步' }
  },
  {
    path: 'rule',
    name: 'rule',
    component: () => import('@/views/RuleView.vue'),
    meta: { title: '规则管理', desc: '配置字段清洗与赋值规则', icon: 'SetUp', group: '数据同步' }
  },
  {
    path: 'dev',
    name: 'dev',
    component: () => import('@/views/DevView.vue'),
    meta: { title: '调试面板', desc: '手动触发一次同步或分片执行', icon: 'Cpu', group: '数据同步' }
  },
  {
    path: 'profile',
    name: 'profile',
    component: () => import('@/views/ProfileView.vue'),
    meta: { title: '个人中心', desc: '维护账号资料与登录密码', icon: 'User', group: '系统' }
  },
  {
    path: 'file',
    name: 'file',
    component: () => import('@/views/FileView.vue'),
    meta: { title: '文件中心', desc: '上传、预览与下载个人文件', icon: 'Folder', group: '系统' }
  },
  {
    path: 'log',
    name: 'log',
    component: () => import('@/views/OperLogView.vue'),
    meta: { title: '操作日志', desc: '查看关键写操作的审计记录', icon: 'Document', group: '系统' }
  }
]

const routes: RouteRecordRaw[] = [
  {
    path: '/',
    component: DefaultLayout,
    redirect: '/dashboard',
    children: [
      ...menuRoutes,
      { path: ':pathMatch(.*)*', redirect: '/dashboard' }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

router.afterEach((to) => {
  const title = (to.meta as RouteMeta | undefined)?.title
  document.title = title ? `${title} · 调度平台` : '调度平台 · 数据集成控制台'
})

export default router
