<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../../utils/http'
import PageHeader from '../../components/PageHeader.vue'
import { fmtPrice } from '../../utils/orderStatus'

const loading = ref(false)
const list = ref([])

// 新建/编辑弹窗
const dlg = reactive({ visible: false, editingId: null, saving: false })
const formRef = ref()
const form = reactive({
  title: '',
  styleTag: '',
  price: null,
  durationHours: null,
  retouchCount: null,
  extraPrice: null,
  maxRevisionTimes: 2,
})

const styleOptions = ['日系', '胶片', '情绪', '古风', '毕业季', '情侣']

// 与后端 DTO 校验口径一致：价格/单价最小 0.01，张数与次数为非负整数
const rules = {
  title: [
    { required: true, message: '请输入套餐名称', trigger: 'blur' },
    { max: 100, message: '不超过 100 字', trigger: 'blur' },
  ],
  styleTag: [{ required: true, message: '请选择主风格', trigger: 'change' }],
  price: [{ required: true, type: 'number', min: 0.01, message: '请输入正确的套餐价格', trigger: 'blur' }],
  durationHours: [{ required: true, type: 'number', min: 0.5, message: '拍摄时长至少 0.5 小时', trigger: 'blur' }],
  retouchCount: [{ required: true, type: 'integer', min: 0, message: '含精修张数为非负整数', trigger: 'blur' }],
  extraPrice: [{ required: true, type: 'number', min: 0.01, message: '请输入加修单价', trigger: 'blur' }],
  maxRevisionTimes: [{ required: true, type: 'integer', min: 0, max: 5, message: '免费返修 0-5 次', trigger: 'blur' }],
}

const AUDIT = { 0: { label: '待审核', type: 'warning' }, 1: { label: '已通过', type: 'success' }, 2: { label: '已驳回', type: 'danger' } }

async function load() {
  loading.value = true
  try {
    list.value = (await http.get('studio/packages')) || []
  } finally {
    loading.value = false
  }
}

function openCreate() {
  Object.assign(form, { title: '', styleTag: '', price: null, durationHours: null, retouchCount: null, extraPrice: null, maxRevisionTimes: 2 })
  dlg.editingId = null
  dlg.visible = true
}

function openEdit(row) {
  Object.assign(form, {
    title: row.title,
    styleTag: row.styleTag,
    price: row.price,
    durationHours: row.durationHours,
    retouchCount: row.retouchCount,
    extraPrice: row.extraPrice,
    maxRevisionTimes: row.maxRevisionTimes,
  })
  dlg.editingId = row.id
  dlg.visible = true
}

async function save() {
  await formRef.value.validate()
  dlg.saving = true
  try {
    if (dlg.editingId) {
      await http.put(`studio/packages/${dlg.editingId}`, form)
    } else {
      await http.post('studio/packages', form)
    }
    ElMessage.success(dlg.editingId ? '套餐已更新' : '套餐已创建，等待平台审核')
    dlg.visible = false
    load()
  } finally {
    dlg.saving = false
  }
}

/** 上下架：违规套餐平台可强制下架，摄影师自管仅切换在售状态 */
async function toggleShelf(row) {
  const action = row.onShelf ? '下架' : '上架'
  await ElMessageBox.confirm(`确定${action}「${row.title}」吗？`, `${action}套餐`, { confirmButtonText: `确定${action}`, cancelButtonText: '取消' })
  await http.post(`studio/packages/${row.id}/toggle`)
  ElMessage.success(`已${action}`)
  load()
}

onMounted(load)
</script>

<template>
  <div class="ws-page" v-loading="loading">
    <PageHeader title="套餐管理" fallback="/studio/orders">
      <el-button type="primary" class="ws-zh" @click="openCreate">新建套餐</el-button>
    </PageHeader>

    <div v-if="!list.length && !loading" class="ws-empty"><p class="ws-zh">还没有套餐，先创建一个</p></div>
    <el-table v-else :data="list" class="pkg-table">
      <el-table-column prop="title" label="套餐名称" min-width="180" />
      <el-table-column prop="styleTag" label="风格" width="90" />
      <el-table-column label="价格" width="110">
        <template #default="{ row }">¥{{ fmtPrice(row.price) }}</template>
      </el-table-column>
      <el-table-column label="时长" width="80">
        <template #default="{ row }">{{ row.durationHours }} h</template>
      </el-table-column>
      <el-table-column label="精修/加修" width="130">
        <template #default="{ row }">{{ row.retouchCount }} 张 · ¥{{ fmtPrice(row.extraPrice) }}/张</template>
      </el-table-column>
      <el-table-column label="返修上限" width="90">
        <template #default="{ row }">{{ row.maxRevisionTimes }} 次</template>
      </el-table-column>
      <el-table-column label="审核" width="90">
        <template #default="{ row }">
          <el-tag :type="AUDIT[row.auditStatus]?.type || 'info'" effect="plain" round>{{ AUDIT[row.auditStatus]?.label || '未知' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="80">
        <template #default="{ row }">
          <span class="ws-zh" :style="{ color: row.onShelf ? 'var(--ws-halo)' : 'var(--ws-tertiary)' }">{{ row.onShelf ? '在售' : '下架' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="150" fixed="right">
        <template #default="{ row }">
          <el-button text size="small" class="ws-zh" @click="openEdit(row)">编辑</el-button>
          <el-button text size="small" class="ws-zh" @click="toggleShelf(row)">{{ row.onShelf ? '下架' : '上架' }}</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 新建/编辑弹窗 -->
    <el-dialog v-model="dlg.visible" :title="dlg.editingId ? '编辑套餐' : '新建套餐'" width="520px">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="套餐名称" prop="title">
          <el-input v-model="form.title" placeholder="如：法式海边胶片双人写真" />
        </el-form-item>
        <el-form-item label="主风格标签" prop="styleTag">
          <el-select v-model="form.styleTag" placeholder="单选，便于客户筛选">
            <el-option v-for="s in styleOptions" :key="s" :label="s" :value="s" />
          </el-select>
        </el-form-item>
        <div class="form-pair">
          <el-form-item label="套餐价格（元）" prop="price">
            <el-input-number v-model="form.price" :min="0" :precision="2" :controls="false" class="full" />
          </el-form-item>
          <el-form-item label="拍摄时长（小时）" prop="durationHours">
            <el-input-number v-model="form.durationHours" :min="0.5" :step="0.5" :controls="false" class="full" />
          </el-form-item>
        </div>
        <div class="form-pair">
          <el-form-item label="含精修张数" prop="retouchCount">
            <el-input-number v-model="form.retouchCount" :min="0" :controls="false" class="full" />
          </el-form-item>
          <el-form-item label="加修单价（元/张）" prop="extraPrice">
            <el-input-number v-model="form.extraPrice" :min="0" :precision="2" :controls="false" class="full" />
          </el-form-item>
        </div>
        <el-form-item label="免费返修次数" prop="maxRevisionTimes">
          <el-input-number v-model="form.maxRevisionTimes" :min="0" :max="5" :controls="false" class="full" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg.visible = false">取消</el-button>
        <el-button type="primary" :loading="dlg.saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.pkg-table {
  width: 100%;
}
.form-pair {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
}
.full {
  width: 100%;
}
</style>