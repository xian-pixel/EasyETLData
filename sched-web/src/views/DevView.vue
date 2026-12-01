<template>
  <div class="page">
    <el-alert type="warning" :closable="false" show-icon
              title="以下操作会真实读取源库并写入目标库，请确认任务配置无误后再执行。" />
    <div class="grid-2-1">
      <div class="card">
        <div class="card-head">
          <div>
            <h3 class="card-title">按任务执行</h3>
            <p class="card-desc">从配置表读取任务，执行全量同步或按分片并行执行</p>
          </div>
        </div>
        <el-form label-width="88px">
          <el-form-item label="目标任务">
            <el-select v-model="taskCode" placeholder="选择任务编码" filterable style="width:100%">
              <el-option v-for="t in tasks" :key="t.taskId"
                         :label="`${t.taskCode} · ${t.sourceTable} → ${t.targetTable}`"
                         :value="t.taskCode" />
            </el-select>
          </el-form-item>
        </el-form>
        <div class="action-row">
          <el-button type="primary" :loading="running === 'config'" @click="runConfig">
            <el-icon><VideoPlay /></el-icon><span style="margin-left:4px">执行全量同步</span>
          </el-button>
          <el-button type="warning" plain :loading="running === 'shard'" @click="runShard">
            <el-icon><Cpu /></el-icon><span style="margin-left:4px">执行分片同步</span>
          </el-button>
          <el-button text @click="router.push({ name: 'task' })">去配置任务</el-button>
        </div>
        <p class="hint" style="margin-top:14px">
          分片同步会按 MOD(CRC32(分片列), 分片数) 切片并行执行，返回每片写入行数。
        </p>
      </div>

      <div class="card">
        <div class="card-head">
          <div>
            <h3 class="card-title">演示任务</h3>
            <p class="card-desc">走内置 MiniSyncRunner 的最小可用链路</p>
          </div>
        </div>
        <p class="hint" style="margin-bottom:14px">
          该入口不依赖配置表，用于快速验证 Oracle → MySQL 连通性与写入逻辑。
        </p>
        <el-button :loading="running === 'once'" @click="runOnce">
          <el-icon><VideoPlay /></el-icon><span style="margin-left:4px">执行一次演示同步</span>
        </el-button>
      </div>
    </div>

    <div class="card">
      <div class="card-head">
        <div>
          <h3 class="card-title">执行结果</h3>
          <p class="card-desc">{{ resultTitle || '尚未执行任何任务' }}</p>
        </div>
        <div class="action-row" v-if="resultText">
          <el-tag v-if="costMs !== null" type="success" effect="light">耗时 {{ costMs }} ms</el-tag>
          <el-button text @click="clearResult">清空</el-button>
        </div>
      </div>
      <pre v-if="resultText" class="json-box">{{ resultText }}</pre>
      <div v-else class="empty-hint">执行上方任一操作后，这里会展示接口返回的原始 JSON</div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { inject, onMounted, ref, watch, type Ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import api from '@/api/http'
import { pretty } from '@/utils/format'

const router = useRouter()
const refreshKey = inject<Ref<number>>('refreshKey', ref(0))

const tasks = ref<any[]>([])
const taskCode = ref('')
const running = ref('')
const resultTitle = ref('')
const resultText = ref('')
const costMs = ref<number | null>(null)

async function loadTasks(): Promise<void> {
  try {
    const page = await api.get('/api/sync-task/page?pageNum=1&pageSize=200', { silent: true })
    tasks.value = (page && page.records) || []
    if (!taskCode.value && tasks.value.length > 0) {
      taskCode.value = tasks.value[0].taskCode
    }
  } catch {
    tasks.value = []
  }
}

function confirmRun(title: string, message: string) {
  return ElMessageBox.confirm(message, title, {
    type: 'warning',
    confirmButtonText: '立即执行',
    cancelButtonText: '取消'
  })
}

async function execute(kind: string, title: string, action: () => Promise<any>): Promise<void> {
  running.value = kind
  resultTitle.value = title
  resultText.value = ''
  costMs.value = null
  const start = Date.now()
  try {
    const data = await action()
    costMs.value = Date.now() - start
    resultText.value = pretty(data)
    api.notify(`${title} 执行完成`, 'success')
  } catch (e: any) {
    costMs.value = Date.now() - start
    resultText.value = pretty({
      success: false,
      message: (e && e.message) || '执行失败，请查看服务端日志'
    })
  }
  running.value = ''
}

async function runOnce(): Promise<void> {
  try {
    await confirmRun('演示同步', '将读取内置演示表并写入目标库，确认执行？')
  } catch {
    return
  }
  execute('once', '演示任务 · run-once', () => api.get('/api/dev/run-once'))
}

async function runConfig(): Promise<void> {
  if (!taskCode.value) {
    api.notify('请先选择目标任务')
    return
  }
  try {
    await confirmRun('全量同步', `任务「${taskCode.value}」将执行全量同步，确认执行？`)
  } catch {
    return
  }
  const code = taskCode.value
  execute('config', `配置任务 · ${code}`, () => api.get(`/api/dev/run-once-config?taskCode=${encodeURIComponent(code)}`))
}

async function runShard(): Promise<void> {
  if (!taskCode.value) {
    api.notify('请先选择目标任务')
    return
  }
  try {
    await confirmRun('分片同步', `任务「${taskCode.value}」将按分片并行执行，确认执行？`)
  } catch {
    return
  }
  const code = taskCode.value
  execute('shard', `分片任务 · ${code}`, () => api.get(`/api/dev/run-shard?taskCode=${encodeURIComponent(code)}`))
}

function clearResult(): void {
  resultTitle.value = ''
  resultText.value = ''
  costMs.value = null
}

onMounted(loadTasks)
watch(refreshKey, loadTasks)
</script>
