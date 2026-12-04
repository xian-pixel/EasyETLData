<template>
  <div class="layout">
    <aside class="sidebar">
      <div class="brand">
        <div class="brand-mark">S</div>
        <div class="brand-text">
          <strong>调度平台</strong>
        </div>
      </div>

      <nav class="nav">
        <div class="nav-group" v-for="group in menuGroups" :key="group.title">
          <p class="nav-title">{{ group.title }}</p>
          <button v-for="item in group.items"
                  :key="item.name"
                  type="button"
                  class="nav-item"
                  :class="{ active: route.name === item.name }"
                  @click="go(String(item.name))">
            <el-icon><component :is="item.meta.icon" /></el-icon>
            <span>{{ item.meta.title }}</span>
          </button>
        </div>
      </nav>

      <div class="side-foot">
        <span class="status-dot" :class="dbStatus"></span>
        <span>数据库 {{ dbText }}</span>
      </div>
    </aside>

    <div class="main">
      <header class="topbar">
        <div class="crumb">
          <span>{{ currentMeta.group }}</span>
          <span class="sep">/</span>
          <strong>{{ currentMeta.title }}</strong>
        </div>
        <div class="topbar-right">
          <button type="button" class="icon-btn" title="刷新" @click="refresh">
            <el-icon><Refresh /></el-icon>
          </button>
          <div class="user-chip" @click="go('profile')">
            <el-avatar :size="28" :src="avatarUrl">{{ initials }}</el-avatar>
            <div class="user-meta">
              <strong>{{ me.nickname || me.username || '未识别身份' }}</strong>
              <span>{{ me.deptName || '本地调试身份' }}</span>
            </div>
          </div>
        </div>
      </header>

      <main class="content">
        <router-view />
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, provide, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import api from '@/api/http'
import { menuRoutes, type RouteMeta } from '@/router'

interface MenuItem {
  name: string
  meta: RouteMeta
}

interface MenuGroup {
  title: string
  items: MenuItem[]
}

const route = useRoute()
const router = useRouter()

const refreshKey = ref(0)
const me = ref<Record<string, any>>({})
const dbStatus = ref<'up' | 'down' | 'unknown'>('unknown')
let healthTimer: number | undefined

/** 按 meta.group 聚合菜单，顺序与路由声明一致 */
const menuGroups = computed<MenuGroup[]>(() => {
  const groups: MenuGroup[] = []
  menuRoutes.forEach((item) => {
    const meta = item.meta as RouteMeta
    let group = groups.find((g) => g.title === meta.group)
    if (!group) {
      group = { title: meta.group, items: [] }
      groups.push(group)
    }
    group.items.push({ name: String(item.name), meta })
  })
  return groups
})

const currentMeta = computed<RouteMeta>(() => {
  const matched = menuRoutes.find((item) => item.name === route.name)
  return (matched?.meta as RouteMeta) || { title: '调度平台', desc: '数据集成控制台', icon: 'Odometer', group: '概览' }
})

const dbText = computed(() => {
  if (dbStatus.value === 'up') return '正常'
  if (dbStatus.value === 'down') return '异常'
  return '探测中'
})

const avatarUrl = computed(() => {
  const id = me.value?.avatarFileId
  return id ? `/api/file/${id}/preview` : ''
})

const initials = computed(() => {
  const name = me.value?.nickname || me.value?.username || 'U'
  return String(name).charAt(0).toUpperCase()
})

function go(name: string): void {
  if (route.name !== name) {
    router.push({ name })
  }
}

function refresh(): void {
  refreshKey.value += 1
  api.notify('已刷新', 'success')
}

async function loadMe(): Promise<void> {
  try {
    me.value = (await api.get('/api/user/me')) || {}
  } catch {
    me.value = {}
  }
}

async function loadHealth(): Promise<void> {
  try {
    const data = await api.get('/api/health', { silent: true })
    dbStatus.value = data && data.db === 'up' ? 'up' : 'down'
  } catch {
    dbStatus.value = 'down'
  }
}

// 视图通过 inject('refreshKey') 监听刷新，通过 inject('reloadMe') 通知顶栏同步身份
provide('refreshKey', refreshKey)
provide('reloadMe', loadMe)

onMounted(() => {
  loadMe()
  loadHealth()
  healthTimer = window.setInterval(loadHealth, 60_000)
})

onBeforeUnmount(() => {
  if (healthTimer) {
    window.clearInterval(healthTimer)
  }
})
</script>
