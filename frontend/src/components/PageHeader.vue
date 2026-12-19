<script setup>
import { useRouter } from 'vue-router'

// 页头：返回 + 标题 + 右侧操作位；返回统一走 history.state?.back 约定
const props = defineProps({
  title: { type: String, required: true },

  fallback: { type: String, default: '/' },
})

const router = useRouter()

/** 返回上一页：无站内上一页时回退到指定页（不依赖 history.length） */
function goBack() {
  if (window.history.state?.back) {
    router.back()
  } else {
    router.replace(props.fallback)
  }
}
</script>

<template>
  <div class="page-header">
    <button type="button" class="back-btn ws-zh" @click="goBack" aria-label="返回上一页">
      <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round">
        <path d="M15 18l-6-6 6-6" />
      </svg>
      返回
    </button>
    <div class="header-text">
      <h1 class="ws-page-title ws-zh">{{ title }}</h1>

    </div>
    <div class="header-extra"><slot /></div>
  </div>
</template>

<style scoped>
.page-header {
  display: flex;
  align-items: flex-start;
  gap: 20px;
  margin-bottom: var(--ws-section-gap);
}
.back-btn {
  flex: none;
  height: 40px;
  padding: 0 16px;
  margin-top: 2px;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  border-radius: var(--ws-r-capsule);
  border: 0.5px solid var(--ws-glass-stroke);
  background: var(--ws-glass);
  color: var(--ws-ink);
  font-family: var(--ws-sans);
  font-size: var(--ws-fs-button);
  cursor: pointer;
  transition: transform var(--ws-press-duration), background var(--ws-press-duration);
}
.back-btn:active {
  background: var(--ws-glass-pressed);
  transform: scale(0.97);
}
.header-text {
  flex: 1;
  min-width: 0;
}
.header-extra {
  flex: none;
  display: flex;
  gap: 12px;
}
@media (max-width: 768px) {
  .page-header {
    flex-wrap: wrap;
  }
}
</style>