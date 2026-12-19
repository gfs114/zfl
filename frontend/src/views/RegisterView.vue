<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import http from '../utils/http'

const router = useRouter()
const formRef = ref()
const loading = ref(false)

const form = reactive({
  username: '',
  nickname: '',
  password: '',
  confirmPassword: '',
  phone: '',
  email: '',
  role: 'USER', // USER 客户 / PHOTOGRAPHER 申请成为摄影师（入驻资料待审）
})

// 确认密码需与密码一致
const sameAsPassword = (rule, value, callback) => {
  if (value !== form.password) callback(new Error('两次输入的密码不一致'))
  else callback()
}

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { pattern: /^\w{3,20}$/, message: '用户名为 3-20 位字母、数字或下划线', trigger: 'blur' },
  ],
  nickname: [{ required: true, message: '请输入昵称', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度为 6-32 位', trigger: 'blur' },
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    { validator: sameAsPassword, trigger: 'blur' },
  ],
  phone: [{ pattern: /^1\d{10}$/, message: '请输入 11 位手机号', trigger: 'blur' }],
  email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }],
}

async function submit() {
  await formRef.value.validate()
  loading.value = true
  try {
    await http.post('auth/register', {
      username: form.username,
      nickname: form.nickname,
      password: form.password,
      phone: form.phone || undefined,
      email: form.email || undefined,
      role: form.role,
    })
    ElMessage.success(form.role === 'PHOTOGRAPHER' ? '注册成功，请登录后完善认证档案并等待审核' : '注册成功，请登录')
    router.replace('/login')
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="auth-scene">
    <div class="auth-panel ws-panel">
      <span class="auth-halo" aria-hidden="true"></span>
      <h1 class="auth-title ws-zh">加入拾光</h1>

      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="submit">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" placeholder="3-20 位字母、数字或下划线" autocomplete="username" />
        </el-form-item>
        <el-form-item label="昵称" prop="nickname">
          <el-input v-model="form.nickname" placeholder="展示给其他人的名字" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="form.password" type="password" show-password placeholder="6-32 位密码" autocomplete="new-password" />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input v-model="form.confirmPassword" type="password" show-password placeholder="再次输入密码" autocomplete="new-password" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="form.phone" placeholder="11 位手机号" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="form.email" placeholder="you@example.com" />
        </el-form-item>
        <el-form-item label="注册为">
          <el-radio-group v-model="form.role">
            <el-radio value="USER" class="ws-zh">约拍客户</el-radio>
            <el-radio value="PHOTOGRAPHER" class="ws-zh">独立摄影师</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-button class="auth-submit" type="primary" native-type="submit" :loading="loading">注册</el-button>
      </el-form>

      <p class="auth-foot ws-zh">已有账号？<router-link to="/login" class="auth-link">直接登录</router-link></p>
    </div>
  </div>
</template>

<style scoped>
.auth-scene {
  min-height: 100dvh;
  display: grid;
  place-items: center;
  padding: 88px 16px 48px;
  background:
    linear-gradient(180deg, rgba(10, 24, 32, 0) 24%, rgba(10, 24, 32, 0.6) 58%, var(--ws-canvas) 92%),
    radial-gradient(80% 36% at 50% 22%, rgba(233, 180, 138, 0.6) 0%, rgba(192, 138, 143, 0.35) 34%, rgba(92, 78, 96, 0) 70%),
    linear-gradient(180deg, #16303F 0%, #234356 48%, #15313F 100%);
}
.auth-panel {
  position: relative;
  width: 100%;
  max-width: 440px;
  text-align: center;
}
.auth-halo {
  display: block;
  width: 56px;
  height: 56px;
  margin: 0 auto 20px;
  border-radius: var(--ws-r-pill);
  border: 1px solid var(--ws-halo);
  box-shadow: 0 0 10px rgba(141, 212, 233, 0.35);
}
.auth-title {
  margin: 0;
  font-size: var(--ws-fs-display);
  font-weight: 400;
  color: var(--ws-ink);
}
.auth-panel :deep(.el-form) {
  text-align: left;
}
.auth-submit {
  width: 100%;
  height: var(--ws-button-height);
  font-family: var(--ws-serif);
  letter-spacing: var(--ws-ls-button);
}
.auth-foot {
  margin: 20px 0 0;
  font-size: var(--ws-fs-filter);
  color: var(--ws-tertiary);
}
.auth-link {
  color: var(--ws-halo);
  text-decoration: none;
}
</style>