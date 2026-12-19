<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import http from '../../utils/http'
import PageHeader from '../../components/PageHeader.vue'
import { fmtPrice, statusOf, TIME_SLOTS } from '../../utils/orderStatus'

const router = useRouter()

// 状态筛选：与 12 态状态机的客户视角对应
const tabs = [
  { key: '', label: '全部' },
  { key: 'PENDING_PAY', label: '待支付' },
  { key: 'ONGOING', label: '进行中' }, // 后端聚合：待接单~返修中
  { key: 'PENDING_ACCEPTANCE', label: '待验收' },
  { key: 'COMPLETED', label: '已完成' },
  { key: 'DISPUTED', label: '申诉中' },
]
const activeTab = ref('')

const loading = ref(false)
const list = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = 10

async function load() {
  loading.value = true
  try {
    const data = await http.get('client/orders', {
      params: { page: page.value, pageSize, status: activeTab.value || undefined },
    })
    list.value = data.records || data.list || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

function switchTab(key) {
  activeTab.value = key
  page.value = 1
  load()
}

function openDetail(order) {
  router.push(`/client/orders/${order.id}`)
}

onMounted(load)
</script>

<template>
  <div class="ws-page">
    <PageHeader title="我的订单" fallback="/" />

    <!-- 文本过滤器式状态切换 -->
    <div class="status-filters">
      <button
        v-for="t in tabs"
        :key="t.key"
        type="button"
        class="s-filter ws-zh"
        :class="{ on: activeTab === t.key }"
        @click="switchTab(t.key)"
      >{{ t.label }}</button>
    </div>

    <div v-if="loading" v-loading="true" class="list-loading" />
    <div v-else-if="!list.length" class="ws-empty">
      <p class="ws-zh">还没有相关订单，去摄影师大厅逛逛吧</p>
    </div>

    <div v-else class="order-list">
      <article v-for="o in list" :key="o.id" class="order-row" @click="openDetail(o)">
        <div class="o-main">
          <span class="o-title ws-zh">{{ o.packageTitle }}</span>
          <span class="o-meta ws-zh">{{ o.photographerName }} · {{ o.shootDate }} {{ TIME_SLOTS[o.timeSlot] || o.timeSlot }}</span>
          <span class="o-no">{{ o.orderNo }}</span>
        </div>
        <div class="o-side">
          <span class="o-amount">¥{{ fmtPrice(o.totalAmount) }}</span>
          <el-tag :type="statusOf(o.orderStatus).type" effect="plain" round>{{ statusOf(o.orderStatus).label }}</el-tag>
        </div>
      </article>
    </div>

    <el-pagination
      v-if="total > pageSize"
      v-model:current-page="page"
      :total="total"
      :page-size="pageSize"
      layout="prev, pager, next"
      class="list-pager"
      @current-change="load"
    />
  </div>
</template>

<style scoped>
.status-filters {
  display: flex;
  gap: 22px;
  flex-wrap: wrap;
  margin-bottom: 20px;
}
.s-filter {
  padding: 15px 0; /* 触控热区 ≥44px，视觉仍为纯文本 */
  margin: -15px 0;
  border: none;
  background: none;
  font-family: var(--ws-serif);
  font-size: var(--ws-fs-filter);
  letter-spacing: var(--ws-ls-filter);
  color: var(--ws-tertiary);
  cursor: pointer;
}
.s-filter.on {
  color: var(--ws-ink);
}
.list-loading {
  min-height: 240px;
}
.order-list {
  display: flex;
  flex-direction: column;
}
.order-row {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px 4px;
  border-bottom: 0.5px solid var(--ws-hairline);
  cursor: pointer;
}
.o-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}
.o-title {
  font-size: var(--ws-fs-row);
  color: var(--ws-ink);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.o-meta {
  font-size: var(--ws-fs-tag);
  color: var(--ws-secondary);
}
.o-no {
  font-size: var(--ws-fs-caption);
  letter-spacing: var(--ws-ls-caption);
  color: var(--ws-tertiary);
}
.o-side {
  flex: none;
  display: flex;
  align-items: center;
  gap: 14px;
}
.o-amount {
  font-size: var(--ws-fs-row);
  color: var(--ws-ink);
  font-variant-numeric: lining-nums;
}
.list-pager {
  margin-top: 28px;
  justify-content: center;
}
</style>