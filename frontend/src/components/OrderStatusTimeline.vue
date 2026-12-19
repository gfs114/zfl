<script setup>
import { statusOf } from '../utils/orderStatus'

// 订单状态时间线：渲染后端返回的状态流转日志（order_status_logs）
defineProps({
  logs: { type: Array, default: () => [] }, // [{ toStatus, remark, createdAt }]
})
</script>

<template>
  <ol v-if="logs.length" class="timeline">
    <li v-for="(log, i) in logs" :key="i" class="timeline-item">
      <span class="dot" :class="{ latest: i === logs.length - 1 }" aria-hidden="true"></span>
      <div class="item-body">
        <span class="item-status ws-zh">{{ statusOf(log.toStatus).label }}</span>
        <span v-if="log.remark" class="item-remark ws-zh">{{ log.remark }}</span>
        <time class="item-time">{{ log.createdAt }}</time>
      </div>
    </li>
  </ol>
  <p v-else class="timeline-empty ws-zh">暂无流转记录</p>
</template>

<style scoped>
.timeline {
  list-style: none;
  margin: 0;
  padding: 0;
}
.timeline-item {
  position: relative;
  display: flex;
  gap: 14px;
  padding: 0 0 22px 2px;
}
/* 竖向发丝线串联各节点 */
.timeline-item:not(:last-child)::before {
  content: '';
  position: absolute;
  left: 6px;
  top: 14px;
  bottom: 0;
  width: 0.5px;
  background: var(--ws-hairline);
}
.dot {
  flex: none;
  width: 11px;
  height: 11px;
  margin-top: 5px;
  border-radius: var(--ws-r-pill);
  border: 1px solid var(--ws-tertiary);
}
/* 最新节点点青色光环，全组件唯一强调 */
.dot.latest {
  border-color: var(--ws-halo);
  box-shadow: 0 0 6px rgba(141, 212, 233, 0.45);
}
.item-body {
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  gap: 10px;
}
.item-status {
  font-size: var(--ws-fs-row);
  color: var(--ws-ink);
}
.item-remark {
  font-size: var(--ws-fs-tag);
  color: var(--ws-secondary);
}
.item-time {
  font-size: var(--ws-fs-caption);
  letter-spacing: var(--ws-ls-caption);
  color: var(--ws-tertiary);
}
.timeline-empty {
  margin: 0;
  font-size: var(--ws-fs-place);
  color: var(--ws-tertiary);
}
</style>