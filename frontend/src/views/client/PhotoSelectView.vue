<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../../utils/http'
import PageHeader from '../../components/PageHeader.vue'
import WatermarkPhotoCard from '../../components/WatermarkPhotoCard.vue'
import { fmtPrice } from '../../utils/orderStatus'
import { apiUrl, mediaUrl } from '../../utils/url'

const route = useRoute()
const orderId = route.params.id

const loading = ref(false)
const order = ref(null) // 订单快照：含精修张数 M、加修单价 P、状态
const photos = ref([]) // [{ id, photoName, previewUrl, phase, selected, remark, revisionRound }]
const submitting = ref(false)
const revising = ref(false)
const revisionOpinion = ref('')

// 防白嫖：预览图走后端水印 URL；原图仅在 COMPLETED 后经鉴权接口下载
const isSelectPhase = computed(() => order.value?.orderStatus === 'SELECTING')
const isAcceptPhase = computed(() => ['PENDING_ACCEPTANCE', 'REVISION_REQUESTED'].includes(order.value?.orderStatus))
const isCompleted = computed(() => order.value?.orderStatus === 'COMPLETED')

const picked = computed(() => photos.value.filter((p) => p.selected))

// 超额加片费自动核算：N>M 时 (N-M)×P，前端只展示，后端落库前会重算
const includedCount = computed(() => order.value?.retouchCount ?? 0)
const extraCount = computed(() => Math.max(0, picked.value.length - includedCount.value))
const extraFee = computed(() => extraCount.value * (order.value?.extraPrice ?? 0))

async function load() {
  loading.value = true
  try {
    const [o, list] = await Promise.all([
      http.get(`client/orders/${orderId}`),
      http.get(`client/orders/${orderId}/photos`),
    ])
    order.value = o
    photos.value = (list || []).map((p) => ({ ...p, selected: !!p.selected, remark: p.remark || '' }))
  } finally {
    loading.value = false
  }
}

function toggle(photo) {
  if (!isSelectPhase.value) return
  photo.selected = !photo.selected
}

/** 提交选片：超套时先弹加修费明细二次确认 */
async function submitSelection() {
  if (!picked.value.length) {
    ElMessage.warning('请至少勾选一张需要精修的底片')
    return
  }
  if (extraCount.value > 0) {
    await ElMessageBox.confirm(
      `超出套餐 ${extraCount.value} 张，加修费 ¥${fmtPrice(extraFee.value)}（¥${fmtPrice(order.value.extraPrice)}/张），确认后进入精修`,
      '加片费用确认',
      { confirmButtonText: '确认并补款', cancelButtonText: '返回调整' }
    )
  }
  submitting.value = true
  try {
    await http.post(`client/orders/${orderId}/selection`, {
      photoIds: picked.value.map((p) => p.id),
      remarks: Object.fromEntries(picked.value.filter((p) => p.remark).map((p) => [p.id, p.remark])),
    })
    ElMessage.success('选片已提交，进入精修阶段')
    load()
  } finally {
    submitting.value = false
  }
}

/** 确认验收：解锁无水印原图下载 */
async function accept() {
  await ElMessageBox.confirm('确认验收后将结算并解锁无水印原图下载，确定满意吗？', '确认验收', {
    confirmButtonText: '确认验收',
    cancelButtonText: '再看看',
  })
  submitting.value = true
  try {
    await http.post(`client/orders/${orderId}/accept`)
    ElMessage.success('验收完成，原图下载已解锁')
    load()
  } finally {
    submitting.value = false
  }
}

/** 发起返修：受 maxRevisionTimes 上限约束 */
async function requestRevision() {
  if (!revisionOpinion.value.trim()) {
    ElMessage.warning('请写明需要调整的地方')
    return
  }
  revising.value = true
  try {
    await http.post(`client/orders/${orderId}/revision`, {
      photoIds: picked.value.length ? picked.value.map((p) => p.id) : undefined,
      opinion: revisionOpinion.value,
    })
    ElMessage.success('返修意见已提交')
    revisionOpinion.value = ''
    load()
  } finally {
    revising.value = false
  }
}

/** 鉴权下载：仅 COMPLETED 后可用，走鉴权接口而非静态直链 */
function download(photo) {
  window.open(apiUrl(`orders/${orderId}/photos/${photo.id}/download`), '_blank')
}

onMounted(load)
</script>

<template>
  <div class="ws-page" v-loading="loading">
    <PageHeader
      :title="isSelectPhase ? '在线选片' : '成片验收'"
      :fallback="`/client/orders/${orderId}`"
    />

    <template v-if="order">
      <!-- 照片网格：选片阶段可勾选并填单张修图要求 -->
      <div v-if="photos.length" class="photo-grid">
        <WatermarkPhotoCard
          v-for="p in photos"
          :key="p.id"
          :src="mediaUrl(p.previewUrl)"
          :name="p.photoName"
          :selected="p.selected"
          :selectable="isSelectPhase"
          v-model:remark="p.remark"
          @toggle="toggle(p)"
        />
      </div>
      <div v-else class="ws-empty"><p class="ws-zh">摄影师还没有上传照片</p></div>

      <!-- 选片结算条 -->
      <div v-if="isSelectPhase && photos.length" class="settle ws-panel">
        <p class="settle-line ws-zh">
          已选 {{ picked.length }} 张 / 套餐含 {{ includedCount }} 张
          <template v-if="extraCount > 0">
            · 超出 {{ extraCount }} 张，加修费 <span class="settle-fee">¥{{ fmtPrice(extraFee) }}</span>
          </template>
        </p>
        <el-button type="primary" :loading="submitting" class="ws-zh" @click="submitSelection">
          {{ extraCount > 0 ? '确认加片并提交' : '提交选片' }}
        </el-button>
      </div>

      <!-- 验收操作条 -->
      <div v-if="isAcceptPhase" class="settle ws-panel">
        <el-input
          v-model="revisionOpinion"
          type="textarea"
          :rows="2"
          maxlength="300"
          placeholder="不满意的话，写清楚要改哪里（返修用）"
          class="revision-input"
        />
        <div class="settle-btns">
          <el-button type="primary" :loading="submitting" class="ws-zh" @click="accept">确认验收</el-button>
          <el-button :loading="revising" class="ws-zh" :disabled="(order.maxRevisionTimes ?? 0) - (order.revisionUsed ?? 0) <= 0" @click="requestRevision">
            申请返修（剩 {{ (order.maxRevisionTimes ?? 0) - (order.revisionUsed ?? 0) }} 次）
          </el-button>
        </div>
      </div>

      <!-- 已完成：原图下载列表 -->
      <div v-if="isCompleted" class="download-list">
        <button v-for="p in photos" :key="p.id" type="button" class="dl-row ws-zh" @click="download(p)">
          <span>{{ p.photoName }}</span>
          <span class="dl-hint">下载</span>
        </button>
      </div>
    </template>
  </div>
</template>

<style scoped>

.photo-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(160px, 1fr));
  gap: 14px;
}
.settle {
  margin-top: 22px;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 16px;
}
.settle-line {
  flex: 1;
  margin: 0;
  font-size: var(--ws-fs-row);
  color: var(--ws-ink);
  font-variant-numeric: lining-nums;
}
.settle-fee {
  color: var(--ws-halo); /* 费用强调用唯一青色 */
}
.revision-input {
  flex: 1;
  min-width: 240px;
}
.settle-btns {
  display: flex;
  gap: 12px;
}
.download-list {
  margin-top: 22px;
  display: flex;
  flex-direction: column;
}
.dl-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  min-height: var(--ws-row-height);
  padding: 8px 4px;
  border: none;
  border-bottom: 0.5px solid var(--ws-hairline);
  background: none;
  font-family: var(--ws-serif);
  font-size: var(--ws-fs-row);
  color: var(--ws-ink);
  cursor: pointer;
}
.dl-hint {
  font-size: var(--ws-fs-caption);
  letter-spacing: var(--ws-ls-caption);
  color: var(--ws-halo);
}
</style>
