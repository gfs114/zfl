<script setup>
import { onMounted, ref } from 'vue'
import http from '../../utils/http'
import PageHeader from '../../components/PageHeader.vue'
import { fmtPrice, statusOf } from '../../utils/orderStatus'

const loading = ref(false)
const overview = ref(null) // 运营统计：订单量/状态分布/风格占比/待办/资金概览

async function load() {
  loading.value = true
  try {
    overview.value = await http.get('admin/overview')
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="ws-page" v-loading="loading">
    <PageHeader title="运营看板" fallback="/" />

    <template v-if="overview">
      <!-- 核心指标条 -->
      <section class="metrics">
        <div class="metric ws-panel">
          <span class="m-num">{{ overview.totalOrders ?? 0 }}</span>
          <span class="m-label ws-zh">总订单量</span>
        </div>
        <div class="metric ws-panel">
          <span class="m-num">{{ overview.pendingAudits ?? 0 }}</span>
          <span class="m-label ws-zh">待审资质/套餐</span>
        </div>
        <div class="metric ws-panel">
          <span class="m-num">{{ overview.pendingDisputes ?? 0 }}</span>
          <span class="m-label ws-zh">待处理纠纷</span>
        </div>
        <div class="metric ws-panel">
          <span class="m-num">¥{{ fmtPrice(overview.escrowAmount) }}</span>
          <span class="m-label ws-zh">托管资金</span>
        </div>
        <div class="metric ws-panel">
          <span class="m-num">¥{{ fmtPrice(overview.settledAmount) }}</span>
          <span class="m-label ws-zh">已结算</span>
        </div>
      </section>

      <div class="board-grid">
        <!-- 订单状态分布 -->
        <section class="ws-panel board">
          <h2 class="board-title ws-zh">订单状态分布</h2>
          <ul class="bar-list">
            <li v-for="(count, st) in overview.statusDist || {}" :key="st" class="bar-row">
              <span class="bar-name ws-zh">{{ statusOf(st).label }}</span>
              <span class="bar-track">
                <span
                  class="bar-fill"
                  :style="{ width: `${(count / Math.max(1, ...Object.values(overview.statusDist || { x: 1 }))) * 100}%` }"
                ></span>
              </span>
              <span class="bar-num">{{ count }}</span>
            </li>
          </ul>
        </section>

        <!-- 风格预约占比 -->
        <section class="ws-panel board">
          <h2 class="board-title ws-zh">风格预约占比</h2>
          <ul class="bar-list">
            <li v-for="(count, tag) in overview.styleDist || {}" :key="tag" class="bar-row">
              <span class="bar-name ws-zh">{{ tag }}</span>
              <span class="bar-track">
                <span
                  class="bar-fill"
                  :style="{ width: `${(count / Math.max(1, ...Object.values(overview.styleDist || { x: 1 }))) * 100}%` }"
                ></span>
              </span>
              <span class="bar-num">{{ count }}</span>
            </li>
          </ul>
        </section>
      </div>
    </template>
  </div>
</template>

<style scoped>
.metrics {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(170px, 1fr));
  gap: 14px;
}
.metric {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  padding-block: 22px;
}
.m-num {
  font-size: var(--ws-fs-figure);
  color: var(--ws-ink);
  font-variant-numeric: lining-nums;
}
.m-label {
  font-size: var(--ws-fs-caption);
  letter-spacing: var(--ws-ls-caption);
  color: var(--ws-tertiary);
}
.board-grid {
  margin-top: 22px;
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(320px, 1fr));
  gap: 14px;
}
.board-title {
  margin: 0 0 16px;
  font-size: var(--ws-fs-row);
  font-weight: 400;
  color: var(--ws-ink);
}
.bar-list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.bar-row {
  display: grid;
  grid-template-columns: 110px 1fr 44px;
  align-items: center;
  gap: 12px;
}
.bar-name {
  font-size: var(--ws-fs-tag);
  color: var(--ws-secondary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.bar-track {
  height: 5px;
  border-radius: var(--ws-r-pill);
  background: var(--ws-glass);
  overflow: hidden;
}
/* 条形只用暖灰，无网格线无数轴（DESIGN.md 图表纪律） */
.bar-fill {
  display: block;
  height: 100%;
  border-radius: var(--ws-r-pill);
  background: var(--ws-bar);
}
.bar-num {
  font-size: var(--ws-fs-tag);
  color: var(--ws-ink);
  text-align: right;
  font-variant-numeric: lining-nums;
}
</style>