<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../utils/http'
import PageHeader from '../components/PageHeader.vue'
import { getToken, getUserInfo, updateUserInfo } from '../utils/auth'
import { mediaUrl, UPLOAD_API_URL } from '../utils/url'

const profileRef = ref()
const pwdRef = ref()
const loading = ref(false)
const savingProfile = ref(false)
const savingPwd = ref(false)

const profile = reactive({ nickname: '', phone: '', email: '', avatarUrl: '' })
const pwd = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })

// 上传走鉴权接口：el-upload 不经 axios 拦截器，需手动挂 Token
const uploadHeaders = { Authorization: `Bearer ${getToken()}` }

const profileRules = {
  nickname: [{ required: true, message: '请输入昵称', trigger: 'blur' }],
  phone: [{ pattern: /^1\d{10}$/, message: '请输入 11 位手机号', trigger: 'blur' }],
  email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }],
}

// 新密码二次确认一致性校验
const sameAsNew = (rule, value, callback) => {
  if (value !== pwd.newPassword) callback(new Error('两次输入的新密码不一致'))
  else callback()
}

const pwdRules = {
  oldPassword: [{ required: true, message: '请输入当前密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度为 6-32 位', trigger: 'blur' },
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    { validator: sameAsNew, trigger: 'blur' },
  ],
}

async function load() {
  loading.value = true
  try {
    const data = await http.get('user/profile')
    Object.assign(profile, {
      nickname: data.nickname || '',
      phone: data.phone || '',
      email: data.email || '',
      avatarUrl: data.avatarUrl || '',
    })
  } finally {
    loading.value = false
  }
}

function onAvatarSuccess(res) {
  profile.avatarUrl = res.data?.url || res.url || ''
}

/** 保存资料：同步更新本地登录态，顶栏昵称/头像立即生效 */
async function saveProfile() {
  await profileRef.value.validate()
  savingProfile.value = true
  try {
    await http.put('user/profile', {
      nickname: profile.nickname,
      phone: profile.phone || undefined,
      email: profile.email || undefined,
      avatarUrl: profile.avatarUrl || undefined,
    })
    updateUserInfo({ nickname: profile.nickname, avatarUrl: profile.avatarUrl })
    ElMessage.success('资料已保存')
  } finally {
    savingProfile.value = false
  }
}

/** 修改密码：旧密码校验由后端负责 */
async function savePwd() {
  await pwdRef.value.validate()
  savingPwd.value = true
  try {
    await http.put('user/password', { oldPassword: pwd.oldPassword, newPassword: pwd.newPassword })
    ElMessage.success('密码已修改')
    pwd.oldPassword = ''
    pwd.newPassword = ''
    pwd.confirmPassword = ''
    pwdRef.value.clearValidate()
  } finally {
    savingPwd.value = false
  }
}

onMounted(() => {
  // 先用本地登录态回填，接口返回后再覆盖
  const local = getUserInfo()
  if (local) Object.assign(profile, { nickname: local.nickname || '', avatarUrl: local.avatarUrl || '' })
  load()
})
</script>

<template>
  <div class="ws-page profile-page" v-loading="loading">
    <PageHeader title="个人中心" fallback="/" />

    <div class="profile-grid">
      <!-- 基本资料 -->
      <section class="ws-panel">
        <h2 class="panel-title ws-zh">基本资料</h2>
        <div class="avatar-row">
          <img v-if="profile.avatarUrl" :src="mediaUrl(profile.avatarUrl)" alt="头像" class="avatar" />
          <div v-else class="avatar avatar-fallback ws-zh">{{ (profile.nickname || '拾')[0] }}</div>
          <el-upload :action="UPLOAD_API_URL" :headers="uploadHeaders" :show-file-list="false" accept=".jpg,.jpeg,.png,.webp" :on-success="onAvatarSuccess">
            <el-button class="ws-zh">更换头像</el-button>
          </el-upload>
        </div>
        <el-form ref="profileRef" :model="profile" :rules="profileRules" label-position="top">
          <el-form-item label="昵称" prop="nickname">
            <el-input v-model="profile.nickname" maxlength="50" />
          </el-form-item>
          <el-form-item label="手机号" prop="phone">
            <el-input v-model="profile.phone" placeholder="11 位手机号" />
          </el-form-item>
          <el-form-item label="邮箱" prop="email">
            <el-input v-model="profile.email" placeholder="you@example.com" />
          </el-form-item>
          <el-button type="primary" :loading="savingProfile" class="ws-zh" @click="saveProfile">保存资料</el-button>
        </el-form>
      </section>

      <!-- 修改密码 -->
      <section class="ws-panel">
        <h2 class="panel-title ws-zh">修改密码</h2>
        <el-form ref="pwdRef" :model="pwd" :rules="pwdRules" label-position="top">
          <el-form-item label="当前密码" prop="oldPassword">
            <el-input v-model="pwd.oldPassword" type="password" show-password autocomplete="current-password" />
          </el-form-item>
          <el-form-item label="新密码" prop="newPassword">
            <el-input v-model="pwd.newPassword" type="password" show-password placeholder="6-32 位" autocomplete="new-password" />
          </el-form-item>
          <el-form-item label="确认新密码" prop="confirmPassword">
            <el-input v-model="pwd.confirmPassword" type="password" show-password autocomplete="new-password" />
          </el-form-item>
          <el-button type="primary" :loading="savingPwd" class="ws-zh" @click="savePwd">修改密码</el-button>
        </el-form>
      </section>
    </div>
  </div>
</template>

<style scoped>
.profile-page {
  max-width: 860px;
}
.profile-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(320px, 1fr));
  gap: 18px;
  align-items: start;
}
.panel-title {
  margin: 0 0 18px;
  font-size: var(--ws-fs-figure);
  font-weight: 400;
  color: var(--ws-ink);
}
.avatar-row {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 20px;
}
.avatar {
  width: 72px;
  height: 72px;
  border-radius: var(--ws-r-pill);
  object-fit: cover;
}
.avatar-fallback {
  display: grid;
  place-items: center;
  background: var(--ws-field);
  color: var(--ws-initial);
  font-size: 26px;
  border: 1px solid var(--ws-halo);
}
</style>
