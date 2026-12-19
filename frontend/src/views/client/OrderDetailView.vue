<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../../utils/http'
import PageHeader from '../../components/PageHeader.vue'
import OrderStatusTimeline from '../../components/OrderStatusTimeline.vue'
import { fmtPrice, statusOf, TIME_SLOTS } from '../../utils/orderStatus'

const route = useRoute()
const router = useRouter()
const orderId = route.params.id

const loading = ref(false)
const order = ref(null) // 订单详情：套餐快照 + 金额 + 状态 + 时间线日志

// 评价弹窗
const reviewDlg = reactive({ visible: false, rating: 5, tags: '', content: '', submitting: false })
// 申诉弹窗
const disputeDlg = reactive({ visible: false, disputeType: '爽约', description: '', evidenceUrls: '', submitting: false })

const status = computed(() => order.value?.orderStatus || '')
const can = computed(() => ({
  pay: status.value === 'PENDING_PAY',
  cancel: ['PENDING_PAY', 'PENDING_ACCEPT'].includes(status.value),
  select: status.value === 'SELECTING',
  accept: status.value === 'PENDING_ACCEPTANCE',
  review: status.value === 'COMPLETED' && !order.value?.reviewed,
  dispute: ['ACCEPTED', 'SHOT_DONE', 'SELECTING', 'RETOUCHING', 'PENDING_ACCEPTANCE', 'REVISION_REQUESTED'].includes(status.value),
}))

async function load() {
  loading.value = true
  try {
    order.value = await http.get(`client/orders/${orderId}`)
  } finally {
    loading.value = false
  }
}

/** 模拟托管支付 */
async function pay() {
  await http.post(`client/orders/${orderId}/pay`)
  ElMessage.success('托管支付成功，等待摄影师接单')
  load()
}

/** 取消订单：自动释放档期 */
async function cancel() {
  await ElMessageBox.confirm('取消后档期将立即释放，确定取消这单吗？', '取消订单', {
    confirmButtonText: '确定取消',
    cancelButtonText: '再想想',
  })
  await http.post(`client/orders/${orderId}/cancel`)
  ElMessage.success('订单已取消，档期已释放')
  load()
}

/** 提交验收后评价：一单仅评一次 */
async function submitReview() {
  if (!reviewDlg.content.trim()) {
    ElMessage.warning('请写几句这次约拍的感受')
    return
  }
  reviewDlg.submitting = true
  try {
    await http.post(`client/orders/${orderId}/review`, {
      rating: reviewDlg.rating,
      tags: reviewDlg.tags || undefined,
      content: reviewDlg.content,
    })
    ElMessage.success('评价已发布')
    reviewDlg.visible = false
    load()
  } finally {
    reviewDlg.submitting = false
  }
}

/** 发起纠纷申诉：描述 + 举证图（逗号分隔 URL 列表） */
async function submitDispute() {
  if (!disputeDlg.description.trim()) {
    ElMessage.warning('请描述遇到的问题')
    return
  }
  disputeDlg.submitting = true
  try {
    await http.post(`client/orders/${orderId}/disputes`, {
      disputeType: disputeDlg.disputeType,
      description: disputeDlg.description,
      evidenceUrls: disputeDlg.evidenceUrls
        ? disputeDlg.evidenceUrls.split(',').map((s) => s.trim()).filter(Boolean)
        : [],
    })
    ElMessage.success('申诉已提交，平台会尽快介入')
    disputeDlg.visible = false
    load()
  } finally {
    disputeDlg.submitting = false
  }
}

onMounted(load)
</script>

<template>
  <div class="ws-page" v-loading="loading">
    <PageHeader title="订单详情" fallback="/client/orders" />

    <template v-if="order">
      <!-- 金额与套餐快照（下单时刻冻结，摄影师改价不影响） -->
      <section class="ws-panel detail-grid">
        <div class="d-item">
          <span class="d-label ws-zh">订单号</span>
          <span class="d-value ws-zh">{{ order.orderNo }}</span>
        </div>
        <div class="d-item">
          <span class="d-label ws-zh">套餐</span>
          <span class="d-value ws-zh">{{ order.packageTitle }}</span>
        </div>
        <div class="d-item">
          <span class="d-label ws-zh">档期</span>
          <span class="d-value ws-zh">{{ order.shootDate }} {{ TIME_SLOTS[order.timeSlot] || order.timeSlot }}</span>
        </div>
        <div class="d-item">
          <span class="d-label ws-zh">摄影师</span>
          <span class="d-value ws-zh">{{ order.photographerName }}</span>
        </div>
        <div class="d-item">
          <span class="d-label ws-zh">状态</span>
          <el-tag :type="statusOf(order.orderStatus).type" effect="plain" round>{{ statusOf(order.orderStatus).label }}</el-tag>
        </div>
        <div class="d-item">
          <span class="d-label ws-zh">基础价</span>
          <span class="d-value">¥{{ fmtPrice(order.baseAmount) }}</span>
        </div>
        <div class="d-item">
          <span class="d-label ws-zh">加片费</span>
          <span class="d-value">¥{{ fmtPrice(order.extraFee) }}<template v-if="order.extraRetouchCount">（{{ order.extraRetouchCount }} 张）</template></span>
        </div>
        <div class="d-item">
          <span class="d-label ws-zh">合计</span>
          <span class="d-value d-total">¥{{ fmtPrice(order.totalAmount) }}</span>
        </div>
        <div class="d-item">
          <span class="d-label ws-zh">返修</span>
          <span class="d-value ws-zh">已用 {{ order.revisionUsed ?? 0 }} / {{ order.maxRevisionTimes ?? 0 }} 次</span>
        </div>
      </section>

      <!-- 状态操作区：按状态机当前态露出对应动作 -->
      <section class="actions">
        <el-button v-if="can.pay" type="primary" class="ws-zh" @click="pay">模拟托管支付</el-button>
        <el-button v-if="can.cancel" class="ws-zh" @click="cancel">取消订单</el-button>
        <el-button v-if="can.select" type="primary" class="ws-zh" @click="router.push(`/client/orders/${orderId}/select`)">去选片</el-button>
        <el-button v-if="can.accept" type="primary" class="ws-zh" @click="router.push(`/client/orders/${orderId}/select`)">去验收成片</el-button>
        <el-button v-if="can.review" class="ws-zh" @click="reviewDlg.visible = true">评价这单</el-button>
        <el-button v-if="can.dispute" class="ws-zh" @click="disputeDlg.visible = true">发起申诉</el-button>
      </section>

      <!-- 全流程时间线 -->
      <section class="section">
        <h2 class="section-title ws-zh">流转时间线</h2>
        <div class="ws-panel">
          <OrderStatusTimeline :logs="order.statusLogs || []" />
        </div>
      </section>
    </template>

    <!-- 评价弹窗 -->
    <el-dialog v-model="reviewDlg.visible" title="评价这次约拍" width="440px">
      <el-form label-position="top">
        <el-form-item label="星级">
          <el-rate v-model="reviewDlg.rating" />
        </el-form-item>
        <el-form-item label="标签">
          <el-input v-model="reviewDlg.tags" placeholder="如：出片快,会引导,构图好" />
        </el-form-item>
        <el-form-item label="评价内容">
          <el-input v-model="reviewDlg.content" type="textarea" :rows="3" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reviewDlg.visible = false">取消</el-button>
        <el-button type="primary" :loading="reviewDlg.submitting" @click="submitReview">发布评价</el-button>
      </template>
    </el-dialog>

    <!-- 申诉弹窗 -->
    <el-dialog v-model="disputeDlg.visible" title="发起申诉" width="480px">
      <el-form label-position="top">
        <el-form-item label="问题类型">
          <el-select v-model="disputeDlg.disputeType">
            <el-option label="摄影师爽约" value="爽约" />
            <el-option label="逾期交付" value="逾期交付" />
            <el-option label="成片严重不符" value="成片严重不符" />
            <el-option label="其他" value="其他" />
          </el-select>
        </el-form-item>
        <el-form-item label="问题描述">
          <el-input v-model="disputeDlg.description" type="textarea" :rows="4" maxlength="500" show-word-limit placeholder="发生了什么，期望怎么处理" />
        </el-form-item>
        <el-form-item label="举证图链接">
          <el-input v-model="disputeDlg.evidenceUrls" type="textarea" :rows="2" placeholder="/uploads/evidence/xxx.jpg" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="disputeDlg.visible = false">取消</el-button>
        <el-button type="primary" :loading="disputeDlg.submitting" @click="submitDispute">提交申诉</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.detail-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 18px;
}
.d-item {
  display: flex;
  flex-direction: column;
  gap: 5px;
}
.d-label {
  font-size: var(--ws-fs-caption);
  letter-spacing: var(--ws-ls-caption);
  color: var(--ws-tertiary);
}
.d-value {
  font-size: var(--ws-fs-row);
  color: var(--ws-ink);
  font-variant-numeric: lining-nums;
}
.d-total {
  font-size: var(--ws-fs-figure);
}
.actions {
  margin-top: 20px;
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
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
</style>