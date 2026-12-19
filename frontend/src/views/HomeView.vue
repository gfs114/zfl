<script setup>
import { computed, onMounted, onUnmounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import http from '../utils/http'
import silent from '../utils/silentHttp'
import HaloWindow from '../components/HaloWindow.vue'
import { fmtPrice } from '../utils/orderStatus'
import { getLenis } from '../utils/lenis'
import { mediaUrl } from '../utils/url'

const route = useRoute()
const router = useRouter()

// ---- 筛选与大厅数据（功能逻辑保持不变） ----
const filters = reactive({ city: '', styleTag: '', minPrice: null, maxPrice: null, keyword: '' })
const styleOptions = ['日系', '胶片', '情绪', '古风', '毕业季', '情侣']
const cityOptions = ['福州', '厦门', '杭州']

const loading = ref(false)
const list = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = 12

// 顶栏全局搜索经 query 进入：同步到筛选关键词并重新加载
watch(
  () => route.query.keyword,
  (kw) => {
    filters.keyword = typeof kw === 'string' ? kw : ''
    if (page.value !== 1) page.value = 1
    load()
  }
)

// 顶栏「风格」下拉经 query 进入：同步风格筛选并重新加载
watch(
  () => route.query.style,
  (tag) => {
    filters.styleTag = typeof tag === 'string' ? tag : ''
    if (page.value !== 1) page.value = 1
    load()
  }
)

// 首屏窗景：取第一位摄影师的封面作品做真实窗景，无数据时保留渐变模拟
const heroImage = computed(() => mediaUrl(list.value[0]?.coverUrl || ''))

async function load() {
  loading.value = true
  try {
    const data = await http.get('photographers', {
      params: {
        page: page.value,
        pageSize,
        city: filters.city || undefined,
        styleTag: filters.styleTag || undefined,
        minPrice: filters.minPrice ?? undefined,
        maxPrice: filters.maxPrice ?? undefined,
      },
    })
    list.value = data.records || data.list || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  load()
}

function reset() {
  Object.assign(filters, { city: '', styleTag: '', minPrice: null, maxPrice: null })
  search()
}

function openDetail(item) {
  router.push(`/photographer/${item.id}`)
}

// ---- 增强板块：本周可约 + 口碑墙（契约外接口走静默请求器，无数据时整块隐藏） ----
const weekly = ref([])
const reviews = ref([])

async function loadWeekly() {
  const data = await silent.get('photographers', { params: { page: 1, pageSize: 8, availableWithin: 7 } })
  weekly.value = data?.records || data?.list || []
}

async function loadReviews() {
  const data = await silent.get('reviews/recent', { params: { size: 12 } })
  reviews.value = Array.isArray(data) ? data : data?.records || []
}

/** 日期短写：2026-12-20 → 12月20日 */
function shortDate(d) {
  return d ? `${Number(d.slice(5, 7))}月${Number(d.slice(8, 10))}日` : ''
}

// ---- 分层视差与「推窗」编排（scroll-craft：分层 hero + 单一编排高潮） ----
// 性能纪律：滚动回调只写 transform/opacity，不做任何布局读取
const heroRef = ref(null)
const skyRef = ref(null)
const glowRef = ref(null)
const windowRef = ref(null)
const titleRef = ref(null)
const subRef = ref(null)
const barRef = ref(null)
const hallRef = ref(null)

let heroH = 1 // 首屏高度缓存：仅在挂载与 resize 时测量
let onScroll = null
let hallObserver = null
const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches

function measureHero() {
  heroH = heroRef.value?.offsetHeight || window.innerHeight || 1
}

function bindScroll() {
  if (reducedMotion) return // 尊重减弱动态偏好：静态分层保留，不做视差
  const lenis = getLenis()
  if (!lenis) return

  onScroll = ({ scroll }) => {
    // p: 首屏滚动进度 0→1，超过首屏后恒为 1
    const p = Math.min(1, Math.max(0, scroll / (heroH * 0.85)))
    if (skyRef.value) skyRef.value.style.transform = `translate3d(0, ${p * 48}px, 0)`
    if (glowRef.value) {
      glowRef.value.style.transform = `translate3d(0, ${p * 110}px, 0)`
      glowRef.value.style.opacity = String(1 - p * 0.55)
    }
    // 签名时刻：圆窗随滚动推开——放大并微沉，光环辉光渐强
    if (windowRef.value) {
      windowRef.value.style.transform = `translate3d(0, ${p * 170}px, 0) scale(${1 + p * 0.14})`
    }
    if (titleRef.value) {
      titleRef.value.style.transform = `translate3d(0, ${p * 250}px, 0)`
      titleRef.value.style.opacity = String(Math.max(0, 1 - p * 1.25))
    }
    if (subRef.value) {
      subRef.value.style.transform = `translate3d(0, ${p * 230}px, 0)`
      subRef.value.style.opacity = String(Math.max(0, 1 - p * 1.35))
    }
    if (barRef.value) {
      barRef.value.style.transform = `translate3d(0, ${p * 120}px, 0)`
      barRef.value.style.opacity = String(Math.max(0, 1 - p * 1.1))
    }
  }
  lenis.on('scroll', onScroll)
}

function bindHallReveal() {
  if (reducedMotion) return
  // 大厅入场只编排一次（IntersectionObserver 触发后即断开，不反复）
  hallObserver = new IntersectionObserver(
    (entries) => {
      if (entries[0]?.isIntersecting) {
        hallRef.value?.classList.add('hall-revealed')
        hallObserver?.disconnect()
      }
    },
    { threshold: 0.08 }
  )
  if (hallRef.value) hallObserver.observe(hallRef.value)
}

onMounted(() => {
  measureHero()
  window.addEventListener('resize', measureHero)
  bindScroll()
  bindHallReveal()
  load()
  loadWeekly()
  loadReviews()
})

onUnmounted(() => {
  window.removeEventListener('resize', measureHero)
  if (onScroll) getLenis()?.off('scroll', onScroll)
  hallObserver?.disconnect()
})
</script>

<template>
  <div class="home">
    <!-- 分层首屏：远空 → 落日光晕 → 圆窗主体 → 标题前景，滚动时各层差速 -->
    <section ref="heroRef" class="hero">
      <div ref="skyRef" class="plane plane-sky" aria-hidden="true"></div>
      <div ref="glowRef" class="plane plane-glow" aria-hidden="true"></div>

      <div class="hero-inner">
        <div ref="windowRef" class="hero-window">
          <HaloWindow :diameter="280" variant="coast" :image="heroImage" image-alt="摄影师代表作品" />
        </div>
        <h1 ref="titleRef" class="hero-title ws-zh">找到属于你的那束光</h1>
        <p ref="subRef" class="hero-sub ws-zh">毕业照、写真、情侣跟拍、汉服胶片——独立摄影师的档期与交付，都在一处</p>

        <div ref="barRef" class="filter-bar">
          <el-select v-model="filters.city" placeholder="城市" clearable class="f-city">
            <el-option v-for="c in cityOptions" :key="c" :label="c" :value="c" />
          </el-select>
          <el-select v-model="filters.styleTag" placeholder="风格" clearable class="f-style">
            <el-option v-for="s in styleOptions" :key="s" :label="s" :value="s" />
          </el-select>
          <el-input-number v-model="filters.minPrice" :min="0" :controls="false" placeholder="最低价" class="f-price" />
          <span class="price-dash">–</span>
          <el-input-number v-model="filters.maxPrice" :min="0" :controls="false" placeholder="最高价" class="f-price" />
          <el-button type="primary" class="f-search ws-zh" @click="search">筛选</el-button>
          <el-button text class="f-reset ws-zh" @click="reset">重置</el-button>
        </div>
      </div>
    </section>

    <!-- 摄影师大厅：滚动进入视口时整体浮现一次 -->
    <section ref="hallRef" class="ws-page hall">
      <!-- 本周可约：未来 7 天有空档的摄影师，横向滚动条 -->
      <div v-if="weekly.length" class="weekly">
        <h2 class="block-title ws-zh">本周可约</h2>
        <div class="rail">
          <button v-for="p in weekly" :key="p.id" type="button" class="w-card" @click="openDetail(p)">
            <img v-if="p.coverUrl" :src="mediaUrl(p.coverUrl)" :alt="p.nickname" class="w-cover" />
            <span v-else class="w-cover w-fallback ws-zh">{{ (p.nickname || '摄')[0] }}</span>
            <span class="w-name ws-zh">{{ p.nickname }}</span>
            <span class="w-meta ws-zh">{{ p.city }}<template v-if="p.nextAvailableDate"> · 最早 {{ shortDate(p.nextAvailableDate) }}</template></span>
          </button>
        </div>
      </div>

      <div v-if="loading" v-loading="true" class="hall-loading" element-loading-text="正在冲洗照片…" />
      <div v-else-if="!list.length" class="ws-empty">
        <p class="ws-zh">这个条件下暂时没有摄影师，换个城市或风格试试</p>
      </div>
      <div v-else class="photo-grid">
        <article v-for="p in list" :key="p.id" class="p-card" @click="openDetail(p)">
          <div class="p-cover">
            <img v-if="p.coverUrl" :src="mediaUrl(p.coverUrl)" :alt="p.nickname" loading="lazy" />
            <HaloWindow v-else :diameter="220" variant="glen" :halo="false" class="p-cover-fallback" />
          </div>
          <div class="p-body">
            <div class="p-line1">
              <span class="p-name ws-zh">{{ p.nickname }}</span>
              <span class="p-city ws-zh">{{ p.city }}</span>
            </div>
            <p class="p-tags">{{ (p.styleTags || '').split(',').filter(Boolean).join(' · ') }}</p>
            <div class="p-line2">
              <span class="p-score">★ {{ Number(p.avgRating ?? 5).toFixed(1) }}</span>
              <span class="p-orders ws-zh">成交 {{ p.completedOrders ?? 0 }} 单</span>
              <span v-if="p.minPrice != null" class="p-price">¥{{ fmtPrice(p.minPrice) }} 起</span>
            </div>
          </div>
        </article>
      </div>
      <el-pagination
        v-if="total > pageSize"
        v-model:current-page="page"
        :total="total"
        :page-size="pageSize"
        layout="prev, pager, next"
        class="hall-pager"
        @current-change="load"
      />

      <!-- 口碑墙：已完成订单的真实评价，横向滚动 -->
      <div v-if="reviews.length" class="reviews">
        <h2 class="block-title ws-zh">客户口碑</h2>
        <div class="rail">
          <figure v-for="(r, i) in reviews" :key="i" class="r-card">
            <div class="r-head">
              <span class="r-stars" aria-label="评分">{{ '★'.repeat(r.rating || 5) }}</span>
              <span v-if="r.tags" class="r-tags">{{ r.tags.split(',').join(' · ') }}</span>
            </div>
            <blockquote class="r-content ws-zh">{{ r.content }}</blockquote>
            <figcaption class="r-meta ws-zh">{{ r.clientName }} · 约拍 {{ r.photographerName }}</figcaption>
          </figure>
        </div>
      </div>
    </section>
  </div>
</template>

<style scoped>
/* ---- 分层首屏 ---- */
.hero {
  position: relative;
  min-height: 100svh;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: clip; /* clip 而非 hidden：不破坏内部 sticky */
  padding: calc(64px + 24px) var(--ws-margin) 48px;
}
/* 远层：暮色天幕（移动最慢） */
.plane-sky {
  position: absolute;
  inset: -60px 0;
  background:
    linear-gradient(180deg, rgba(10, 24, 32, 0) 55%, var(--ws-canvas) 96%),
    linear-gradient(180deg, #16303F 0%, #234356 52%, #15313F 100%);
  will-change: transform;
}
/* 中层：落日光晕（中速，渐隐） */
.plane-glow {
  position: absolute;
  inset: -40px 0 30%;
  background: radial-gradient(80% 55% at 50% 30%, rgba(233, 180, 138, 0.65) 0%, rgba(192, 138, 143, 0.35) 38%, rgba(92, 78, 96, 0) 72%);
  will-change: transform, opacity;
}
.hero-inner {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
}
.hero-window {
  will-change: transform;
}
.hero-title {
  margin: 32px 0 0;
  font-size: var(--ws-fs-display);
  font-weight: 400;
  line-height: var(--ws-lh-display);
  color: var(--ws-ink);
  will-change: transform, opacity;
}
.hero-sub {
  margin: 10px 0 0;
  max-width: 560px;
  font-size: var(--ws-fs-place);
  color: var(--ws-secondary);
  will-change: transform, opacity;
}

/* 筛选条：单层玻璃，不用卡片叠卡片 */
.filter-bar {
  margin-top: 28px;
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  align-items: center;
  gap: 12px;
  padding: 14px 18px;
  border-radius: var(--ws-r-sheet);
  border: 0.5px solid var(--ws-glass-stroke);
  background: var(--ws-glass);
  backdrop-filter: blur(20px);
  will-change: transform, opacity;
}
.f-city { width: 120px; }
.f-style { width: 120px; }
.f-price { width: 110px; }
.price-dash { color: var(--ws-tertiary); }
.f-search { font-family: var(--ws-serif); }

/* ---- 大厅 ---- */
.hall {
  padding-top: 40px;
}
/* 入场编排：一次浮起，触发后保持终态 */
.hall .photo-grid,
.hall .ws-empty {
  opacity: 0;
  transform: translate3d(0, 26px, 0);
  transition: opacity 700ms ease, transform 700ms ease;
}
.hall.hall-revealed .photo-grid,
.hall.hall-revealed .ws-empty {
  opacity: 1;
  transform: none;
}
.hall-loading {
  min-height: 320px;
}
.photo-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  gap: var(--ws-grid-gap);
}
.p-card {
  border-radius: var(--ws-r-sheet);
  border: 0.5px solid var(--ws-glass-stroke);
  background: var(--ws-glass);
  overflow: hidden;
  cursor: pointer;
  transition: transform var(--ws-press-duration);
}
.p-card:active {
  transform: scale(0.98);
}
.p-cover {
  aspect-ratio: 4 / 3;
  overflow: hidden;
  background: var(--ws-field);
  display: grid;
  place-items: center;
}
.p-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}
.p-cover-fallback {
  transform: scale(0.8);
}
.p-body {
  padding: 14px 16px 16px;
}
.p-line1 {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
}
.p-name {
  font-size: var(--ws-fs-row);
  color: var(--ws-ink);
}
.p-city {
  font-size: var(--ws-fs-caption);
  letter-spacing: var(--ws-ls-caption);
  color: var(--ws-tertiary);
}
.p-tags {
  margin: 4px 0 0;
  font-size: var(--ws-fs-tag);
  letter-spacing: var(--ws-ls-tag);
  color: var(--ws-tertiary);
}
.p-line2 {
  margin-top: 10px;
  display: flex;
  align-items: baseline;
  gap: 12px;
}
.p-score {
  font-size: var(--ws-fs-tag);
  color: var(--ws-secondary);
  font-variant-numeric: lining-nums;
}
.p-orders {
  font-size: var(--ws-fs-caption);
  color: var(--ws-tertiary);
}
.p-price {
  margin-left: auto;
  font-size: var(--ws-fs-row);
  color: var(--ws-ink);
  font-variant-numeric: lining-nums;
}
.hall-pager {
  margin-top: 32px;
  justify-content: center;
}

/* ---- 本周可约与口碑墙：横滚轨道共用 ---- */
.weekly {
  margin-bottom: 36px;
}
.reviews {
  margin-top: 40px;
}
.block-title {
  margin: 0 0 16px;
  font-size: var(--ws-fs-figure);
  font-weight: 400;
  color: var(--ws-ink);
}
.rail {
  display: flex;
  gap: 14px;
  overflow-x: auto;
  padding-bottom: 8px;
  scroll-snap-type: x mandatory;
}
.rail > * {
  scroll-snap-align: start;
  flex: none;
}

.w-card {
  width: 150px;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 6px;
  padding: 12px;
  border-radius: var(--ws-r-sheet);
  border: 0.5px solid var(--ws-glass-stroke);
  background: var(--ws-glass);
  font-family: var(--ws-serif);
  text-align: left;
  cursor: pointer;
  transition: transform var(--ws-press-duration);
}
.w-card:active {
  transform: scale(0.97);
}
.w-cover {
  width: 100%;
  aspect-ratio: 1;
  border-radius: 12px;
  object-fit: cover;
  display: block;
}
.w-fallback {
  display: grid;
  place-items: center;
  background: var(--ws-field);
  color: var(--ws-initial);
  font-size: 30px;
  border: 1px solid var(--ws-hairline);
}
.w-name {
  font-size: var(--ws-fs-tile-title);
  color: var(--ws-ink);
}
.w-meta {
  font-size: var(--ws-fs-caption);
  letter-spacing: var(--ws-ls-caption);
  color: var(--ws-tertiary);
}

.r-card {
  margin: 0;
  width: 260px;
  padding: 16px 18px;
  border-radius: var(--ws-r-sheet);
  border: 0.5px solid var(--ws-glass-stroke);
  background: var(--ws-glass);
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.r-head {
  display: flex;
  align-items: baseline;
  gap: 10px;
}
.r-stars {
  font-size: var(--ws-fs-tag);
  letter-spacing: 2px;
  color: var(--ws-halo); /* 星级是本板块唯一强调色 */
}
.r-tags {
  font-size: var(--ws-fs-caption);
  letter-spacing: var(--ws-ls-caption);
  color: var(--ws-tertiary);
}
.r-content {
  margin: 0;
  font-size: var(--ws-fs-tag);
  line-height: 1.7;
  color: var(--ws-secondary);
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.r-meta {
  font-size: var(--ws-fs-caption);
  letter-spacing: var(--ws-ls-caption);
  color: var(--ws-tertiary);
}

/* 减弱动态偏好：一切入场/视差保持静态终态 */
@media (prefers-reduced-motion: reduce) {
  .hall .photo-grid,
  .hall .ws-empty {
    opacity: 1;
    transform: none;
    transition: none;
  }
}
</style>
