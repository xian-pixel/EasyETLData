<template>
  <div class="page">
    <div class="card">
      <div class="toolbar">
        <div class="toolbar-left">
          <el-input v-model="keyword" placeholder="按登录名 / 模块 / 动作检索" clearable style="width:280px"
                    @keyup.enter="search" @clear="search">
            <template #prefix><el-icon><Search /></el-icon></template>
          </el-input>
          <el-button type="primary" @click="search">查询</el-button>
          <el-button @click="reset">重置</el-button>
        </div>
        <div class="toolbar-right">
          <el-button circle @click="load"><el-icon><Refresh /></el-icon></el-button>
        </div>
      </div>

      <el-table :data="list" v-loading="loading" row-key="logId">
        <el-table-column label="时间" width="165">
          <template #default="scope">{{ fmtTime(scope.row.createTime) }}</template>
        </el-table-column>
        <el-table-column prop="username" label="操作人" width="110" />
        <el-table-column prop="module" label="模块" width="110" />
        <el-table-column prop="action" label="动作" min-width="130" show-overflow-tooltip />
        <el-table-column label="接口" min-width="220" show-overflow-tooltip>
          <template #default="scope">
            <el-tag size="small" effect="plain" style="margin-right:6px">{{ scope.row.requestMethod }}</el-tag>
            <span class="mono">{{ scope.row.requestUri }}</span>
          </template>
        </el-table-column>
        <el-table-column label="结果" width="80" align="center">
          <template #default="scope">
            <el-tag size="small" effect="light" :type="scope.row.resultStatus === 1 ? 'success' : 'danger'">
              {{ scope.row.resultStatus === 1 ? '成功' : '失败' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="耗时" width="90" align="right">
          <template #default="scope">
            {{ scope.row.costMs === null || scope.row.costMs === undefined ? '-' : `${scope.row.costMs} ms` }}
          </template>
        </el-table-column>
        <el-table-column prop="ip" label="IP" width="130" />
        <el-table-column label="操作" width="80" fixed="right">
          <template #default="scope">
            <el-button link type="primary" @click="openDetail(scope.row)">详情</el-button>
          </template>
        </el-table-column>
        <template #empty><div class="empty-hint">暂无操作日志</div></template>
      </el-table>

      <el-pagination v-model:current-page="pageNum" v-model:page-size="pageSize"
                     :total="total" :page-sizes="[10, 20, 50]" background
                     layout="total, sizes, prev, pager, next"
                     @current-change="load" @size-change="onSizeChange" />
    </div>

    <el-drawer v-model="detailVisible" title="日志详情" size="520px">
      <div class="detail-grid" style="grid-template-columns:1fr">
        <div class="detail-item"><span class="k">日志 ID</span><span class="v">{{ detail.logId }}</span></div>
        <div class="detail-item"><span class="k">操作人</span><span class="v">{{ detail.username }}（{{ detail.userId }}）</span></div>
        <div class="detail-item"><span class="k">模块 / 动作</span><span class="v">{{ detail.module }} / {{ detail.action }}</span></div>
        <div class="detail-item"><span class="k">请求方法</span><span class="v">{{ detail.requestMethod }}</span></div>
        <div class="detail-item"><span class="k">请求地址</span><span class="v">{{ detail.requestUri }}</span></div>
        <div class="detail-item"><span class="k">执行方法</span><span class="v">{{ detail.method || '-' }}</span></div>
        <div class="detail-item"><span class="k">结果</span><span class="v">{{ detail.resultStatus === 1 ? '成功' : '失败' }}</span></div>
        <div class="detail-item">
          <span class="k">耗时</span>
          <span class="v">{{ detail.costMs === null || detail.costMs === undefined ? '-' : `${detail.costMs} ms` }}</span>
        </div>
        <div class="detail-item"><span class="k">来源 IP</span><span class="v">{{ detail.ip || '-' }}</span></div>
        <div class="detail-item"><span class="k">操作时间</span><span class="v">{{ fmtTime(detail.createTime) }}</span></div>
      </div>
      <div class="sub-table-head"><h4>请求参数</h4></div>
      <pre class="json-box">{{ pretty(detail.requestParams) }}</pre>
      <div v-if="detail.errorMsg">
        <div class="sub-table-head"><h4>异常信息</h4></div>
        <pre class="json-box" style="color:#fca5a5">{{ detail.errorMsg }}</pre>
      </div>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { inject, onMounted, ref, watch, type Ref } from 'vue'
import api from '@/api/http'
import { fmtTime, pretty } from '@/utils/format'

const refreshKey = inject<Ref<number>>('refreshKey', ref(0))

const keyword = ref('')
const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(0)
const list = ref<any[]>([])
const loading = ref(false)

const detailVisible = ref(false)
const detail = ref<any>({})

async function load(): Promise<void> {
  loading.value = true
  try {
    const page = await api.get(`/api/oper-log/page?pageNum=${pageNum.value}&pageSize=${pageSize.value}`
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

function openDetail(row: any): void {
  detail.value = row || {}
  detailVisible.value = true
}

onMounted(load)
watch(refreshKey, load)
</script>
