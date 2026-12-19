<script setup>
import { computed, ref } from 'vue'
import { TIME_SLOTS } from '../utils/orderStatus'

// 固定时段档期选择器：未来 30 天 × 上午/下午两栏，单选可约时段
const props = defineProps({
  slots: { type: Array, default: () => [] }, // [{ shootDate, timeSlot, slotStatus }]
})

const emit = defineEmits(['select'])
const selected = ref(null) // `${date}_${slot}`

// 生成未来 30 天日期轴
const days = computed(() => {
  const list = []
  const today = new Date()
  for (let i = 0; i < 30; i++) {
    const d = new Date(today)
    d.setDate(today.getDate() + i)
    list.push(d.toISOString().slice(0, 10))
  }
  return list
})

// 日期+时段 → 档期状态（AVAILABLE / LOCKED / BLOCKED / 未开放）
const statusMap = computed(() => {
  const map = {}
  for (const s of props.slots) {
    map[`${s.shootDate}_${s.timeSlot}`] = s.slotStatus
  }
  return map
})

function pick(date, slot) {
  const key = `${date}_${slot}`
  if (statusMap.value[key] !== 'AVAILABLE') return // 仅可约时段允许选中
  selected.value = key
  emit('select', { shootDate: date, timeSlot: slot })
}

function cellClass(date, slot) {
  const key = `${date}_${slot}`
  const status = statusMap.value[key]
  return {
    'cell-available': status === 'AVAILABLE',
    'cell-selected': selected.value === key,
    'cell-disabled': status !== 'AVAILABLE',
  }
}

function cellText(date, slot) {
  const status = statusMap.value[`${date}_${slot}`]
  if (status === 'AVAILABLE') return '可约'
  if (status === 'LOCKED') return '已约'
  if (status === 'BLOCKED') return '不可约'
  return '未开放'
}

function dayLabel(date) {
  return `${Number(date.slice(5, 7))}月${Number(date.slice(8, 10))}日`
}
</script>

<template>
  <div class="slot-picker">
    <div class="picker-head ws-zh">
      <span class="head-date">日期</span>
      <span class="head-slot">{{ TIME_SLOTS.MORNING }}</span>
      <span class="head-slot">{{ TIME_SLOTS.AFTERNOON }}</span>
    </div>
    <div class="picker-body">
      <div v-for="d in days" :key="d" class="picker-row">
        <span class="row-date ws-zh">{{ dayLabel(d) }}</span>
        <button
          v-for="slot in ['MORNING', 'AFTERNOON']"
          :key="slot"
          type="button"
          class="slot-cell ws-zh"
          :class="cellClass(d, slot)"
          :disabled="statusMap[`${d}_${slot}`] !== 'AVAILABLE'"
          @click="pick(d, slot)"
        >{{ cellText(d, slot) }}</button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.slot-picker {
  border: 0.5px solid var(--ws-glass-stroke);
  border-radius: var(--ws-r-sheet);
  overflow: hidden;
}
.picker-head,
.picker-row {
  display: grid;
  grid-template-columns: 96px 1fr 1fr;
  align-items: center;
  gap: 8px;
  padding: 0 16px;
}
.picker-head {
  height: 44px;
  font-size: var(--ws-fs-caption);
  letter-spacing: var(--ws-ls-caption);
  color: var(--ws-tertiary);
  background: rgba(255, 255, 255, 0.04);
}
.picker-body {
  max-height: 380px;
  overflow-y: auto;
}
.picker-row {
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
  transition: transform var(--ws-press-duration);
}
.cell-available {
  color: var(--ws-ink);
  border-color: var(--ws-glass-stroke);
  background: var(--ws-glass);
}
.cell-available:active {
  transform: scale(0.97);
}
/* 选中时段是全组件唯一青色 */
.cell-selected {
  color: #0A1820;
  background: var(--ws-halo);
  border-color: transparent;
}
.cell-disabled {
  color: var(--ws-tertiary);
  cursor: not-allowed;
  opacity: 0.55;
}
</style>