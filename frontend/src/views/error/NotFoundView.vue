<script setup>
import { useRouter } from 'vue-router'

const router = useRouter()

/** 返回上一页：无站内上一页时回退首页（统一约定） */
function goBack() {
  if (window.history.state?.back) router.back()
  else router.replace('/')
}
</script>

<template>
  <div class="error-page">
    <span class="error-halo" aria-hidden="true"></span>
    <h1 class="error-code">404</h1>
    <p class="error-text ws-zh">这页不在相册里，可能已被移动或删除</p>
    <div class="error-actions">
      <button type="button" class="error-btn ws-zh" @click="goBack">返回上一页</button>
      <router-link to="/" class="error-btn ws-zh">回到首页</router-link>
    </div>
  </div>
</template>

<style scoped>
.error-page {
  min-height: 100dvh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  background: var(--ws-canvas);
}
.error-halo {
  width: 88px;
  height: 88px;
  border-radius: var(--ws-r-pill);
  border: 1px solid var(--ws-halo);
  box-shadow: 0 0 10px rgba(141, 212, 233, 0.3);
  opacity: 0.6;
}
.error-code {
  margin: 8px 0 0;
  font-size: var(--ws-fs-initial);
  font-weight: 400;
  color: var(--ws-initial);
}
.error-text {
  margin: 0;
  font-size: var(--ws-fs-place);
  color: var(--ws-secondary);
}
.error-actions {
  margin-top: 20px;
  display: flex;
  gap: 12px;
}
.error-btn {
  height: var(--ws-button-height);
  padding: 0 18px;
  display: inline-flex;
  align-items: center;
  border-radius: var(--ws-r-capsule);
  border: 0.5px solid var(--ws-glass-stroke);
  background: var(--ws-glass);
  color: var(--ws-ink);
  font-family: var(--ws-serif);
  font-size: var(--ws-fs-button);
  text-decoration: none;
  cursor: pointer;
}
</style>