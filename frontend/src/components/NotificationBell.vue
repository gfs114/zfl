<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import silent from '../utils/silentHttp'

// 订单动态铃铛：轮询通知接口；接口未实现时整体隐藏，不打扰页面
const router = useRouter()
const list = ref([])
const supported = ref(true)

const unread = computed(() => list.value.filter((n) => !n.read).length)

async function fetchList() {
  const data = await silent.get('notifications', { params: { size: 10 } })
  if (data === null) {
    supported.value = false // 后端尚未提供通知接口：隐藏铃铛
    return
  }
  list.value = Array.isArray(data) ? data : data.records || []
}

async function open(item) {
  if (!item.read) {
    silent.post(`notifications/${item.id}/read`)
    item.read = true
  }
  if (item.link) router.push(item.link)
}

async function readAll() {
  await silent.post('notifications/read-all')
  fetchList()
}

// 30 秒轮询，页面卸载时停止
let timer = null
onMounted(() => {
  fetchList()
  timer = setInterval(fetchList, 30000)
})
onUnmounted(() => clearInterval(timer))
</script>

<template>
  <el-dropdown v-if="supported" trigger="click" placement="bottom-end">
    <button type="button" class="bell" aria-label="订单动态">
      <el-badge :value="unread" :hidden="!unread" :max="99">
        <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round">
          <path d="M18 8a6 6 0 0 0-12 0c0 7-3 9-3 9h18s-3-2-3-9" />
          <path d="M13.7 21a2 2 0 0 1-3.4 0" />
        </svg>
      </el-badge>
    </button>
    <template #dropdown>
      <el-dropdown-menu class="bell-menu">
        <div v-if="!list.length" class="bell-empty ws-zh">暂时没有新动态</div>
        <el-dropdown-item v-for="n in list" :key="n.id" @click="open(n)">
          <div class="bell-item">
            <span class="bell-title ws-zh" :class="{ unread: !n.read }">{{ n.title }}</span>
            <span class="bell-content ws-zh">{{ n.content }}</span>
            <time class="bell-time">{{ n.createdAt }}</time>
          </div>
        </el-dropdown-item>
        <el-dropdown-item v-if="unread" divided @click="readAll">
          <span class="bell-all ws-zh">全部标为已读</span>
        </el-dropdown-item>
      </el-dropdown-menu>
    </template>
  </el-dropdown>
</template>

<style scoped>
.bell {
  width: 40px;
  height: 40px;
  display: grid;
  place-items: center;
  border-radius: var(--ws-r-pill);
  border: 0.5px solid var(--ws-glass-stroke);
  background: var(--ws-glass);
  color: var(--ws-secondary);
  cursor: pointer;
  transition: transform var(--ws-press-duration), background var(--ws-press-duration);
}
.bell:active {
  background: var(--ws-glass-pressed);
  transform: scale(0.94);
}
.bell-empty {
  padding: 18px 20px;
  font-size: var(--ws-fs-filter);
  color: var(--ws-tertiary);
  text-align: center;
}
.bell-item {
  display: flex;
  flex-direction: column;
  gap: 2px;
  max-width: 260px;
  padding: 2px 0;
}
.bell-title {
  font-size: var(--ws-fs-filter);
  color: var(--ws-secondary);
}
/* 未读仅提亮，不用色块 */
.bell-title.unread {
  color: var(--ws-ink);
}
.bell-content {
  font-size: var(--ws-fs-caption);
  color: var(--ws-tertiary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.bell-time {
  font-size: var(--ws-fs-caption);
  color: var(--ws-tertiary);
  opacity: 0.8;
}
.bell-all {
  color: var(--ws-halo);
  font-size: var(--ws-fs-filter);
}
</style>