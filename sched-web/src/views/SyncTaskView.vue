<template>
  <div class="page">
    <div class="card">
      <div class="toolbar">
        <div class="toolbar-left">
          <el-input v-model="keyword" placeholder="按任务编码 / 源表 / 目标表检索" clearable style="width:280px"
                    @keyup.enter="search" @clear="search">
            <template #prefix><el-icon><Search /></el-icon></template>
          </el-input>
          <el-button type="primary" @click="search">查询</el-button>
          <el-button @click="reset">重置</el-button>
        </div>
        <div class="toolbar-right">
          <el-button type="primary" @click="openCreate">
            <el-icon><Plus /></el-icon><span style="margin-left:4px">新增任务</span>
          </el-button>
          <el-button circle @click="load"><el-icon><Refresh /></el-icon></el-button>
        </div>
      </div>

      <el-table :data="list" v-loading="loading" row-key="taskId">
        <el-table-column prop="taskCode" label="任务编码" min-width="160">
          <template #default="scope"><strong>{{ scope.row.taskCode }}</strong></template>
        </el-table-column>
        <el-table-column label="同步链路" min-width="230">
          <template #default="scope">
            <span class="mono">{{ scope.row.sourceTable }}</span>
            <el-icon style="margin:0 6px;vertical-align:middle;color:#94a3b8"><Right /></el-icon>
            <span class="mono">{{ scope.row.targetTable }}</span>
          </template>
        </el-table-column>
        <el-table-column label="类型" width="110" align="center">
          <template #default="scope">
            <el-tag size="small" effect="light" :type="scope.row.syncType === 'FULL' ? 'primary' : 'warning'">
              {{ scope.row.syncType }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="batchSize" label="批次大小" width="100" align="right" />
        <el-table-column prop="shardTotal" label="分片数" width="80" align="right" />
        <el-table-column prop="blockStrategy" label="阻塞策略" width="110" />
        <el-table-column label="启用" width="80" align="center">
          <template #default="scope">
            <el-switch v-model="scope.row.enableStatus" active-value="1" inactive-value="0"
                       @change="(val: any) => onStatusChange(scope.row, val)" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="190" fixed="right">
          <template #default="scope">
            <el-button link type="primary" @click="openDetail(scope.row)">详情</el-button>
            <el-button link type="primary" @click="openEdit(scope.row)">编辑</el-button>
            <el-button link type="danger" @click="remove(scope.row)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty><div class="empty-hint">暂无同步任务，点击右上角新增</div></template>
      </el-table>

      <el-pagination v-model:current-page="pageNum" v-model:page-size="pageSize"
                     :total="total" :page-sizes="[10, 20, 50]" background
                     layout="total, sizes, prev, pager, next"
                     @current-change="load" @size-change="onSizeChange" />
    </div>

    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑同步任务' : '新增同步任务'" width="620px"
               :close-on-click-modal="false" @closed="resetForm">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="104px">
        <el-form-item label="任务编码" prop="taskCode">
          <el-input v-model="form.taskCode" :disabled="isEdit" placeholder="如 M_TAX_BILL_SYNC" />
        </el-form-item>
        <el-form-item label="源表" prop="sourceTable">
          <el-input v-model="form.sourceTable" placeholder="Oracle 源表名" />
        </el-form-item>
        <el-form-item label="目标表" prop="targetTable">
          <el-input v-model="form.targetTable" placeholder="MySQL 目标表名" />
        </el-form-item>
        <el-form-item label="同步类型" prop="syncType">
          <el-select v-model="form.syncType" style="width:100%">
            <el-option label="FULL · 全量" value="FULL" />
            <el-option label="INCREMENTAL · 增量（当前未落地）" value="INCREMENTAL" disabled />
          </el-select>
        </el-form-item>
        <el-form-item label="批次大小" prop="batchSize">
          <el-input-number v-model="form.batchSize" :min="1" :max="100000" :step="500" controls-position="right" style="width:100%" />
        </el-form-item>
        <el-form-item label="业务主键" prop="bizKey">
          <el-input v-model="form.bizKey" placeholder="多列用逗号分隔，如 bill_no,item_no" />
        </el-form-item>
        <el-form-item label="分片总数" prop="shardTotal">
          <el-input-number v-model="form.shardTotal" :min="1" :max="64" controls-position="right" style="width:100%" />
        </el-form-item>
        <el-form-item label="阻塞策略" prop="blockStrategy">
          <el-input v-model="form.blockStrategy" placeholder="默认 SERIAL" />
        </el-form-item>
      </el-form>
      <p class="hint">表名与列名只允许字母、数字、下划线，服务端会再校验一次并核对白名单。</p>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">保存</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="detailVisible" title="任务详情" size="460px">
      <div v-loading="detailLoading" class="detail-grid" style="grid-template-columns:1fr">
        <div class="detail-item"><span class="k">任务 ID</span><span class="v">{{ detail.taskId }}</span></div>
        <div class="detail-item"><span class="k">任务编码</span><span class="v">{{ detail.taskCode }}</span></div>
        <div class="detail-item"><span class="k">源表</span><span class="v">{{ detail.sourceTable }}</span></div>
        <div class="detail-item"><span class="k">目标表</span><span class="v">{{ detail.targetTable }}</span></div>
        <div class="detail-item"><span class="k">同步类型</span><span class="v">{{ detail.syncType }}</span></div>
        <div class="detail-item"><span class="k">批次大小</span><span class="v">{{ detail.batchSize }}</span></div>
        <div class="detail-item"><span class="k">业务主键</span><span class="v">{{ detail.bizKey }}</span></div>
        <div class="detail-item"><span class="k">分片总数</span><span class="v">{{ detail.shardTotal }}</span></div>
        <div class="detail-item"><span class="k">阻塞策略</span><span class="v">{{ detail.blockStrategy }}</span></div>
        <div class="detail-item"><span class="k">启用状态</span><span class="v">{{ detail.enableStatus === '1' ? '启用' : '停用' }}</span></div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { inject, onMounted, reactive, ref, watch, type Ref } from 'vue'
import { ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import api from '@/api/http'

const refreshKey = inject<Ref<number>>('refreshKey', ref(0))

const keyword = ref('')
const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(0)
const list = ref<any[]>([])
const loading = ref(false)

const dialogVisible = ref(false)
const isEdit = ref(false)
const submitting = ref(false)
const formRef = ref<FormInstance>()

const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref<any>({})

function emptyForm() {
  return {
    taskId: '',
    taskCode: '',
    sourceTable: '',
    targetTable: '',
    syncType: 'FULL',
    batchSize: 1000,
    bizKey: '',
    shardTotal: 1,
    blockStrategy: 'SERIAL'
  }
}

const form = reactive(emptyForm())

const rules: FormRules = {
  taskCode: [
    { required: true, message: '任务编码不能为空', trigger: 'blur' },
    { pattern: /^[A-Za-z0-9_]{2,64}$/, message: '仅字母、数字、下划线，长度 2-64', trigger: 'blur' }
  ],
  sourceTable: [
    { required: true, message: '源表不能为空', trigger: 'blur' },
    { pattern: /^[A-Za-z0-9_]+$/, message: '仅字母、数字、下划线', trigger: 'blur' }
  ],
  targetTable: [
    { required: true, message: '目标表不能为空', trigger: 'blur' },
    { pattern: /^[A-Za-z0-9_]+$/, message: '仅字母、数字、下划线', trigger: 'blur' }
  ],
  syncType: [{ required: true, message: '请选择同步类型', trigger: 'change' }],
  batchSize: [{ required: true, message: '批次大小不能为空', trigger: 'blur' }],
  bizKey: [
    { required: true, message: '业务主键不能为空', trigger: 'blur' },
    { max: 256, message: '最长 256 个字符', trigger: 'blur' }
  ],
  shardTotal: [{ required: true, message: '分片总数不能为空', trigger: 'blur' }],
  blockStrategy: [{ max: 64, message: '最长 64 个字符', trigger: 'blur' }]
}

async function load(): Promise<void> {
  loading.value = true
  try {
    const page = await api.get(`/api/sync-task/page?pageNum=${pageNum.value}&pageSize=${pageSize.value}`
      + `&keyword=${encodeURIComponent(keyword.value || '')}`)
    list.value = (page && page.records) || []
    total.value = Number(page && page.total) || 0
  } catch {
    list.value = []
    total.value = 0
  }
  loading.value = false
}

function search(): void {
  pageNum.value = 1
  load()
}

function reset(): void {
  keyword.value = ''
  search()
}

function onSizeChange(): void {
  pageNum.value = 1
  load()
}

function resetForm(): void {
  Object.assign(form, emptyForm())
  isEdit.value = false
  formRef.value?.clearValidate()
}

function openCreate(): void {
  resetForm()
  dialogVisible.value = true
}

async function openEdit(row: any): Promise<void> {
  const data = await api.get(`/api/sync-task/${row.taskId}`)
  resetForm()
  Object.assign(form, {
    taskId: data.taskId,
    taskCode: data.taskCode,
    sourceTable: data.sourceTable,
    targetTable: data.targetTable,
    syncType: data.syncType,
    batchSize: data.batchSize,
    bizKey: data.bizKey,
    shardTotal: data.shardTotal,
    blockStrategy: data.blockStrategy
  })
  isEdit.value = true
  dialogVisible.value = true
}

async function submit(): Promise<void> {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  const body: Record<string, any> = {
    sourceTable: form.sourceTable,
    targetTable: form.targetTable,
    syncType: form.syncType,
    batchSize: form.batchSize,
    bizKey: form.bizKey,
    shardTotal: form.shardTotal,
    blockStrategy: form.blockStrategy
  }
  try {
    if (isEdit.value) {
      await api.put(`/api/sync-task/${form.taskId}`, body)
      api.notify('任务已更新', 'success')
    } else {
      body.taskCode = form.taskCode
      await api.post('/api/sync-task', body)
      api.notify('任务已创建', 'success')
      pageNum.value = 1
    }
    dialogVisible.value = false
    load()
  } catch {
    // 错误已由请求层统一提示
  }
  submitting.value = false
}

async function onStatusChange(row: any, value: any): Promise<void> {
  const enabled = value === '1' || value === true
  try {
    await api.put(`/api/sync-task/${row.taskId}/status?enabled=${enabled}`)
    api.notify(enabled ? '任务已启用' : '任务已停用', 'success')
  } catch {
    row.enableStatus = enabled ? '0' : '1'
  }
}

async function remove(row: any): Promise<void> {
  try {
    await ElMessageBox.confirm(
      `确定删除任务「${row.taskCode}」？该操作为逻辑删除。`,
      '删除确认',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  await api.del(`/api/sync-task/${row.taskId}`)
  api.notify('任务已删除', 'success')
  if (list.value.length === 1 && pageNum.value > 1) {
    pageNum.value -= 1
  }
  load()
}

async function openDetail(row: any): Promise<void> {
  detailVisible.value = true
  detailLoading.value = true
  detail.value = {}
  try {
    detail.value = await api.get(`/api/sync-task/${row.taskId}`)
  } catch {
    detailVisible.value = false
  }
  detailLoading.value = false
}

onMounted(load)
watch(refreshKey, load)
</script>
