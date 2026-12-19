<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../../utils/http'
import PageHeader from '../../components/PageHeader.vue'
import OrderStatusTimeline from '../../components/OrderStatusTimeline.vue'
import { fmtPrice, statusOf } from '../../utils/orderStatus'
import { mediaUrl } from '../../utils/url'

const loading = ref(false)
const list = ref([])
const detail = ref(null) // 当前打开的申诉详情（含订单时间线与举证图）

// 仲裁弹窗
const arb = reactive({
  visible: false,
  result: 'REFUND_FULL', // REFUND_FULL 全额退款 / REFUND_PART 部分退款 / REJECT 驳回申诉
  refundAmount: null,
  deductCredit: 0,
  remark: '',
  saving: false,
})

async function load() {
  loading.value = true
  try {
    list.value = (await http.get('admin/disputes')) || []
  } finally {
    loading.value = false
  }
}

async function openDetail(row) {
  detail.value = await http.get(`admin/disputes/${row.id}`)
}

function openArbitrate() {
  Object.assign(arb, { visible: true, result: 'REFUND_FULL', refundAmount: null, deductCredit: 0, remark: '', saving: false })
}

/** 仲裁提交：后端单事务内落仲裁 + 退款 + 必要时释档 + 扣信用分 */
async function submitArbitrate() {
  if (!arb.remark.trim()) {
    ElMessage.warning('请填写仲裁意见')
    return
  }
  if (arb.result === 'REFUND_PART' && !(arb.refundAmount > 0)) {
    ElMessage.warning('部分退款必须填写退款金额')
    return
  }
  arb.saving = true
  try {
    await http.post(`admin/disputes/${detail.value.id}/arbitrate`, {
      result: arb.result,
      refundAmount: arb.result === 'REFUND_PART' ? arb.refundAmount : undefined,
      deductCredit: arb.deductCredit || 0,
      remark: arb.remark,
    })
    ElMessage.success('仲裁已生效')
    arb.visible = false
    detail.value = null
    load()
  } finally {
    arb.saving = false
  }
}

onMounted(load)
</script>

<template>
  <div class="ws-page" v-loading="loading">
    <PageHeader title="纠纷仲裁台" fallback="/admin/dashboard" />

    <div v-if="!list.length && !loading" class="ws-empty"><p class="ws-zh">当前没有待处理的申诉</p></div>

    <div v-else class="dispute-list">
      <article v-for="d in list" :key="d.id" class="d-row" @click="openDetail(d)">
        <div class="d-main">
          <span class="d-title ws-zh">{{ d.disputeType }} · 订单 {{ d.orderNo }}</span>
          <span class="d-meta ws-zh">{{ d.clientName }} 诉 {{ d.photographerName }}</span>
        </div>
        <el-tag :type="d.disputeStatus === 'PENDING' ? 'danger' : 'info'" effect="plain" round>
          {{ d.disputeStatus === 'PENDING' ? '待仲裁' : '已结案' }}
        </el-tag>
      </article>
    </div>

    <!-- 申诉详情抽屉：举证 + 时间线 + 仲裁入口 -->
    <el-drawer :model-value="!!detail" title="申诉详情" size="520px" @close="detail = null">
      <template v-if="detail">
        <section class="dd-section">
          <h3 class="dd-title ws-zh">客户申诉</h3>
          <p class="dd-text ws-zh">{{ detail.description }}</p>
          <div v-if="detail.evidenceUrls?.length" class="dd-evidence">
            <img v-for="(url, i) in detail.evidenceUrls" :key="i" :src="mediaUrl(url)" :alt="`举证 ${i + 1}`" />
          </div>
        </section>

        <section class="dd-section">
          <h3 class="dd-title ws-zh">订单时间线</h3>
          <OrderStatusTimeline :logs="detail.statusLogs || []" />
        </section>

        <section class="dd-section">
          <p class="dd-text ws-zh">订单金额 ¥{{ fmtPrice(detail.totalAmount) }} · 当前状态 {{ statusOf(detail.orderStatus).label }}</p>
          <p class="dd-text ws-zh">摄影师信用分 {{ detail.photographerCredit ?? 100 }}</p>
        </section>

        <el-button v-if="detail.disputeStatus === 'PENDING'" type="primary" class="ws-zh" @click="openArbitrate">作出仲裁</el-button>
      </template>
    </el-drawer>

    <!-- 仲裁弹窗 -->
    <el-dialog v-model="arb.visible" title="仲裁结论" width="480px">
      <el-form label-position="top">
        <el-form-item label="结论">
          <el-radio-group v-model="arb.result">
            <el-radio value="REFUND_FULL" class="ws-zh">全额退款</el-radio>
            <el-radio value="REFUND_PART" class="ws-zh">部分退款</el-radio>
            <el-radio value="REJECT" class="ws-zh">驳回申诉</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="arb.result === 'REFUND_PART'" label="退款金额（元）">
          <el-input-number v-model="arb.refundAmount" :min="0" :precision="2" :controls="false" class="full" />
        </el-form-item>
        <el-form-item v-if="arb.result !== 'REJECT'" label="扣除摄影师信用分">
          <el-input-number v-model="arb.deductCredit" :min="0" :max="40" :controls="false" class="full" />
        </el-form-item>
        <el-form-item label="仲裁意见">
          <el-input v-model="arb.remark" type="textarea" :rows="3" maxlength="300" show-word-limit placeholder="结论依据，双方可见" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="arb.visible = false">取消</el-button>
        <el-button type="primary" :loading="arb.saving" @click="submitArbitrate">提交仲裁</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.dispute-list {
  display: flex;
  flex-direction: column;
}
.d-row {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px 4px;
  border-bottom: 0.5px solid var(--ws-hairline);
  cursor: pointer;
}
.d-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}
.d-title {
  font-size: var(--ws-fs-row);
  color: var(--ws-ink);
}
.d-meta {
  font-size: var(--ws-fs-tag);
  color: var(--ws-tertiary);
}
.dd-section {
  margin-bottom: 24px;
}
.dd-title {
  margin: 0 0 10px;
  font-size: var(--ws-fs-row);
  font-weight: 400;
  color: var(--ws-ink);
}
.dd-text {
  margin: 0 0 8px;
  font-size: var(--ws-fs-tag);
  line-height: 1.7;
  color: var(--ws-secondary);
}
.dd-evidence {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.dd-evidence img {
  width: 96px;
  height: 96px;
  object-fit: cover;
  border-radius: 10px;
}
.full {
  width: 100%;
}
</style>
