<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../../utils/http'
import PageHeader from '../../components/PageHeader.vue'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = 15
const keyword = ref('')

const ROLE_LABEL = { USER: '客户', PHOTOGRAPHER: '摄影师', ADMIN: '管理员' }

async function load() {
  loading.value = true
  try {
    const data = await http.get('admin/users', {
      params: { page: page.value, pageSize, keyword: keyword.value || undefined },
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

/** 启用/禁用账号：禁用后该用户无法登录 */
async function toggle(row) {
  const action = row.status === 1 ? '禁用' : '启用'
  await ElMessageBox.confirm(`确定${action}「${row.nickname || row.username}」吗？`, `${action}账号`, {
    confirmButtonText: `确定${action}`,
    cancelButtonText: '取消',
  })
  await http.post(`admin/users/${row.id}/toggle`)
  ElMessage.success(`已${action}`)
  load()
}

onMounted(load)
</script>

<template>
  <div class="ws-page" v-loading="loading">
    <PageHeader title="用户管理" fallback="/admin/dashboard">
      <el-input v-model="keyword" placeholder="搜索用户名/昵称" clearable class="search" @keyup.enter="search" @clear="search" />
      <el-button type="primary" class="ws-zh" @click="search">搜索</el-button>
    </PageHeader>

    <el-table :data="list">
      <el-table-column prop="username" label="用户名" width="140" />
      <el-table-column prop="nickname" label="昵称" min-width="140" />
      <el-table-column label="角色" width="110">
        <template #default="{ row }">{{ ROLE_LABEL[row.role] || row.role }}</template>
      </el-table-column>
      <el-table-column prop="phone" label="手机号" width="130">
        <template #default="{ row }">{{ row.phone || '—' }}</template>
      </el-table-column>
      <el-table-column prop="createdAt" label="注册时间" width="170" />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <span class="ws-zh" :style="{ color: row.status === 1 ? 'var(--ws-halo)' : 'var(--ws-tertiary)' }">
            {{ row.status === 1 ? '启用' : '禁用' }}
          </span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="100" fixed="right">
        <template #default="{ row }">
          <el-button text size="small" class="ws-zh" :disabled="row.role === 'ADMIN'" @click="toggle(row)">
            {{ row.status === 1 ? '禁用' : '启用' }}
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      v-if="total > pageSize"
      v-model:current-page="page"
      :total="total"
      :page-size="pageSize"
      layout="prev, pager, next"
      class="pager"
      @current-change="load"
    />
  </div>
</template>

<style scoped>
.search {
  width: 220px;
}
.pager {
  margin-top: 24px;
  justify-content: center;
}
</style>