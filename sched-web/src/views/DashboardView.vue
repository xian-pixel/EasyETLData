<template>
  <div class="page">
    <div class="stat-grid">
      <div class="stat-card"
           v-for="c in cards"
           :key="c.key"
           :style="{ '--grad': c.grad, '--tint': c.tint }">
        <div class="stat-icon"><el-icon><component :is="c.icon" /></el-icon></div>
        <div class="stat-body">
          <span class="stat-label">{{ c.label }}</span>
          <strong class="stat-value">{{ c.value }}</strong>
          <span class="stat-foot">{{ c.foot }}</span>
        </div>
      </div>
    </div>

    <div class="grid-2-1">
      <div class="card">
        <div class="card-head">
          <div>
            <h3 class="card-title">最近操作</h3>
            <p class="card-desc">来自操作日志表的最近写操作审计</p>
          </div>
          <div class="action-row">
            <el-button text type="primary" @click="router.push({ name: 'log' })">查看全部</el-button>
            <el-button text @click="load">刷新</el-button>
          </div>
        </div>
        <el-table :data="logs" size="small" v-loading="loading">
          <el-table-column label="时间" width="165">
            <template #default="scope">{{ fmtTime(scope.row.createTime) }}</template>
          </el-table-column>
          <el-table-column prop="module" label="模块" width="100" />
          <el-table-column prop="action" label="动作" min-width="130" show-overflow-tooltip />
          <el-table-column prop="username" label="操作人" width="100" />
          <el-table-column label="结果" width="80" align="center">
            <template #default="scope">
              <el-tag size="small" effect="light" :type="scope.row.resultStatus === 1 ? 'success' : 'danger'">
                {{ scope.row.resultStatus === 1 ? '成功' : '失败' }}
              </el-tag>
            </template>
          </el-table-column>
          <template #empty><div class="empty-hint">暂无操作记录</div></template>
        </el-table>
      </div>

      <div class="card">
        <div class="card-head">
          <div>
            <h3 class="card-title">运行状态</h3>
            <p class="card-desc">服务与数据库实时探测</p>
          </div>
        </div>
        <div class="detail-grid" style="grid-template-columns:1fr">
          <div class="detail-item"><span class="k">服务状态</span><span class="v">{{ health.status === 'ok' ? '正常' : '未知' }}</span></div>
          <div class="detail-item"><span class="k">数据库</span><span class="v">{{ dbText }}</span></div>
          <div class="detail-item"><span class="k">当前账号</span><span class="v">{{ me.username || '-' }}</span></div>
          <div class="detail-item"><span class="k">探测时间</span><span class="v">{{ probeTime }}</span></div>
        </div>
        <div style="margin-top:18px">
          <p class="hint" style="margin-bottom:10px">常用入口</p>
          <div class="action-row">
            <el-button type="primary" plain @click="router.push({ name: 'task' })">
              <el-icon><Connection /></el-icon><span style="margin-left:4px">同步任务</span>
            </el-button>
            <el-button plain @click="router.push({ name: 'rule' })">
              <el-icon><SetUp /></el-icon><span style="margin-left:4px">规则管理</span>
            </el-button>
            <el-button plain @click="router.push({ name: 'dev' })">
              <el-icon><Cpu /></el-icon><span style="margin-left:4px">调试面板</span>
            </el-button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, inject, onMounted, ref, watch, type Ref } from 'vue'
import { useRouter } from 'vue-router'
import api from '@/api/http'
import { fmtTime } from '@/utils/format'

const router = useRouter()
const refreshKey = inject<Ref<number>>('refreshKey', ref(0))

const loading = ref(false)
const logs = ref<any[]>([])
const me = ref<any>({})
const health = ref<any>({})
const probeTime = ref('-')

const cards = ref([
  { key: 'task', label: '同步任务', value: '-', foot: '已配置任务数', icon: 'Connection', grad: 'linear-gradient(135deg,#6366f1,#4338ca)', tint: '#eef2ff' },
  { key: 'rule', label: '清洗规则', value: '-', foot: '规则总数', icon: 'SetUp', grad: 'linear-gradient(135deg,#0ea5e9,#0369a1)', tint: '#e0f2fe' },
  { key: 'file', label: '我的文件', value: '-', foot: '上传文件总数', icon: 'Folder', grad: 'linear-gradient(135deg,#10b981,#047857)', tint: '#d1fae5' },
  { key: 'log', label: '操作日志', value: '-', foot: '审计记录总数', icon: 'Document', grad: 'linear-gradient(135deg,#f59e0b,#b45309)', tint: '#fef3c7' }
])

const dbText = computed(() => {
  if (health.value?.db === 'up') return '正常'
  if (health.value?.db === 'down') return '异常'
  return '未知'
})

function totalOf(page: any): number {
  return page && page.total !== undefined && page.total !== null ? Number(page.total) || 0 : 0
}

function setCard(key: string, value: number): void {
  const target = cards.value.find((c) => c.key === key)
  if (target) target.value = String(value)
}

async function load(): Promise<void> {
  loading.value = true
  const [task, rule, file, log, user, status] = await Promise.all([
    api.get('/api/sync-task/page?pageNum=1&pageSize=1', { silent: true }).catch(() => null),
    api.get('/api/rule/page?pageNum=1&pageSize=1', { silent: true }).catch(() => null),
    api.get('/api/file/page?pageNum=1&pageSize=1', { silent: true }).catch(() => null),
    api.get('/api/oper-log/page?pageNum=1&pageSize=6', { silent: true }).catch(() => null),
    api.get('/api/user/me', { silent: true }).catch(() => null),
    api.get('/api/health', { silent: true }).catch(() => null)
  ])

  setCard('task', totalOf(task))
  setCard('rule', totalOf(rule))
  setCard('file', totalOf(file))
  logs.value = (log && log.records) || []
  setCard('log', totalOf(log))
  me.value = user || {}
  health.value = status || {}
  probeTime.value = fmtTime(new Date())
  loading.value = false
}

onMounted(load)
watch(refreshKey, load)
</script>
