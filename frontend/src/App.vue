<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { clearAuth, getUserInfo, setAuth } from './utils/auth'
import { getLenis, initLenis } from './utils/lenis'
import http from './utils/http'
import NotificationBell from './components/NotificationBell.vue'

const route = useRoute()
const router = useRouter()

// Lenis 全站滚动手感：autoRaf 单驱动；路由跳转后立即复位到顶部
let removeAfterEach = null
onMounted(() => {
  initLenis()
  removeAfterEach = router.afterEach(() => {
    getLenis()?.scrollTo(0, { immediate: true })
  })
})
onUnmounted(() => {
  removeAfterEach?.()
  getLenis()?.destroy()
})

// 以路由变化为触发器重读登录态（登录/退出后必有跳转，无需额外状态库）
const user = computed(() => {
  void route.fullPath
  return getUserInfo()
})

// 角色对应的工作台入口，导航只露给有权限的角色
const roleMenus = computed(() => {
  const role = user.value?.role
  if (role === 'PHOTOGRAPHER') {
    return [
      { path: '/studio/orders', label: '履约工作台' },
      { path: '/studio/packages', label: '套餐管理' },
      { path: '/studio/slots', label: '档期管理' },
      { path: '/studio/profile', label: '认证档案' },
    ]
  }
  if (role === 'ADMIN') {
    return [
      { path: '/admin/dashboard', label: '运营看板' },
      { path: '/admin/audit', label: '审核台' },
      { path: '/admin/disputes', label: '仲裁台' },
      { path: '/admin/users', label: '用户管理' },
    ]
  }
  if (role === 'USER') {
    return [{ path: '/client/orders', label: '我的订单' }]
  }
  return []
})

// 顶部全局搜索：回车跳首页并携带关键词，与首页筛选联动
const keyword = ref('')
function goSearch() {
  const kw = keyword.value.trim()
  router.push({ path: '/', query: kw ? { keyword: kw } : {} })
}

// 风格直达下拉：跳首页并携带风格筛选（与需求文档的风格标签一致）
const styleOptions = ['日系', '胶片', '情绪', '古风', '毕业季', '情侣']
function goStyle(tag) {
  router.push({ path: '/', query: { style: tag } })
}

function go(path) {
  router.push(path)
}

// 成为摄影师入口：未登录引导注册；已登录客户确认后申请切换为摄影师角色
const applying = ref(false)
async function onJoinClick() {
  if (!user.value) {
    go('/register')
    return
  }
  if (user.value.role !== 'USER' || applying.value) return
  try {
    await ElMessageBox.confirm(
      '申请后将创建待审核的摄影师档案，角色切换为独立摄影师。审核通过前不会在大厅展示，可随时在认证档案页完善资质。是否继续？',
      '申请成为独立摄影师',
      { confirmButtonText: '立即申请', cancelButtonText: '再想想', type: 'info' }
    )
  } catch {
    return
  }
  applying.value = true
  try {
    const data = await http.post('auth/apply-photographer', {})
    // 角色已变更：用后端重签的 token 与新登录态刷新本地存储
    setAuth(data.token, {
      userId: data.userId,
      username: data.username,
      nickname: data.nickname,
      role: data.role,
      photographerId: data.photographerId,
    }, false)
    ElMessage.success('申请成功！请在认证档案页完善资质并等待平台审核')
    go('/studio/profile')
  } finally {
    applying.value = false
  }
}

function logout() {
  clearAuth()
  ElMessage.success('已退出登录')
  router.replace('/')
}
</script>

<template>
  <!-- 全局玻璃导航：品牌 + 门户入口 + 搜索 + 角色工作台 + 登录态 -->
  <header class="top-nav">
    <router-link to="/" class="brand">
      <span class="brand-halo" aria-hidden="true"></span>
      <span class="ws-zh">拾光约拍</span>
    </router-link>

    <nav class="nav-links" aria-label="主导航">
      <router-link to="/" class="nav-link ws-zh">摄影师大厅</router-link>
      <router-link to="/guide" class="nav-link ws-zh">约拍流程</router-link>
      <!-- 风格直达：下拉选择后跳首页并联动风格筛选 -->
      <el-dropdown trigger="click" placement="bottom-start">
        <button type="button" class="nav-link style-toggle ws-zh">
          风格
          <svg viewBox="0 0 24 24" width="12" height="12" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" aria-hidden="true">
            <path d="m6 9 6 6 6-6" />
          </svg>
        </button>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item v-for="s in styleOptions" :key="s" @click="goStyle(s)">{{ s }}</el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
      <router-link
        v-for="m in roleMenus"
        :key="m.path"
        :to="m.path"
        class="nav-link ws-zh"
      >{{ m.label }}</router-link>
    </nav>

    <!-- 全局搜索：直达首页大厅的筛选 -->
    <div class="nav-search">
      <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" aria-hidden="true">
        <circle cx="11" cy="11" r="7" /><path d="m20 20-3.5-3.5" />
      </svg>
      <input
        v-model="keyword"
        class="search-input ws-zh"
        type="search"
        placeholder="搜摄影师或风格"
        aria-label="搜索摄影师或风格"
        @keyup.enter="goSearch"
      />
    </div>

    <div class="nav-actions">
      <!-- 入驻转化位：未登录引导注册；已登录客户可一键申请成为独立摄影师 -->
      <a v-if="!user || user.role === 'USER'" class="nav-join ws-zh" @click="onJoinClick">成为摄影师</a>

      <template v-if="user">
        <!-- 订单动态铃铛：接口未提供时自动隐藏 -->
        <NotificationBell />
        <el-dropdown trigger="click" placement="bottom-end">
          <button type="button" class="user-chip ws-zh">
            <span class="user-dot" aria-hidden="true">{{ (user.nickname || user.username || '拾')[0] }}</span>
            {{ user.nickname || user.username }}
          </button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item @click="go('/profile')">个人中心</el-dropdown-item>
              <el-dropdown-item v-for="m in roleMenus" :key="m.path" @click="go(m.path)">{{ m.label }}</el-dropdown-item>
              <el-dropdown-item divided @click="logout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </template>
      <template v-else>
        <router-link to="/login" class="nav-btn ws-zh">登录</router-link>
        <router-link to="/register" class="nav-btn nav-btn-primary ws-zh">注册</router-link>
      </template>

      <!-- 小屏汉堡：聚合导航与搜索提示 -->
      <el-dropdown class="nav-burger" trigger="click" placement="bottom-end">
        <button type="button" class="burger-btn" aria-label="打开菜单">
          <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round">
            <path d="M4 7h16M4 12h16M4 17h16" />
          </svg>
        </button>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item @click="go('/')">摄影师大厅</el-dropdown-item>
            <el-dropdown-item @click="go('/guide')">约拍流程</el-dropdown-item>
            <el-dropdown-item v-for="m in roleMenus" :key="m.path" @click="go(m.path)">{{ m.label }}</el-dropdown-item>
            <el-dropdown-item v-if="!user" divided @click="go('/register')">成为摄影师</el-dropdown-item>
            <el-dropdown-item v-if="user?.role === 'USER'" divided @click="onJoinClick">申请成为摄影师</el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </div>
  </header>

  <main>
    <router-view />
  </main>
</template>

<style scoped>
.top-nav {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  z-index: 100;
  height: 64px;
  display: flex;
  align-items: center;
  gap: 24px;
  padding: 0 var(--ws-margin);
  background: rgba(10, 24, 32, 0.72);
  border-bottom: 0.5px solid var(--ws-hairline);
  backdrop-filter: blur(20px);
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  text-decoration: none;
  color: var(--ws-ink);
  font-size: 20px;
  letter-spacing: 0.2px;
  flex: none;
}
/* 品牌左侧的迷你圆窗：空心环升级为一扇装着黄昏的小窗，题材感所在 */
.brand-halo {
  width: 20px;
  height: 20px;
  border-radius: var(--ws-r-pill);
  border: 1px solid var(--ws-halo);
  background: linear-gradient(180deg, #F0C9A2 0%, #D8947F 48%, #3C3340 100%);
  box-shadow: 0 0 6px rgba(141, 212, 233, 0.35);
}

.nav-links {
  display: flex;
  gap: 22px;
  overflow-x: auto;
  flex: none;
}
.nav-link {
  display: inline-flex;
  align-items: center;
  text-decoration: none;
  color: var(--ws-secondary); /* 导航非元数据，提到二级灰保证可读 */
  font-size: var(--ws-fs-filter);
  letter-spacing: var(--ws-ls-filter);
  white-space: nowrap;
  padding: 22px 0;
}
/* 风格下拉触发钮：重置按钮默认外观，字体字号与导航链接完全一致 */
button.nav-link {
  border: none;
  background: none;
  font-family: var(--ws-sans);
  cursor: pointer;
  gap: 5px;
}

/* 当前位置：暖白 + 前置光环点，一眼可辨 */
.nav-link.router-link-active {
  color: var(--ws-ink);
}
.nav-link.router-link-active::before {
  content: '';
  width: 4px;
  height: 4px;
  margin-right: 8px;
  border-radius: var(--ws-r-pill);
  background: var(--ws-halo);
  box-shadow: 0 0 5px rgba(141, 212, 233, 0.6);
}

/* 搜索框：玻璃胶囊，聚焦时描边转青 */
.nav-search {
  flex: 1;
  max-width: 300px;
  margin-left: auto;
  height: 36px;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 0 14px;
  border-radius: var(--ws-r-capsule);
  border: 0.5px solid var(--ws-glass-stroke);
  background: var(--ws-glass);
  color: var(--ws-tertiary);
  transition: border-color var(--ws-press-duration);
}
.nav-search:focus-within {
  border-color: var(--ws-halo);
  color: var(--ws-secondary);
}
.search-input {
  flex: 1;
  min-width: 0;
  border: none;
  outline: none;
  background: none;
  color: var(--ws-ink);
  font-family: var(--ws-sans);
  font-size: var(--ws-fs-filter);
}
.search-input::placeholder {
  color: var(--ws-tertiary);
}

.nav-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex: none;
  margin-left: auto; /* 搜索框隐藏（窄屏）时右区仍然靠右 */
}
/* 入驻入口：纯文本链接，与其他入口拉开层级 */
.nav-join {
  font-size: var(--ws-fs-filter);
  letter-spacing: var(--ws-ls-filter);
  color: var(--ws-secondary);
  text-decoration: none;
  white-space: nowrap;
  padding: 15px 0; /* 触控热区 */
  margin: -15px 0;
}
.nav-join:hover {
  color: var(--ws-ink);
}

/* 用户胶囊：首字圆点 + 昵称，点开下拉 */
.user-chip {
  height: 36px;
  padding: 0 14px 0 6px;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  border-radius: var(--ws-r-capsule);
  border: 0.5px solid var(--ws-glass-stroke);
  background: var(--ws-glass);
  color: var(--ws-ink);
  font-family: var(--ws-sans);
  font-size: var(--ws-fs-filter);
  cursor: pointer;
}
.user-dot {
  width: 26px;
  height: 26px;
  display: grid;
  place-items: center;
  border-radius: var(--ws-r-pill);
  border: 1px solid var(--ws-halo);
  color: var(--ws-initial);
  font-size: 13px;
}

.nav-btn {
  height: 36px;
  padding: 0 16px;
  display: inline-flex;
  align-items: center;
  border-radius: var(--ws-r-capsule);
  border: 0.5px solid var(--ws-glass-stroke);
  background: var(--ws-glass);
  color: var(--ws-ink);
  font-family: var(--ws-sans);
  font-size: var(--ws-fs-button);
  text-decoration: none;
  cursor: pointer;
  transition: transform var(--ws-press-duration), background var(--ws-press-duration);
}
.nav-btn:active {
  background: var(--ws-glass-pressed);
  transform: scale(0.97);
}
/* 唯一彩色入口：注册按钮用青色，文字压夜色 */
.nav-btn-primary {
  background: var(--ws-halo);
  border-color: transparent;
  color: #0A1820;
}

.nav-burger {
  display: none;
}
.burger-btn {
  width: 40px;
  height: 40px;
  display: grid;
  place-items: center;
  border-radius: var(--ws-r-pill);
  border: 0.5px solid var(--ws-glass-stroke);
  background: var(--ws-glass);
  color: var(--ws-ink);
  cursor: pointer;
}

@media (max-width: 900px) {
  .nav-search {
    display: none; /* 小屏让位，搜索走首页筛选条 */
  }
}
@media (max-width: 768px) {
  .top-nav {
    gap: 12px;
    padding: 0 16px;
  }
  .nav-links,
  .nav-join {
    display: none;
  }
  .nav-burger {
    display: block;
  }
}
</style>
