<template>
  <div class="page">
    <div class="card">
      <div class="card-head">
        <div>
          <h3 class="card-title">上传文件</h3>
          <p class="card-desc">上传后的文件仅当前账号可见，下载与删除都会记入操作日志</p>
        </div>
      </div>
      <el-upload drag :show-file-list="false" :http-request="doUpload" :before-upload="beforeUpload"
                 :disabled="uploading">
        <el-icon class="big" style="font-size:34px;color:#a5b4fc"><UploadFilled /></el-icon>
        <div class="hint" style="margin-top:6px">拖拽文件到此处，或 <span style="color:#4f46e5">点击选择</span></div>
        <p class="hint" style="margin-top:6px">单个文件不超过 10MB</p>
      </el-upload>
    </div>

    <div class="card">
      <div class="toolbar">
        <div class="toolbar-left">
          <h3 class="card-title">我的文件</h3>
          <el-tag effect="plain" type="info" size="small">共 {{ total }} 个</el-tag>
        </div>
        <div class="toolbar-right">
          <el-button circle @click="load"><el-icon><Refresh /></el-icon></el-button>
        </div>
      </div>

      <el-table :data="list" v-loading="loading" row-key="fileId">
        <el-table-column label="文件名" min-width="260">
          <template #default="scope">
            <div style="display:flex;align-items:center;gap:8px">
              <el-icon style="color:#64748b"><Document /></el-icon>
              <span style="word-break:break-all">{{ scope.row.originalName }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="类型" width="150">
          <template #default="scope">
            <el-tag size="small" effect="plain">{{ scope.row.ext || scope.row.bizType || '-' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="contentType" label="MIME" min-width="150" show-overflow-tooltip />
        <el-table-column label="大小" width="100" align="right">
          <template #default="scope">{{ fmtSize(scope.row.fileSize) }}</template>
        </el-table-column>
        <el-table-column label="上传时间" width="165">
          <template #default="scope">{{ fmtTime(scope.row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="190" fixed="right">
          <template #default="scope">
            <el-button link type="primary" :disabled="!previewType(scope.row)"
                       :title="previewType(scope.row) ? '' : '该格式暂不支持在线预览，请下载查看'"
                       @click="preview(scope.row)">预览</el-button>
            <el-button link type="primary" @click="download(scope.row)">下载</el-button>
            <el-button link type="danger" @click="remove(scope.row)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty><div class="empty-hint">还没有上传任何文件</div></template>
      </el-table>

      <el-pagination v-model:current-page="pageNum" v-model:page-size="pageSize"
                     :total="total" :page-sizes="[10, 20, 50]" background
                     layout="total, sizes, prev, pager, next"
                     @current-change="load" @size-change="onSizeChange" />
    </div>

    <el-dialog v-model="previewVisible" :title="previewName" width="80%" top="5vh">
      <img v-if="currentPreviewType === 'image'" :src="previewUrl" alt="preview"
           style="width:100%;border-radius:12px;display:block" />
      <component v-else-if="currentViewer" :is="currentViewer" :src="previewUrl"
                 style="width:100%;min-height:60vh" />
      <el-empty v-else description="该文件暂不支持在线预览" />
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, defineAsyncComponent, inject, onMounted, ref, watch, type Ref } from 'vue'
import { ElMessageBox, type UploadRawFile, type UploadRequestOptions } from 'element-plus'
import '@vue-office/docx/lib/index.css'
import '@vue-office/excel/lib/index.css'
import api from '@/api/http'
import { fmtSize, fmtTime } from '@/utils/format'

const MAX_SIZE = 10 * 1024 * 1024

const refreshKey = inject<Ref<number>>('refreshKey', ref(0))

const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(0)
const list = ref<any[]>([])
const loading = ref(false)
const uploading = ref(false)

type PreviewType = 'image' | 'pdf' | 'docx' | 'excel' | null

const viewerMap = {
  pdf: defineAsyncComponent(() => import('@vue-office/pdf')),
  docx: defineAsyncComponent(() => import('@vue-office/docx')),
  excel: defineAsyncComponent(() => import('@vue-office/excel'))
}

const previewVisible = ref(false)
const previewUrl = ref('')
const previewName = ref('')
const currentPreviewType = ref<PreviewType>(null)

const currentViewer = computed(() => {
  const type = currentPreviewType.value
  return type && type !== 'image' ? viewerMap[type] : null
})

async function load(): Promise<void> {
  loading.value = true
  try {
    const page = await api.get(`/api/file/page?pageNum=${pageNum.value}&pageSize=${pageSize.value}`)
    list.value = (page && page.records) || []
    total.value = Number(page && page.total) || 0
  } catch {
    list.value = []
    total.value = 0
  }
  loading.value = false
}

function onSizeChange(): void {
  pageNum.value = 1
  load()
}

function beforeUpload(file: UploadRawFile): boolean {
  if (file.size > MAX_SIZE) {
    api.notify('文件超过 10MB 上限')
    return false
  }
  return true
}

async function doUpload(options: UploadRequestOptions): Promise<void> {
  const formData = new FormData()
  formData.append('file', options.file)
  uploading.value = true
  try {
    const vo = await api.upload('/api/file/upload', formData)
    api.notify(`上传成功：${vo && vo.originalName ? vo.originalName : '文件'}`, 'success')
    pageNum.value = 1
    load()
    options.onSuccess(vo)
  } catch (e) {
    options.onError(e as any)
  } finally {
    uploading.value = false
  }
}

function previewType(row: any): PreviewType {
  const ext = String(row.ext || '').toLowerCase()
  if (['jpg', 'jpeg', 'png', 'gif', 'webp'].includes(ext)) {
    return 'image'
  }
  if (ext === 'pdf') {
    return 'pdf'
  }
  if (ext === 'docx') {
    return 'docx'
  }
  if (ext === 'xlsx') {
    return 'excel'
  }
  if (!ext && String(row.contentType || '').toLowerCase().startsWith('image/') && !String(row.contentType).includes('svg')) {
    return 'image'
  }
  return null
}

function preview(row: any): void {
  const type = previewType(row)
  if (!type) {
    return
  }
  currentPreviewType.value = type
  previewName.value = row.originalName || '文件预览'
  previewUrl.value = `/api/file/${row.fileId}/preview?v=${Date.now()}`
  previewVisible.value = true
}

function download(row: any): void {
  const link = document.createElement('a')
  link.href = `/api/file/${row.fileId}/download`
  link.download = row.originalName || ''
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
}

async function remove(row: any): Promise<void> {
  try {
    await ElMessageBox.confirm(
      `确定删除文件「${row.originalName}」？`,
      '删除确认',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  await api.del(`/api/file/${row.fileId}`)
  api.notify('文件已删除', 'success')
  if (list.value.length === 1 && pageNum.value > 1) {
    pageNum.value -= 1
  }
  load()
}

onMounted(load)
watch(refreshKey, load)
</script>
