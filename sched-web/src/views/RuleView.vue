<template>
  <div class="page">
    <div class="card">
      <div class="toolbar">
        <div class="toolbar-left">
          <el-input v-model="keyword" placeholder="按规则名称检索" clearable style="width:220px"
                    @keyup.enter="search" @clear="search">
            <template #prefix><el-icon><Search /></el-icon></template>
          </el-input>
          <el-select v-model="filterTaskId" placeholder="全部任务" clearable style="width:210px" @change="search">
            <el-option v-for="t in tasks" :key="t.taskId" :label="t.taskCode" :value="t.taskId" />
          </el-select>
          <el-button type="primary" @click="search">查询</el-button>
          <el-button @click="reset">重置</el-button>
        </div>
        <div class="toolbar-right">
          <el-button type="primary" @click="openCreate">
            <el-icon><Plus /></el-icon><span style="margin-left:4px">新增规则</span>
          </el-button>
          <el-button circle @click="load"><el-icon><Refresh /></el-icon></el-button>
        </div>
      </div>

      <el-table :data="list" v-loading="loading" row-key="ruleId">
        <el-table-column prop="ruleName" label="规则名称" min-width="180">
          <template #default="scope">
            <strong>{{ scope.row.ruleName || '未命名规则' }}</strong>
          </template>
        </el-table-column>
        <el-table-column label="所属任务" min-width="170">
          <template #default="scope">{{ taskLabel(scope.row.taskId) }}</template>
        </el-table-column>
        <el-table-column prop="priority" label="优先级" width="90" align="right" />
        <el-table-column label="启用" width="80" align="center">
          <template #default="scope">
            <el-switch v-model="scope.row.enableStatus" active-value="1" inactive-value="0"
                       @change="(val: any) => onStatusChange(scope.row, val)" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="scope">
            <el-button link type="primary" @click="openDetail(scope.row)">详情</el-button>
            <el-button link type="primary" @click="openEdit(scope.row)">编辑</el-button>
            <el-button link type="danger" @click="remove(scope.row)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty><div class="empty-hint">暂无规则配置</div></template>
      </el-table>

      <el-pagination v-model:current-page="pageNum" v-model:page-size="pageSize"
                     :total="total" :page-sizes="[10, 20, 50]" background
                     layout="total, sizes, prev, pager, next"
                     @current-change="load" @size-change="onSizeChange" />
    </div>

    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑规则' : '新增规则'" width="920px"
               :close-on-click-modal="false" top="6vh" @closed="resetForm">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="92px">
        <el-form-item label="所属任务" prop="taskId">
          <el-select v-model="form.taskId" placeholder="选择同步任务" style="width:100%" :disabled="isEdit">
            <el-option v-for="t in tasks" :key="t.taskId"
                       :label="`${t.taskCode} · ${t.sourceTable} → ${t.targetTable}`" :value="t.taskId" />
          </el-select>
        </el-form-item>
        <el-form-item label="规则名称" prop="ruleName">
          <el-input v-model="form.ruleName" placeholder="如 税额回填规则" />
        </el-form-item>
        <el-form-item label="优先级" prop="priority">
          <el-input-number v-model="form.priority" :min="0" :max="9999" controls-position="right" style="width:180px" />
          <span class="hint" style="margin-left:12px">数值越小越先执行</span>
        </el-form-item>
        <el-form-item label="启用状态" prop="enableStatus">
          <el-radio-group v-model="form.enableStatus">
            <el-radio-button value="1">启用</el-radio-button>
            <el-radio-button value="0">停用</el-radio-button>
          </el-radio-group>
        </el-form-item>
      </el-form>

      <div class="sub-table-head">
        <h4>条件（同组 AND，不同组 OR）</h4>
        <el-button size="small" type="primary" plain @click="addCondition">
          <el-icon><Plus /></el-icon><span style="margin-left:3px">添加条件</span>
        </el-button>
      </div>
      <el-table :data="form.conditions" size="small" border>
        <el-table-column label="组号" width="100">
          <template #default="scope">
            <el-input-number v-model="scope.row.areaNum" :min="1" :max="99" size="small" controls-position="right" style="width:100%" />
          </template>
        </el-table-column>
        <el-table-column label="字段名" min-width="130">
          <template #default="scope"><el-input v-model="scope.row.propertyName" size="small" placeholder="taxAmount" /></template>
        </el-table-column>
        <el-table-column label="比较符" width="100">
          <template #default="scope">
            <el-select v-model="scope.row.operator" size="small" style="width:100%">
              <el-option v-for="op in operators" :key="op" :label="op" :value="op" />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column label="比较值" min-width="140">
          <template #default="scope"><el-input v-model="scope.row.value" size="small" placeholder="值或列名" /></template>
        </el-table-column>
        <el-table-column label="值类型" width="106">
          <template #default="scope">
            <el-select v-model="scope.row.valueType" size="small" style="width:100%">
              <el-option label="TEXT" value="TEXT" />
              <el-option label="COLUMN" value="COLUMN" />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column label="顺序" width="100">
          <template #default="scope">
            <el-input-number v-model="scope.row.sortNo" :min="0" size="small" controls-position="right" style="width:100%" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="70" align="center">
          <template #default="scope">
            <el-button link type="danger" @click="form.conditions.splice(scope.$index, 1)">
              <el-icon><Delete /></el-icon>
            </el-button>
          </template>
        </el-table-column>
        <template #empty><div class="empty-hint" style="padding:14px 0">无条件表示命中所有数据</div></template>
      </el-table>

      <div class="sub-table-head">
        <h4>动作（按顺序给目标列赋值）</h4>
        <el-button size="small" type="primary" plain @click="addAssignment">
          <el-icon><Plus /></el-icon><span style="margin-left:3px">添加动作</span>
        </el-button>
      </div>
      <el-table :data="form.assignments" size="small" border>
        <el-table-column label="目标列" min-width="140">
          <template #default="scope"><el-input v-model="scope.row.targetColumn" size="small" placeholder="tax_amount" /></template>
        </el-table-column>
        <el-table-column label="值类型" width="106">
          <template #default="scope">
            <el-select v-model="scope.row.valueType" size="small" style="width:100%">
              <el-option label="EXPR" value="EXPR" />
              <el-option label="TEXT" value="TEXT" />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column label="表达式 / 常量" min-width="180">
          <template #default="scope"><el-input v-model="scope.row.value" size="small" placeholder="减(amount, taxAmount)" /></template>
        </el-table-column>
        <el-table-column label="顺序" width="100">
          <template #default="scope">
            <el-input-number v-model="scope.row.sortNo" :min="0" size="small" controls-position="right" style="width:100%" />
          </template>
        </el-table-column>
        <el-table-column label="启用" width="80" align="center">
          <template #default="scope">
            <el-select v-model="scope.row.enableStatus" size="small" style="width:100%">
              <el-option label="是" value="1" />
              <el-option label="否" value="0" />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="70" align="center">
          <template #default="scope">
            <el-button link type="danger" @click="form.assignments.splice(scope.$index, 1)">
              <el-icon><Delete /></el-icon>
            </el-button>
          </template>
        </el-table-column>
        <template #empty><div class="empty-hint" style="padding:14px 0">无动作表示命中后不修改字段</div></template>
      </el-table>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">保存</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="detailVisible" title="规则详情" size="560px">
      <div v-loading="detailLoading">
        <div class="detail-grid" style="grid-template-columns:1fr">
          <div class="detail-item"><span class="k">规则名称</span><span class="v">{{ detail.ruleName || '-' }}</span></div>
          <div class="detail-item"><span class="k">所属任务</span><span class="v">{{ taskLabel(detail.taskId) }}</span></div>
          <div class="detail-item"><span class="k">优先级</span><span class="v">{{ detail.priority }}</span></div>
          <div class="detail-item"><span class="k">启用状态</span><span class="v">{{ detail.enableStatus === '1' ? '启用' : '停用' }}</span></div>
        </div>
        <div class="sub-table-head"><h4>条件</h4></div>
        <el-table :data="detail.conditions || []" size="small" border>
          <el-table-column prop="areaNum" label="组号" width="70" />
          <el-table-column prop="propertyName" label="字段" min-width="110" />
          <el-table-column prop="operator" label="比较符" width="80" />
          <el-table-column prop="value" label="比较值" min-width="110" show-overflow-tooltip />
          <el-table-column prop="valueType" label="类型" width="80" />
          <template #empty><div class="empty-hint" style="padding:12px 0">无条件（命中所有数据）</div></template>
        </el-table>
        <div class="sub-table-head"><h4>动作</h4></div>
        <el-table :data="detail.assignments || []" size="small" border>
          <el-table-column prop="targetColumn" label="目标列" min-width="110" />
          <el-table-column prop="valueType" label="类型" width="80" />
          <el-table-column prop="value" label="表达式/常量" min-width="130" show-overflow-tooltip />
          <el-table-column prop="sortNo" label="顺序" width="70" />
          <template #empty><div class="empty-hint" style="padding:12px 0">无动作（命中后不改字段）</div></template>
        </el-table>
      </div>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { inject, onMounted, reactive, ref, watch, type Ref } from 'vue'
import { ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import api from '@/api/http'

const refreshKey = inject<Ref<number>>('refreshKey', ref(0))

const OPERATORS = ['=', '!=', '>', '>=', '<', '<=', 'like']

const keyword = ref('')
const filterTaskId = ref('')
const tasks = ref<any[]>([])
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
    ruleId: '',
    taskId: '',
    ruleName: '',
    priority: 0,
    enableStatus: '1',
    conditions: [] as any[],
    assignments: [] as any[]
  }
}

const form = reactive(emptyForm())

const rules: FormRules = {
  taskId: [{ required: true, message: '请选择所属任务', trigger: 'change' }],
  ruleName: [{ max: 128, message: '最长 128 个字符', trigger: 'blur' }],
  priority: [{ required: true, message: '优先级不能为空', trigger: 'blur' }],
  enableStatus: [{ required: true, message: '请选择启用状态', trigger: 'change' }]
}

function taskLabel(taskId: any): string {
  const matched = tasks.value.find((t) => t.taskId === taskId)
  return matched ? matched.taskCode : taskId || '-'
}

async function loadTasks(): Promise<void> {
  try {
    const page = await api.get('/api/sync-task/page?pageNum=1&pageSize=100', { silent: true })
    tasks.value = (page && page.records) || []
  } catch {
    tasks.value = []
  }
}

async function load(): Promise<void> {
  loading.value = true
  let url = `/api/rule/page?pageNum=${pageNum.value}&pageSize=${pageSize.value}`
    + `&keyword=${encodeURIComponent(keyword.value || '')}`
  if (filterTaskId.value) {
    url += `&taskId=${encodeURIComponent(filterTaskId.value)}`
  }
  try {
    const page = await api.get(url)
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
  filterTaskId.value = ''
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
  const data = await api.get(`/api/rule/${row.ruleId}`)
  resetForm()
  Object.assign(form, {
    ruleId: data.ruleId,
    taskId: data.taskId,
    ruleName: data.ruleName,
    priority: data.priority,
    enableStatus: data.enableStatus,
    conditions: (data.conditions || []).map((c: any) => ({
      areaNum: c.areaNum,
      propertyName: c.propertyName,
      operator: c.operator,
      value: c.value,
      valueType: c.valueType,
      sortNo: c.sortNo
    })),
    assignments: (data.assignments || []).map((a: any) => ({
      targetColumn: a.targetColumn,
      valueType: a.valueType,
      value: a.value,
      sortNo: a.sortNo,
      enableStatus: a.enableStatus
    }))
  })
  isEdit.value = true
  dialogVisible.value = true
}

function addCondition(): void {
  form.conditions.push({
    areaNum: 1,
    propertyName: '',
    operator: '=',
    value: '',
    valueType: 'TEXT',
    sortNo: form.conditions.length
  })
}

function addAssignment(): void {
  form.assignments.push({
    targetColumn: '',
    valueType: 'EXPR',
    value: '',
    sortNo: form.assignments.length,
    enableStatus: '1'
  })
}

function validateChildren(): boolean {
  for (let i = 0; i < form.conditions.length; i += 1) {
    const c = form.conditions[i]
    if (!c.propertyName || !c.operator || !c.valueType
      || c.areaNum === null || c.areaNum === undefined
      || c.sortNo === null || c.sortNo === undefined) {
      api.notify(`第 ${i + 1} 条条件的字段名 / 比较符 / 值类型 / 组号 / 顺序不能为空`)
      return false
    }
  }
  for (let j = 0; j < form.assignments.length; j += 1) {
    const a = form.assignments[j]
    if (!a.targetColumn || !a.valueType || !a.enableStatus
      || a.sortNo === null || a.sortNo === undefined) {
      api.notify(`第 ${j + 1} 条动作的目标列 / 值类型 / 顺序 / 启用状态不能为空`)
      return false
    }
  }
  return true
}

async function submit(): Promise<void> {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid || !validateChildren()) return

  submitting.value = true
  const body: Record<string, any> = {
    ruleName: form.ruleName,
    priority: form.priority,
    enableStatus: form.enableStatus,
    conditions: form.conditions,
    assignments: form.assignments
  }
  try {
    if (isEdit.value) {
      await api.put(`/api/rule/${form.ruleId}`, body)
      api.notify('规则已更新', 'success')
    } else {
      body.taskId = form.taskId
      await api.post('/api/rule', body)
      api.notify('规则已创建', 'success')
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
    await api.put(`/api/rule/${row.ruleId}/status?enabled=${enabled}`)
    api.notify(enabled ? '规则已启用' : '规则已停用', 'success')
  } catch {
    row.enableStatus = enabled ? '0' : '1'
  }
}

async function remove(row: any): Promise<void> {
  try {
    await ElMessageBox.confirm(
      `确定删除规则「${row.ruleName || row.ruleId}」及其条件、动作？`,
      '删除确认',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  await api.del(`/api/rule/${row.ruleId}`)
  api.notify('规则已删除', 'success')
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
    detail.value = await api.get(`/api/rule/${row.ruleId}`)
  } catch {
    detailVisible.value = false
  }
  detailLoading.value = false
}

onMounted(() => {
  loadTasks()
  load()
})

watch(refreshKey, () => {
  loadTasks()
  load()
})
</script>
