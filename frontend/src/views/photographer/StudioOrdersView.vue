<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../../utils/http'
import PageHeader from '../../components/PageHeader.vue'
import { fmtPrice, statusOf, TIME_SLOTS } from '../../utils/orderStatus'
import { getToken } from '../../utils/auth'

const router = useRouter()
const loading = ref(false)
const list = ref([])
const activeTab = ref('')

const tabs = [
  { key: '', label: '全部' },
  { key: 'PENDING_ACCEPT', label: '待接单' },
  { key: 'ACCEPTED', label: '待拍摄' },
  { key: 'SHOT_DONE', label: '待传底片' },
  { key: 'RETOUCHING', label: '精修中' },
  { key: 'REVISION_REQUESTED', label: '返修中' },
  { key: 'COMPLETED', label: '已完成' },
]

// 上传弹窗：底片（RAW）与精修（FINAL）共用
const up = reactive({ visible: false, orderId: null, phase: 'RAW', files: [], running: false })
const uploadHeaders = { Authorization: `Bearer ${getToken()}` }

async function load() {
  loading.value = true
  try {
    list.value = (await http.get('studio/orders', { params: { status: activeTab.value || undefined } })) || []
  } finally {
    loading.value = false
  }
}

function switchTab(key) {
  activeTab.value = key
  load()
}

/** 接单 / 拒单：拒单在同一事务中释放档期并退款 */
async function accept(row) {
  await http.post(`studio/orders/${row.id}/accept`)
  ElMessage.success('已接单，记得按时拍摄')
  load()
}
async function reject(row) {
  await ElMessageBox.confirm('拒单将释放档期并原路退款，确定吗？', '拒绝接单', { confirmButtonText: '确定拒单', cancelButtonText: '取消' })
  await http.post(`studio/orders/${row.id}/reject`)
  ElMessage.success('已拒单，档期已释放')
  load()
}

/** 线下拍摄结束后标记完工，进入底片交付环节 */
async function markShot(row) {
  await http.post(`studio/orders/${row.id}/shot-done`)
  ElMessage.success('已标记拍摄完成，请上传底片')
  load()
}

function openUpload(row, phase) {
  up.orderId = row.id
  up.phase = phase
  up.files = []
  up.visible = true
}

/** 批量上传：后端同一接口双轨落盘（私有原图 + 自动水印预览图） */
async function doUpload() {
  if (!up.files.length) {
    ElMessage.warning('请先选择照片')
    return
  }
  up.running = true
  try {
    const fd = new FormData()
    up.files.forEach((f) => fd.append('files', f.raw))
    fd.append('phase', up.phase)
    await http.post(`studio/orders/${up.orderId}/photos`, fd, { headers: { 'Content-Type': 'multipart/form-data' } })
    ElMessage.success(up.phase === 'RAW' ? '底片已上传，等待客户选片' : '精修成片已提交验收')
    up.visible = false
    load()
  } finally {
    up.running = false
  }
}

onMounted(load)
</script>

<template>
  <div class="ws-page" v-loading="loading">
    <PageHeader title="履约工作台" fallback="/" />

    <div class="status-filters">
      <button v-for="t in tabs" :key="t.key" type="button" class="s-filter ws-zh" :class="{ on: activeTab === t.key }" @click="switchTab(t.key)">{{ t.label }}</button>
    </div>

    <div v-if="!list.length && !loading" class="ws-empty"><p class="ws-zh">这个状态下没有订单</p></div>

    <div v-else class="order-list">
      <article v-for="o in list" :key="o.id" class="order-row">
        <div class="o-main">
          <span class="o-title ws-zh">{{ o.packageTitle }}</span>
          <span class="o-meta ws-zh">{{ o.clientName }} · {{ o.shootDate }} {{ TIME_SLOTS[o.timeSlot] || o.timeSlot }}</span>
          <span v-if="o.remark" class="o-remark ws-zh">客户备注：{{ o.remark }}</span>
        </div>
        <div class="o-side">
          <span class="o-amount">¥{{ fmtPrice(o.totalAmount) }}</span>
          <el-tag :type="statusOf(o.orderStatus).type" effect="plain" round>{{ statusOf(o.orderStatus).label }}</el-tag>
        </div>
        <div class="o-actions">
          <template v-if="o.orderStatus === 'PENDING_ACCEPT'">
            <el-button size="small" type="primary" class="ws-zh" @click="accept(o)">接单</el-button>
            <el-button size="small" class="ws-zh" @click="reject(o)">拒单</el-button>
          </template>
          <el-button v-else-if="o.orderStatus === 'ACCEPTED'" size="small" type="primary" class="ws-zh" @click="markShot(o)">标记拍摄完成</el-button>
          <el-button v-else-if="o.orderStatus === 'SHOT_DONE'" size="small" type="primary" class="ws-zh" @click="openUpload(o, 'RAW')">上传底片</el-button>
          <el-button v-else-if="['RETOUCHING', 'REVISION_REQUESTED'].includes(o.orderStatus)" size="small" type="primary" class="ws-zh" @click="openUpload(o, 'FINAL')">
            {{ o.orderStatus === 'REVISION_REQUESTED' ? '上传返修新片' : '上传精修成片' }}
          </el-button>
          <el-button size="small" text class="ws-zh" @click="router.push(`/client/orders/${o.id}`)">详情</el-button>
        </div>
      </article>
    </div>

    <!-- 上传弹窗 -->
    <el-dialog v-model="up.visible" :title="up.phase === 'RAW' ? '上传底片' : '上传精修成片'" width="480px">
      <el-upload v-model:file-list="up.files" drag multiple :auto-upload="false" accept=".jpg,.jpeg,.png,.webp" list-type="picture">
        <p class="up-drag ws-zh">拖拽照片到这里，或点击选择</p>
      </el-upload>
      <template #footer>
        <el-button @click="up.visible = false">取消</el-button>
        <el-button type="primary" :loading="up.running" @click="doUpload">开始上传</el-button>
      </template>
    </el-dialog>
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
  padding: 15px 0;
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
.order-list {
  display: flex;
  flex-direction: column;
}
.order-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 16px;
  padding: 16px 4px;
  border-bottom: 0.5px solid var(--ws-hairline);
}
.o-main {
  flex: 1;
  min-width: 220px;
  display: flex;
  flex-direction: column;
  gap: 3px;
}
.o-title {
  font-size: var(--ws-fs-row);
  color: var(--ws-ink);
}
.o-meta {
  font-size: var(--ws-fs-tag);
  color: var(--ws-secondary);
}
.o-remark {
  font-size: var(--ws-fs-caption);
  letter-spacing: var(--ws-ls-caption);
  color: var(--ws-tertiary);
}
.o-side {
  display: flex;
  align-items: center;
  gap: 14px;
}
.o-amount {
  font-size: var(--ws-fs-row);
  color: var(--ws-ink);
  font-variant-numeric: lining-nums;
}
.o-actions {
  display: flex;
  gap: 8px;
  align-items: center;
}
.up-drag {
  margin: 0;
  padding: 24px 0;
  font-size: var(--ws-fs-row);
  color: var(--ws-secondary);
}
</style>