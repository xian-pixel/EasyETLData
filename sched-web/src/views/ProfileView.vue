<template>
  <div class="page">
    <div class="profile-grid">
      <div class="card">
        <div class="profile-head">
          <el-avatar :size="88" :src="avatarUrl" class="avatar-lg">
            {{ initials }}
          </el-avatar>
          <div>
            <h3>{{ me.nickname || me.username || '未识别身份' }}</h3>
            <p>{{ me.realName || '未填写真实姓名' }}</p>
          </div>
          <el-upload :show-file-list="false" :http-request="uploadAvatar"
                     accept="image/jpeg,image/png,image/gif,image/webp">
            <el-button size="small" plain :loading="uploading">
              <el-icon><Upload /></el-icon><span style="margin-left:4px">更换头像</span>
            </el-button>
          </el-upload>
          <p class="hint">支持 JPG / PNG / GIF / WEBP，单文件不超过 2MB</p>
        </div>
        <div class="profile-stats">
          <div><span>登录账号</span><strong>{{ me.username || '-' }}</strong></div>
          <div><span>所属部门</span><strong>{{ me.deptName || '-' }}</strong></div>
          <div><span>账号状态</span><strong>{{ me.status === 1 ? '启用' : '禁用' }}</strong></div>
          <div><span>创建时间</span><strong>{{ fmtTime(me.createTime) }}</strong></div>
        </div>
      </div>

      <div class="page" style="gap:18px">
        <div class="card">
          <div class="card-head">
            <div>
              <h3 class="card-title">基本资料</h3>
              <p class="card-desc">用户名与密码请分别通过账号注册与下方密码模块维护</p>
            </div>
          </div>
          <el-form ref="infoRef" :model="info" :rules="infoRules" label-width="88px">
            <el-row :gutter="16">
              <el-col :span="12">
                <el-form-item label="昵称" prop="nickname">
                  <el-input v-model="info.nickname" maxlength="64" placeholder="展示名称" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="真实姓名" prop="realName">
                  <el-input v-model="info.realName" maxlength="64" placeholder="真实姓名" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="手机号" prop="mobile">
                  <el-input v-model="info.mobile" maxlength="20" placeholder="11 位手机号" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="邮箱" prop="email">
                  <el-input v-model="info.email" maxlength="128" placeholder="name@example.com" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="性别" prop="gender">
                  <el-select v-model="info.gender" style="width:100%">
                    <el-option v-for="g in genders" :key="g.value" :label="g.label" :value="g.value" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="部门" prop="deptName">
                  <el-input v-model="info.deptName" maxlength="128" placeholder="所属部门" />
                </el-form-item>
              </el-col>
              <el-col :span="24">
                <el-form-item label="个人简介" prop="profile">
                  <el-input v-model="info.profile" type="textarea" :rows="3" maxlength="500" show-word-limit
                            placeholder="一句话介绍自己" />
                </el-form-item>
              </el-col>
            </el-row>
            <div class="action-row">
              <el-button type="primary" :loading="savingInfo" @click="saveInfo">保存资料</el-button>
              <el-button @click="load">还原</el-button>
            </div>
          </el-form>
        </div>

        <div class="card">
          <div class="card-head">
            <div>
              <h3 class="card-title">修改密码</h3>
              <p class="card-desc">新密码长度 8-64 位，修改成功后请使用新密码登录</p>
            </div>
          </div>
          <el-form ref="pwdRef" :model="pwd" :rules="pwdRules" label-width="88px">
            <el-row :gutter="16">
              <el-col :span="8">
                <el-form-item label="原密码" prop="oldPassword">
                  <el-input v-model="pwd.oldPassword" type="password" show-password placeholder="当前密码" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="新密码" prop="newPassword">
                  <el-input v-model="pwd.newPassword" type="password" show-password placeholder="8-64 位" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="确认密码" prop="confirmPassword">
                  <el-input v-model="pwd.confirmPassword" type="password" show-password placeholder="再次输入" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-button type="primary" :loading="savingPwd" @click="savePassword">修改密码</el-button>
          </el-form>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, inject, onMounted, reactive, ref, watch, type Ref } from 'vue'
import type { FormInstance, FormRules, UploadRequestOptions } from 'element-plus'
import api from '@/api/http'
import { fmtTime } from '@/utils/format'

const refreshKey = inject<Ref<number>>('refreshKey', ref(0))
const reloadMe = inject<() => Promise<void>>('reloadMe', async () => {})

const GENDERS = [
  { label: '未设置', value: 0 },
  { label: '男', value: 1 },
  { label: '女', value: 2 }
]

const me = ref<any>({})
const uploading = ref(false)
const avatarVersion = ref(Date.now())
const savingInfo = ref(false)
const savingPwd = ref(false)
const infoRef = ref<FormInstance>()
const pwdRef = ref<FormInstance>()

const info = reactive({
  nickname: '',
  realName: '',
  mobile: '',
  email: '',
  gender: 0,
  profile: '',
  deptName: ''
})

const pwd = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const infoRules: FormRules = {
  mobile: [{ pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }],
  email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }]
}

const pwdRules: FormRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 8, max: 64, message: '长度需在 8-64 之间', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (value !== pwd.newPassword) {
          callback(new Error('两次输入的新密码不一致'))
          return
        }
        callback()
      },
      trigger: 'blur'
    }
  ]
}

const avatarUrl = computed(() => (
  me.value.avatarFileId ? `/api/file/${me.value.avatarFileId}/preview?v=${avatarVersion.value}` : ''
))

const initials = computed(() => {
  const name = me.value.nickname || me.value.username || 'U'
  return String(name).charAt(0).toUpperCase()
})

function trimOrNull(value: unknown): string | null {
  if (value === null || value === undefined) return null
  const text = String(value).trim()
  return text === '' ? null : text
}

function fillForm(user: any): void {
  me.value = user || {}
  info.nickname = user.nickname || ''
  info.realName = user.realName || ''
  info.mobile = user.mobile || ''
  info.email = user.email || ''
  info.gender = typeof user.gender === 'number' ? user.gender : 0
  info.profile = user.profile || ''
  info.deptName = user.deptName || ''
}

async function load(): Promise<void> {
  try {
    const user = await api.get('/api/user/me', { silent: true })
    fillForm(user || {})
  } catch {
    fillForm({})
  }
  infoRef.value?.clearValidate()
}

async function uploadAvatar(options: UploadRequestOptions): Promise<void> {
  const formData = new FormData()
  formData.append('file', options.file)
  uploading.value = true
  try {
    const user = await api.upload('/api/user/me/avatar', formData)
    fillForm(user || {})
    avatarVersion.value = Date.now()
    api.notify('头像已更新', 'success')
    reloadMe()
    options.onSuccess(user)
  } catch (e) {
    options.onError(e as any)
  } finally {
    uploading.value = false
  }
}

async function saveInfo(): Promise<void> {
  if (!infoRef.value) return
  const valid = await infoRef.value.validate().catch(() => false)
  if (!valid) return

  savingInfo.value = true
  const body = {
    nickname: trimOrNull(info.nickname),
    realName: trimOrNull(info.realName),
    mobile: trimOrNull(info.mobile),
    email: trimOrNull(info.email),
    gender: info.gender,
    profile: trimOrNull(info.profile),
    deptName: trimOrNull(info.deptName)
  }
  try {
    const user = await api.put('/api/user/me', body)
    fillForm(user || {})
    avatarVersion.value = Date.now()
    api.notify('资料已保存', 'success')
    reloadMe()
  } catch {
    // 错误已由请求层统一提示
  } finally {
    savingInfo.value = false
  }
}

async function savePassword(): Promise<void> {
  if (!pwdRef.value) return
  const valid = await pwdRef.value.validate().catch(() => false)
  if (!valid) return

  savingPwd.value = true
  try {
    await api.put('/api/user/me/password', {
      oldPassword: pwd.oldPassword,
      newPassword: pwd.newPassword
    })
    api.notify('密码已修改', 'success')
    pwd.oldPassword = ''
    pwd.newPassword = ''
    pwd.confirmPassword = ''
    pwdRef.value.clearValidate()
  } catch {
    // 错误已由请求层统一提示
  } finally {
    savingPwd.value = false
  }
}

onMounted(load)
watch(refreshKey, load)
</script>
