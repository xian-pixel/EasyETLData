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
            <el-icon><Plus /></el-icon><span class="btn-text">新增任务</span>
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
            <el-icon class="link-arrow"><Right /></el-icon>
            <span class="mono">{{ scope.row.targetTable }}</span>
          </template>
        </el-table-column>
        <el-table-column label="类型" width="110">
          <template #default="scope">
            <el-tag size="small" effect="plain">{{ scope.row.syncType }}</el-tag>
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
        <template #empty><div class="empty-hint">暂无数据</div></template>
      </el-table>

      <el-pagination v-model:current-page="pageNum" v-model:page-size="pageSize"
                     :total="total" :page-sizes="[10, 20, 50]" background
                     layout="total, sizes, prev, pager, next"
                     @current-change="load" @size-change="onSizeChange" />
    </div>

    <el-dialog v-model="dialogVisible" class="task-dialog" width="900px" top="5vh"
               :title="isEdit ? '编辑同步任务' : '新增同步任务'"
               :close-on-click-modal="false" @closed="resetForm">
      <div class="dlg-section">
        <div class="section-head">
          <h3>基本信息</h3>
        </div>
        <el-form ref="formRef" class="form-grid" :model="form" :rules="rules" label-width="92px">
          <el-form-item label="任务编码" prop="taskCode">
            <el-input v-model="form.taskCode" :disabled="isEdit" placeholder="如 M_TAX_BILL_SYNC" />
          </el-form-item>
          <el-form-item label="同步类型" prop="syncType">
            <el-select v-model="form.syncType" style="width:100%">
              <el-option label="FULL · 全量" value="FULL" />
              <el-option label="INCREMENTAL · 增量（未落地）" value="INCREMENTAL" disabled />
            </el-select>
          </el-form-item>
          <el-form-item label="源表" prop="sourceTable">
            <el-input v-model="form.sourceTable" placeholder="Oracle 源表名" />
          </el-form-item>
          <el-form-item label="目标表" prop="targetTable">
            <el-input v-model="form.targetTable" placeholder="MySQL 目标表名" />
          </el-form-item>
          <el-form-item label="业务主键" prop="bizKey" class="span-2">
            <el-input v-model="form.bizKey" placeholder="多列用逗号分隔，如 bill_no,item_no" />
          </el-form-item>
          <el-form-item label="批次大小" prop="batchSize">
            <el-input-number v-model="form.batchSize" :min="1" :max="100000" :step="500"
                             controls-position="right" style="width:100%" />
          </el-form-item>
          <el-form-item label="分片总数" prop="shardTotal">
            <el-input-number v-model="form.shardTotal" :min="1" :max="64"
                             controls-position="right" style="width:100%" />
          </el-form-item>
          <el-form-item label="阻塞策略" prop="blockStrategy">
            <el-input v-model="form.blockStrategy" placeholder="默认 SERIAL" />
          </el-form-item>
        </el-form>
      </div>

      <hr class="section-rule" />

      <div class="dlg-section">
        <RuleEditor v-model="ruleDrafts" />
      </div>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">
          {{ isEdit ? '保存修改' : '创建任务' }}
        </el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="detailVisible" title="任务详情" size="480px">
      <div v-loading="detailLoading">
        <div class="detail-grid" style="grid-template-columns:1fr">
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

        <div class="rule-group-head detail-rule-head">
          <h4>清洗规则（启用 {{ detailRules.length }} 条）</h4>
        </div>
        <div v-if="detailRules.length === 0" class="rule-tip">无启用规则</div>
        <div v-else class="detail-rule-list">
          <div v-for="r in detailRules" :key="r.ruleId" class="detail-rule-item">
            <span class="seq">{{ r.priority }}</span>
            <span class="nm">{{ r.ruleName || '未命名规则' }}</span>
            <span class="meta">{{ (r.conditions || []).length }} 条件 · {{ (r.assignments || []).length }} 动作</span>
          </div>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { inject, onMounted, reactive, ref, watch, type Ref } from 'vue'
import { ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import api from '@/api/http'
import RuleEditor from '@/components/RuleEditor.vue'
import type { RuleDraft } from '@/types/rule'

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

const ruleDrafts = ref<RuleDraft[]>([])
/** 编辑前该任务已存在的规则 ID，保存时用于识别被移除的规则 */
const originalRuleIds = ref<string[]>([])

const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref<any>({})
const detailRules = ref<any[]>([])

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
  ruleDrafts.value = []
  originalRuleIds.value = []
  formRef.value?.clearValidate()
}

function openCreate(): void {
  resetForm()
  dialogVisible.value = true
}

interface RuleVO {
  ruleId: string
  ruleName?: string
  priority?: number
  enableStatus?: string
  conditions?: any[]
  assignments?: any[]
}

function toDraft(vo: RuleVO): RuleDraft {
  return {
    ruleId: vo.ruleId,
    ruleName: vo.ruleName || '',
    priority: vo.priority ?? 0,
    enableStatus: vo.enableStatus || '1',
    conditions: (vo.conditions || []).map((c: any) => ({
      areaNum: c.areaNum,
      propertyName: c.propertyName,
      operator: c.operator,
      value: c.value,
      valueType: c.valueType,
      sortNo: c.sortNo
    })),
    assignments: (vo.assignments || []).map((a: any) => ({
      targetColumn: a.targetColumn,
      valueType: a.valueType,
      value: a.value,
      sortNo: a.sortNo,
      enableStatus: a.enableStatus
    }))
  }
}

/** 拉取任务下全部规则（含停用），逐条补全条件与动作 */
async function loadRuleDrafts(taskId: string): Promise<void> {
  ruleDrafts.value = []
  originalRuleIds.value = []
  const page = await api
    .get(`/api/rule/page?pageNum=1&pageSize=200&taskId=${encodeURIComponent(taskId)}`, { silent: true })
    .catch(() => null)
  const heads: RuleVO[] = (page && page.records) || []
  const details = await Promise.all(
    heads.map((h) => api.get(`/api/rule/${h.ruleId}`, { silent: true }).catch(() => null))
  )
  ruleDrafts.value = details.filter(Boolean).map((vo) => toDraft(vo as RuleVO))
  originalRuleIds.value = heads.map((h) => h.ruleId)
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
  await loadRuleDrafts(row.taskId)
  dialogVisible.value = true
}

function validateRules(): boolean {
  for (let i = 0; i < ruleDrafts.value.length; i += 1) {
    const rule = ruleDrafts.value[i]
    if (!rule.ruleName || !rule.ruleName.trim()) {
      api.notify(`第 ${i + 1} 条规则缺少名称`)
      return false
    }
    for (let j = 0; j < rule.conditions.length; j += 1) {
      const c = rule.conditions[j]
      if (!c.propertyName || !c.propertyName.trim() || !c.operator || !c.valueType) {
        api.notify(`第 ${i + 1} 条规则的第 ${j + 1} 个条件缺少字段名 / 比较符 / 值类型`)
        return false
      }
    }
    for (let k = 0; k < rule.assignments.length; k += 1) {
      const a = rule.assignments[k]
      if (!a.targetColumn || !a.targetColumn.trim() || !a.valueType) {
        api.notify(`第 ${i + 1} 条规则的第 ${k + 1} 个动作缺少目标列 / 值类型`)
        return false
      }
    }
  }
  return true
}

/** 先保存任务头拿到 taskId，再逐条落库规则，最后删除被移除的旧规则 */
async function persistRules(taskId: string): Promise<void> {
  const keepIds: string[] = []
  for (const rule of ruleDrafts.value) {
    const body = {
      ruleName: rule.ruleName.trim(),
      priority: rule.priority,
      enableStatus: rule.enableStatus,
      conditions: rule.conditions,
      assignments: rule.assignments
    }
    if (rule.ruleId) {
      await api.put(`/api/rule/${rule.ruleId}`, body)
      keepIds.push(rule.ruleId)
    } else {
      const newId = await api.post<string>('/api/rule', { taskId, ...body })
      if (newId) {
        rule.ruleId = newId
        keepIds.push(newId)
      }
    }
  }
  const removed = originalRuleIds.value.filter((id) => !keepIds.includes(id))
  for (const id of removed) {
    await api.del(`/api/rule/${id}`)
  }
  originalRuleIds.value = keepIds
}

async function submit(): Promise<void> {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid || !validateRules()) return

  submitting.value = true
  let taskSaved = false
  try {
    let taskId = form.taskId
    const taskBody = {
      sourceTable: form.sourceTable,
      targetTable: form.targetTable,
      syncType: form.syncType,
      batchSize: form.batchSize,
      bizKey: form.bizKey,
      shardTotal: form.shardTotal,
      blockStrategy: form.blockStrategy
    }
    if (isEdit.value) {
      await api.put(`/api/sync-task/${taskId}`, taskBody)
    } else {
      const created = await api.post<string>('/api/sync-task', { ...taskBody, taskCode: form.taskCode })
      taskId = created || ''
      if (!taskId) throw new Error('任务创建失败：服务端未返回 taskId')
    }
    taskSaved = true

    await persistRules(taskId)

    api.notify(isEdit.value ? '任务与规则已更新' : '任务与规则已创建', 'success')
    if (!isEdit.value) pageNum.value = 1
    dialogVisible.value = false
    load()
  } catch {
    if (taskSaved) {
      api.notify('任务已保存，但规则保存失败，请重新编辑补齐', 'warning')
    }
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
      `确定删除任务「${row.taskCode}」？该操作为逻辑删除，其下的清洗规则将不再生效。`,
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
  detailRules.value = []
  const [task, ruleList] = await Promise.all([
    api.get(`/api/sync-task/${row.taskId}`).catch(() => null),
    api.get(`/api/rule/by-task/${row.taskId}`, { silent: true }).catch(() => null)
  ])
  detail.value = task || {}
  detailRules.value = ruleList || []
  detailLoading.value = false
}

onMounted(load)
watch(refreshKey, load)
</script>
