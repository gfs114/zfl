<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../../utils/http'
import PageHeader from '../../components/PageHeader.vue'
import { getToken } from '../../utils/auth'
import { mediaUrl, UPLOAD_API_URL } from '../../utils/url'

const formRef = ref()
const loading = ref(false)
const saving = ref(false)
const auditStatus = ref(null) // 0 待审核 / 1 已通过 / 2 已驳回
const auditRemark = ref('')

const form = reactive({
  city: '',
  styleTags: [],
  bio: '',
  equipmentDesc: '',
  coverUrl: '',
  portfolioUrls: [],
})

const styleOptions = ['日系', '胶片', '情绪', '古风', '毕业季', '情侣']
const cityOptions = ['福州', '厦门', '杭州']

const rules = {
  city: [{ required: true, message: '请选择常驻城市', trigger: 'change' }],
  styleTags: [{ required: true, type: 'array', min: 1, message: '至少选择一个擅长风格', trigger: 'change' }],
  bio: [{ max: 500, message: '简介不超过 500 字', trigger: 'blur' }],
}

// 上传走鉴权接口：请求头带 Token（el-upload 不经过 axios 拦截器，需手动挂）
const uploadHeaders = { Authorization: `Bearer ${getToken()}` }

function onCoverSuccess(res) {
  form.coverUrl = res.data?.url || res.url || ''
}
function onPortfolioSuccess(res) {
  const url = res.data?.url || res.url
  if (url) form.portfolioUrls.push(url)
}
function removePortfolio(i) {
  form.portfolioUrls.splice(i, 1)
}

async function load() {
  loading.value = true
  try {
    const data = await http.get('studio/profile')
    if (data) {
      Object.assign(form, {
        city: data.city || '',
        styleTags: (data.styleTags || '').split(',').filter(Boolean),
        bio: data.bio || '',
        equipmentDesc: data.equipmentDesc || '',
        coverUrl: data.coverUrl || '',
        portfolioUrls: data.portfolioUrls || [],
      })
      auditStatus.value = data.auditStatus
      auditRemark.value = data.auditRemark || ''
    }
  } finally {
    loading.value = false
  }
}

/** 保存并提交审核：审核通过后才可对客展示与接单 */
async function save() {
  await formRef.value.validate()
  saving.value = true
  try {
    await http.post('studio/profile', {
      ...form,
      styleTags: form.styleTags.join(','),
    })
    ElMessage.success('档案已提交，等待平台审核')
    load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="ws-page" v-loading="loading">
    <PageHeader title="认证档案" fallback="/studio/orders" />

    <!-- 审核状态条 -->
    <el-alert
      v-if="auditStatus === 1"
      type="success"
      title="资质已通过审核"
      show-icon
      :closable="false"
      class="audit-bar"
    />
    <el-alert
      v-else-if="auditStatus === 2"
      type="error"
      :title="`审核被驳回：${auditRemark || '请完善资料后重新提交'}`"
      show-icon
      :closable="false"
      class="audit-bar"
    />
    <el-alert
      v-else-if="auditStatus === 0"
      type="warning"
      title="资料审核中"
      show-icon
      :closable="false"
      class="audit-bar"
    />

    <div class="ws-panel">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="常驻城市" prop="city">
          <el-select v-model="form.city" placeholder="选择城市">
            <el-option v-for="c in cityOptions" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-form-item label="擅长风格" prop="styleTags">
          <el-checkbox-group v-model="form.styleTags">
            <el-checkbox v-for="s in styleOptions" :key="s" :value="s" class="ws-zh">{{ s }}</el-checkbox>
          </el-checkbox-group>
        </el-form-item>
        <el-form-item label="个人简介与约拍须知" prop="bio">
          <el-input v-model="form.bio" type="textarea" :rows="4" maxlength="500" show-word-limit placeholder="风格自述、约拍流程、注意事项" />
        </el-form-item>
        <el-form-item label="常用器材">
          <el-input v-model="form.equipmentDesc" placeholder="如 Sony A7M4 + 35mm F1.4 GM" maxlength="200" />
        </el-form-item>
        <el-form-item label="主页封面">
          <el-upload :action="UPLOAD_API_URL" :headers="uploadHeaders" :show-file-list="false" accept=".jpg,.jpeg,.png,.webp" :on-success="onCoverSuccess">
            <el-button class="ws-zh">上传封面</el-button>
          </el-upload>
          <img v-if="form.coverUrl" :src="mediaUrl(form.coverUrl)" alt="封面预览" class="cover-preview" />
        </el-form-item>
        <el-form-item label="代表作">
          <el-upload :action="UPLOAD_API_URL" :headers="uploadHeaders" :show-file-list="false" accept=".jpg,.jpeg,.png,.webp" :on-success="onPortfolioSuccess">
            <el-button class="ws-zh">添加作品</el-button>
          </el-upload>
          <div class="portfolio">
            <div v-for="(url, i) in form.portfolioUrls" :key="i" class="pf-item">
              <img :src="mediaUrl(url)" :alt="`作品 ${i + 1}`" />
              <button type="button" class="pf-del" @click="removePortfolio(i)">×</button>
            </div>
          </div>
        </el-form-item>
        <el-button type="primary" :loading="saving" class="ws-zh" @click="save">保存并提交审核</el-button>
      </el-form>
    </div>
  </div>
</template>

<style scoped>
.audit-bar {
  margin-bottom: 20px;
}
.cover-preview {
  margin-top: 10px;
  width: 220px;
  border-radius: 12px;
  display: block;
}
.portfolio {
  margin-top: 10px;
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}
.pf-item {
  position: relative;
  width: 96px;
  height: 96px;
}
.pf-item img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  border-radius: 10px;
  display: block;
}
.pf-del {
  position: absolute;
  top: -6px;
  right: -6px;
  width: 22px;
  height: 22px;
  border-radius: var(--ws-r-pill);
  border: none;
  background: var(--ws-dusk);
  color: var(--ws-ink);
  cursor: pointer;
  line-height: 1;
}
</style>
