<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import http from '../utils/http'
import { setAuth } from '../utils/auth'

const route = useRoute()
const router = useRouter()
const formRef = ref()
const loading = ref(false)

const form = reactive({ username: '', password: '', remember: false })

// 前端校验：与后端 DTO @Valid 规则保持一致，双端同时兜底
const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { pattern: /^\w{3,20}$/, message: '用户名为 3-20 位字母、数字或下划线', trigger: 'blur' },
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度为 6-32 位', trigger: 'blur' },
  ],
}

// 登录成功后按角色分流到各自工作台
function homeOf(role) {
  if (role === 'ADMIN') return '/admin/dashboard'
  if (role === 'PHOTOGRAPHER') return '/studio/orders'
  return '/client/orders'
}

async function submit() {
  await formRef.value.validate()
  loading.value = true
  try {
    const data = await http.post('auth/login', {
      username: form.username,
      password: form.password,
    })
    // LoginVO：token + 用户信息与角色
    setAuth(
      data.token,
      {
        userId: data.userId,
        username: data.username,
        nickname: data.nickname,
        role: data.role,
        photographerId: data.photographerId,
      },
      form.remember
    )
    ElMessage.success(`欢迎回来，${data.nickname || data.username}`)
    // redirect 清洗：指向登录页自身或被污染的嵌套地址一律忽略，按角色回首页
    const redirect = route.query.redirect
    const safeRedirect = typeof redirect === 'string'
      && redirect.startsWith('/')
      && !redirect.startsWith('/login')
      ? redirect
      : homeOf(data.role)
    router.replace(safeRedirect)
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="auth-scene">
    <div class="auth-panel ws-panel">
      <span class="auth-halo" aria-hidden="true"></span>
      <h1 class="auth-title ws-zh">登录拾光</h1>

      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="submit">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" placeholder="字母、数字或下划线" autocomplete="username" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="form.password" type="password" show-password placeholder="6-32 位密码" autocomplete="current-password" />
        </el-form-item>
        <el-form-item>
          <el-checkbox v-model="form.remember" class="ws-zh">记住登录（7 天内免登录）</el-checkbox>
        </el-form-item>
        <el-button class="auth-submit" type="primary" native-type="submit" :loading="loading">登录</el-button>
      </el-form>

      <p class="auth-foot ws-zh">还没有账号？<router-link to="/register" class="auth-link">注册一个</router-link></p>
    </div>
  </div>
</template>

<style scoped>
/* 登录页沿用封面屏的全幅黄昏场景 */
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
  max-width: 400px;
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