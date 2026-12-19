<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import http from '../utils/http'
import { getToken } from '../utils/auth'
import PageHeader from '../components/PageHeader.vue'
import SlotCalendarPicker from '../components/SlotCalendarPicker.vue'
import { fmtPrice } from '../utils/orderStatus'
import { mediaUrl } from '../utils/url'

const route = useRoute()
const router = useRouter()
const photographerId = route.params.id

const loading = ref(false)
const profile = ref(null) // 摄影师档案
const packages = ref([]) // 在售套餐
const slots = ref([]) // 未来 30 天档期

// 下单表单：套餐 + 时段 + 备注
const orderForm = reactive({ packageId: null, shootDate: '', timeSlot: '', remark: '' })
const submitting = ref(false)

const pickedPackage = computed(() => packages.value.find((p) => p.id === orderForm.packageId) || null)

async function load() {
  loading.value = true
  try {
    const [detail, slotData] = await Promise.all([
      http.get(`photographers/${photographerId}`),
      http.get(`photographers/${photographerId}/slots`),
    ])
    profile.value = detail.profile || detail
    packages.value = detail.packages || []
    slots.value = slotData || []
  } finally {
    loading.value = false
  }
}

function onSlotPick({ shootDate, timeSlot }) {
  orderForm.shootDate = shootDate
  orderForm.timeSlot = timeSlot
}

async function submitOrder() {
  if (!getToken()) {
    ElMessage.warning('请先登录后再预约')
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  if (!orderForm.packageId) {
    ElMessage.warning('请先选择一个约拍套餐')
    return
  }
  if (!orderForm.shootDate || !orderForm.timeSlot) {
    ElMessage.warning('请在日历中选择一个可约时段')
    return
  }
  submitting.value = true
  try {
    const data = await http.post('orders', {
      packageId: orderForm.packageId,
      shootDate: orderForm.shootDate,
      timeSlot: orderForm.timeSlot,
      remark: orderForm.remark || undefined,
    })
    ElMessage.success('预约单已创建，请完成托管支付')
    router.push(`/client/orders/${data.orderId ?? data}`)
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="ws-page" v-loading="loading">
    <PageHeader :title="profile?.nickname || '摄影师详情'" />

    <template v-if="profile">
      <!-- 档案区：头像 + 城市/风格 + 简介 + 器材 + 口碑 -->
      <section class="profile ws-panel">
        <img v-if="profile.avatarUrl" :src="mediaUrl(profile.avatarUrl)" :alt="profile.nickname" class="avatar" />
        <div v-else class="avatar avatar-fallback ws-zh">{{ (profile.nickname || '摄')[0] }}</div>
        <div class="profile-main">
          <p class="locale ws-zh">{{ profile.city }}<template v-if="profile.styleTags"> · {{ (profile.styleTags || '').split(',').join(' · ') }}</template></p>
          <p class="bio ws-zh">{{ profile.bio || '这位摄影师还没有写下介绍。' }}</p>
          <p v-if="profile.equipmentDesc" class="gear ws-zh">器材 · {{ profile.equipmentDesc }}</p>
          <div class="rep">
            <span class="rep-item">★ {{ Number(profile.avgRating ?? 5).toFixed(1) }}</span>
            <span class="rep-item ws-zh">成交 {{ profile.completedOrders ?? 0 }} 单</span>
            <span class="rep-item ws-zh">信用 {{ profile.creditScore ?? 100 }}</span>
          </div>
        </div>
      </section>

      <!-- 作品集 -->
      <section v-if="profile.portfolioUrls?.length" class="section">
        <h2 class="section-title ws-zh">作品集</h2>
        <div class="works">
          <img v-for="(url, i) in profile.portfolioUrls" :key="i" :src="mediaUrl(url)" :alt="`${profile.nickname} 作品 ${i + 1}`" loading="lazy" />
        </div>
      </section>

      <!-- 套餐选择 -->
      <section class="section">
        <h2 class="section-title ws-zh">约拍套餐</h2>
        <div v-if="packages.length" class="pkg-list">
          <button
            v-for="p in packages"
            :key="p.id"
            type="button"
            class="pkg"
            :class="{ 'pkg-on': orderForm.packageId === p.id }"
            @click="orderForm.packageId = p.id"
          >
            <span class="pkg-title ws-zh">{{ p.title }}</span>
            <span class="pkg-meta ws-zh">{{ p.styleTag }} · {{ p.durationHours }} 小时 · 精修 {{ p.retouchCount }} 张</span>
            <span class="pkg-meta ws-zh">加修 ¥{{ fmtPrice(p.extraPrice) }}/张 · 免费返修 {{ p.maxRevisionTimes }} 次</span>
            <span class="pkg-price">¥{{ fmtPrice(p.price) }}</span>
          </button>
        </div>
        <div v-else class="ws-empty"><p class="ws-zh">摄影师还没有在售套餐</p></div>
      </section>

      <!-- 档期选择 -->
      <section class="section">
        <h2 class="section-title ws-zh">选择档期</h2>
        <SlotCalendarPicker :slots="slots" @select="onSlotPick" />
      </section>

      <!-- 下单栏 -->
      <section class="section">
        <div class="order-bar ws-panel">
          <div class="order-summary">
            <p class="sum-line ws-zh">
              {{ pickedPackage ? pickedPackage.title : '未选套餐' }}
              <template v-if="orderForm.shootDate"> · {{ orderForm.shootDate }} {{ orderForm.timeSlot === 'MORNING' ? '上午' : '下午' }}</template>
            </p>
            <p v-if="pickedPackage" class="sum-price">¥{{ fmtPrice(pickedPackage.price) }}</p>
          </div>
          <el-input v-model="orderForm.remark" placeholder="拍摄需求备注" class="order-remark" />
          <el-button type="primary" size="large" class="order-submit ws-zh" :loading="submitting" @click="submitOrder">
            提交预约
          </el-button>
        </div>
      </section>
    </template>
  </div>
</template>

<style scoped>
.profile {
  display: flex;
  gap: 20px;
  align-items: flex-start;
}
.avatar {
  flex: none;
  width: 88px;
  height: 88px;
  border-radius: var(--ws-r-pill);
  object-fit: cover;
}
.avatar-fallback {
  display: grid;
  place-items: center;
  background: var(--ws-field);
  color: var(--ws-initial);
  font-size: 32px;
  border: 1px solid var(--ws-hairline);
}
.profile-main {
  min-width: 0;
}
.locale {
  margin: 0 0 10px;
  font-size: var(--ws-fs-tag);
  letter-spacing: var(--ws-ls-tag);
  color: var(--ws-secondary);
}
.bio {
  margin: 0;
  font-size: var(--ws-fs-body);
  color: var(--ws-text);
}
.gear {
  margin: 10px 0 0;
  font-size: var(--ws-fs-tag);
  letter-spacing: var(--ws-ls-tag);
  color: var(--ws-tertiary);
}
.rep {
  margin-top: 12px;
  display: flex;
  gap: 18px;
}
.rep-item {
  font-size: var(--ws-fs-filter);
  color: var(--ws-secondary);
  font-variant-numeric: lining-nums;
}

.section {
  margin-top: var(--ws-section-gap);
}
.section-title {
  margin: 0 0 16px;
  font-size: var(--ws-fs-figure);
  font-weight: 400;
  color: var(--ws-ink);
}
.works {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(160px, 1fr));
  gap: 12px;
}
.works img {
  width: 100%;
  aspect-ratio: 1;
  object-fit: cover;
  border-radius: 12px;
  display: block;
}

.pkg-list {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 14px;
}
.pkg {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 6px;
  padding: 18px;
  text-align: left;
  border-radius: var(--ws-r-sheet);
  border: 0.5px solid var(--ws-glass-stroke);
  background: var(--ws-glass);
  font-family: var(--ws-serif);
  cursor: pointer;
  transition: transform var(--ws-press-duration);
}
.pkg:active {
  transform: scale(0.98);
}
/* 选中套餐只加青色细环 */
.pkg-on {
  border-color: var(--ws-halo);
  box-shadow: 0 0 8px rgba(141, 212, 233, 0.3);
}
.pkg-title {
  font-size: var(--ws-fs-row);
  color: var(--ws-ink);
}
.pkg-meta {
  font-size: var(--ws-fs-tag);
  color: var(--ws-tertiary);
}
.pkg-price {
  margin-top: 6px;
  font-size: var(--ws-fs-figure);
  color: var(--ws-ink);
  font-variant-numeric: lining-nums;
}

.order-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 16px;
}
.order-summary {
  flex: 1;
  min-width: 200px;
}
.sum-line {
  margin: 0;
  font-size: var(--ws-fs-row);
  color: var(--ws-ink);
}
.sum-price {
  margin: 4px 0 0;
  font-size: var(--ws-fs-figure);
  color: var(--ws-ink);
  font-variant-numeric: lining-nums;
}
.order-remark {
  flex: 2;
  min-width: 220px;
}
.order-submit {
  font-family: var(--ws-serif);
}
</style>
