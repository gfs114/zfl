<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../../utils/http'
import PageHeader from '../../components/PageHeader.vue'

// 档期状态字典：AVAILABLE 可约 / LOCKED 已被订单锁定 / BLOCKED 摄影师自留 / 无记录=未开放
const CELL = {
  AVAILABLE: { label: '可约', next: 'BLOCKED' },
  LOCKED: { label: '已约', next: null },
  BLOCKED: { label: '不可约', next: 'AVAILABLE' },
  NONE: { label: '未开放', next: 'AVAILABLE' },
}

const loading = ref(false)
const slots = ref([]) // [{ shootDate, timeSlot, slotStatus }]

// 批量放档：日期范围
const batch = reactive({ range: [], running: false })

async function load() {
  loading.value = true
  try {
    slots.value = (await http.get('studio/slots')) || []
  } finally {
    loading.value = false
  }
}

function cellOf(date, slot) {
  const hit = slots.value.find((s) => s.shootDate === date && s.timeSlot === slot)
  return hit ? hit.slotStatus : 'NONE'
}

/** 单格切换：仅 AVAILABLE ↔ BLOCKED 可手动互切；LOCKED 由订单占用，只能走订单流释放 */
async function toggle(date, slot) {
  const status = cellOf(date, slot)
  const next = CELL[status]?.next
  if (!next) return
  await http.post('studio/slots', { shootDate: date, timeSlot: slot, action: next === 'BLOCKED' ? 'BLOCK' : 'OPEN' })
  load()
}

/** 批量开放：所选日期范围内的上午/下午时段全部置为可约 */
async function batchOpen() {
  if (!batch.range?.length) {
    ElMessage.warning('请先选择日期范围')
    return
  }
  batch.running = true
  try {
    await http.post('studio/slots/batch', { startDate: batch.range[0], endDate: batch.range[1] })
    ElMessage.success('批量放档完成')
    load()
  } finally {
    batch.running = false
  }
}

// 未来 30 天日期轴
const days = (() => {
  const list = []
  const today = new Date()
  for (let i = 0; i < 30; i++) {
    const d = new Date(today)
    d.setDate(today.getDate() + i)
    list.push(d.toISOString().slice(0, 10))
  }
  return list
})()

onMounted(load)
</script>

<template>
  <div class="ws-page" v-loading="loading">
    <PageHeader title="档期管理" fallback="/studio/orders" />

    <!-- 批量放档 -->
    <div class="batch-bar ws-panel">
      <el-date-picker v-model="batch.range" type="daterange" start-placeholder="开始日期" end-placeholder="结束日期" value-format="YYYY-MM-DD" />
      <el-button type="primary" :loading="batch.running" class="ws-zh" @click="batchOpen">范围内全部开放</el-button>
    </div>

    <!-- 未来 30 天 × 上午/下午 -->
    <div class="slot-table">
      <div class="slot-head ws-zh">
        <span>日期</span><span>上午 09:00–13:00</span><span>下午 14:00–18:00</span>
      </div>
      <div v-for="d in days" :key="d" class="slot-row">
        <span class="row-date ws-zh">{{ Number(d.slice(5, 7)) }}月{{ Number(d.slice(8, 10)) }}日</span>
        <button
          v-for="slot in ['MORNING', 'AFTERNOON']"
          :key="slot"
          type="button"
          class="slot-cell ws-zh"
          :class="`st-${cellOf(d, slot).toLowerCase()}`"
          :disabled="cellOf(d, slot) === 'LOCKED'"
          @click="toggle(d, slot)"
        >{{ CELL[cellOf(d, slot)].label }}</button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.batch-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 14px;
  margin-bottom: 22px;
}
.slot-table {
  border: 0.5px solid var(--ws-glass-stroke);
  border-radius: var(--ws-r-sheet);
  overflow: hidden;
}
.slot-head,
.slot-row {
  display: grid;
  grid-template-columns: 110px 1fr 1fr;
  align-items: center;
  gap: 8px;
  padding: 0 16px;
}
.slot-head {
  height: 44px;
  font-size: var(--ws-fs-caption);
  letter-spacing: var(--ws-ls-caption);
  color: var(--ws-tertiary);
  background: rgba(255, 255, 255, 0.04);
}
.slot-row {
  min-height: var(--ws-row-height);
  border-top: 0.5px solid var(--ws-hairline);
  padding-block: 4px;
}
.row-date {
  font-size: var(--ws-fs-tag);
  color: var(--ws-secondary);
}
.slot-cell {
  height: 32px;
  border-radius: var(--ws-r-capsule);
  border: 0.5px solid transparent;
  background: none;
  font-family: var(--ws-serif);
  font-size: var(--ws-fs-tag);
  cursor: pointer;
}
.slot-cell:disabled {
  cursor: not-allowed;
}
.st-available {
  color: #0A1820;
  background: var(--ws-halo); /* 可约是本页唯一青色数据位 */
}
.st-blocked {
  color: var(--ws-tertiary);
  border-color: var(--ws-glass-stroke);
  background: var(--ws-glass);
}
.st-locked {
  color: var(--ws-secondary);
  border-color: var(--ws-hairline);
  opacity: 0.6;
}
.st-none {
  color: var(--ws-tertiary);
  opacity: 0.55;
}
</style>