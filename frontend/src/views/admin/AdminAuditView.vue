<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../../utils/http'
import PageHeader from '../../components/PageHeader.vue'
import { fmtPrice } from '../../utils/orderStatus'
import { mediaUrl } from '../../utils/url'

const activeTab = ref('photographer') // photographer 资质审核 / package 套餐审核
const loading = ref(false)
const list = ref([])

// 驳回弹窗：通过/驳回共用，驳回必须填理由
const dlg = reactive({ visible: false, row: null, pass: true, remark: '', saving: false })

async function load() {
  loading.value = true
  try {
    const url = activeTab.value === 'photographer' ? 'admin/audits/photographers' : 'admin/audits/packages'
    list.value = (await http.get(url)) || []
  } finally {
    loading.value = false
  }
}

function switchTab(key) {
  activeTab.value = key
  load()
}

function openAudit(row, pass) {
  dlg.row = row
  dlg.pass = pass
  dlg.remark = ''
  dlg.visible = true
}

/** 审核结论：驳回必须填写理由（前端先拦，后端 @Valid 兜底） */
async function submitAudit() {
  if (!dlg.pass && !dlg.remark.trim()) {
    ElMessage.warning('驳回时必须填写驳回理由')
    return
  }
  dlg.saving = true
  try {
    const base = activeTab.value === 'photographer' ? 'admin/audits/photographers' : 'admin/audits/packages'
    await http.post(`${base}/${dlg.row.id}`, { pass: dlg.pass, remark: dlg.remark || undefined })
    ElMessage.success(dlg.pass ? '已通过' : '已驳回')
    dlg.visible = false
    load()
  } finally {
    dlg.saving = false
  }
}

/** 违规套餐强制下架 */
async function forceOff(row) {
  await http.post(`admin/audits/packages/${row.id}/force-off`)
  ElMessage.success('已强制下架')
  load()
}

onMounted(load)
</script>

<template>
  <div class="ws-page" v-loading="loading">
    <PageHeader title="审核台" fallback="/admin/dashboard" />

    <div class="status-filters">
      <button type="button" class="s-filter ws-zh" :class="{ on: activeTab === 'photographer' }" @click="switchTab('photographer')">摄影师资质</button>
      <button type="button" class="s-filter ws-zh" :class="{ on: activeTab === 'package' }" @click="switchTab('package')">套餐上架</button>
    </div>

    <div v-if="!list.length && !loading" class="ws-empty"><p class="ws-zh">没有待审核的条目</p></div>

    <!-- 摄影师资质卡片 -->
    <div v-else-if="activeTab === 'photographer'" class="audit-list">
      <article v-for="p in list" :key="p.id" class="audit-card ws-panel">
        <div class="a-main">
          <span class="a-title ws-zh">{{ p.nickname }} · {{ p.city }}</span>
          <span class="a-meta">{{ (p.styleTags || '').split(',').join(' · ') }}</span>
          <span class="a-bio ws-zh">{{ p.bio || '（未填写简介）' }}</span>
          <span v-if="p.equipmentDesc" class="a-meta ws-zh">器材 · {{ p.equipmentDesc }}</span>
        </div>
        <div v-if="p.portfolioUrls?.length" class="a-works">
          <img v-for="(url, i) in p.portfolioUrls.slice(0, 4)" :key="i" :src="mediaUrl(url)" :alt="`代表作 ${i + 1}`" />
        </div>
        <div class="a-actions">
          <el-button size="small" type="primary" class="ws-zh" @click="openAudit(p, true)">通过</el-button>
          <el-button size="small" class="ws-zh" @click="openAudit(p, false)">驳回</el-button>
        </div>
      </article>
    </div>

    <!-- 套餐审核表格 -->
    <el-table v-else :data="list">
      <el-table-column prop="title" label="套餐名称" min-width="180" />
      <el-table-column prop="photographerName" label="摄影师" width="120" />
      <el-table-column prop="styleTag" label="风格" width="90" />
      <el-table-column label="价格" width="110">
        <template #default="{ row }">¥{{ fmtPrice(row.price) }}</template>
      </el-table-column>
      <el-table-column label="精修/返修" width="120">
        <template #default="{ row }">{{ row.retouchCount }} 张 · {{ row.maxRevisionTimes }} 次</template>
      </el-table-column>
      <el-table-column label="操作" width="220" fixed="right">
        <template #default="{ row }">
          <el-button text size="small" class="ws-zh" @click="openAudit(row, true)">通过</el-button>
          <el-button text size="small" class="ws-zh" @click="openAudit(row, false)">驳回</el-button>
          <el-button v-if="row.onShelf" text size="small" type="danger" class="ws-zh" @click="forceOff(row)">强制下架</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 审核结论弹窗 -->
    <el-dialog v-model="dlg.visible" :title="dlg.pass ? '通过审核' : '驳回审核'" width="440px">
      <el-input
        v-model="dlg.remark"
        type="textarea"
        :rows="3"
        maxlength="300"
        show-word-limit
        :placeholder="dlg.pass ? '备注' : '驳回理由'"
      />
      <template #footer>
        <el-button @click="dlg.visible = false">取消</el-button>
        <el-button :type="dlg.pass ? 'primary' : 'danger'" :loading="dlg.saving" @click="submitAudit">
          {{ dlg.pass ? '确认通过' : '确认驳回' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.status-filters {
  display: flex;
  gap: 22px;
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
.audit-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.audit-card {
  display: flex;
  flex-wrap: wrap;
  gap: 18px;
  align-items: flex-start;
}
.a-main {
  flex: 1;
  min-width: 240px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.a-title {
  font-size: var(--ws-fs-row);
  color: var(--ws-ink);
}
.a-meta {
  font-size: var(--ws-fs-tag);
  letter-spacing: var(--ws-ls-tag);
  color: var(--ws-tertiary);
}
.a-bio {
  font-size: var(--ws-fs-tag);
  line-height: 1.7;
  color: var(--ws-secondary);
}
.a-works {
  display: flex;
  gap: 8px;
}
.a-works img {
  width: 72px;
  height: 72px;
  object-fit: cover;
  border-radius: 10px;
}
.a-actions {
  display: flex;
  gap: 8px;
  align-items: center;
}
</style>
