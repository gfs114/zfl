import { createRouter, createWebHashHistory, createWebHistory } from 'vue-router'
import { getToken, getUserInfo } from '../utils/auth'

// 免登录白名单：门户浏览与登录注册公开，摄影师详情走前缀匹配
const whitePass = ['/', '/login', '/register', '/403', '/404', '/photographer', '/guide']

const routes = [
  { path: '/', name: 'home', component: () => import('../views/HomeView.vue'), meta: { title: '首页' } },
  { path: '/guide', name: 'guide', component: () => import('../views/GuideView.vue'), meta: { title: '约拍流程' } },
  { path: '/photographer/:id', name: 'photographer-detail', component: () => import('../views/PhotographerDetailView.vue'), meta: { title: '摄影师详情' } },
  { path: '/login', name: 'login', component: () => import('../views/LoginView.vue'), meta: { title: '登录' } },
  { path: '/register', name: 'register', component: () => import('../views/RegisterView.vue'), meta: { title: '注册' } },
  // 个人中心：所有登录角色可用（无 roles 限制，仅要求登录态）
  { path: '/profile', name: 'profile', component: () => import('../views/ProfileView.vue'), meta: { title: '个人中心' } },

  // 客户工作台
  { path: '/client/orders', name: 'client-orders', component: () => import('../views/client/ClientOrdersView.vue'), meta: { title: '我的订单', roles: ['USER'] } },
  { path: '/client/orders/:id', name: 'client-order-detail', component: () => import('../views/client/OrderDetailView.vue'), meta: { title: '订单详情', roles: ['USER', 'PHOTOGRAPHER', 'ADMIN'] } },
  { path: '/client/orders/:id/select', name: 'photo-select', component: () => import('../views/client/PhotoSelectView.vue'), meta: { title: '在线选片', roles: ['USER'] } },

  // 摄影师工作台
  { path: '/studio/profile', name: 'studio-profile', component: () => import('../views/photographer/StudioProfileView.vue'), meta: { title: '认证档案', roles: ['PHOTOGRAPHER'] } },
  { path: '/studio/packages', name: 'studio-packages', component: () => import('../views/photographer/StudioPackagesView.vue'), meta: { title: '套餐管理', roles: ['PHOTOGRAPHER'] } },
  { path: '/studio/slots', name: 'studio-slots', component: () => import('../views/photographer/StudioSlotsView.vue'), meta: { title: '档期管理', roles: ['PHOTOGRAPHER'] } },
  { path: '/studio/orders', name: 'studio-orders', component: () => import('../views/photographer/StudioOrdersView.vue'), meta: { title: '履约工作台', roles: ['PHOTOGRAPHER'] } },

  // 平台管理端
  { path: '/admin/dashboard', name: 'admin-dashboard', component: () => import('../views/admin/AdminDashboardView.vue'), meta: { title: '运营看板', roles: ['ADMIN'] } },
  { path: '/admin/audit', name: 'admin-audit', component: () => import('../views/admin/AdminAuditView.vue'), meta: { title: '资质与套餐审核', roles: ['ADMIN'] } },
  { path: '/admin/disputes', name: 'admin-disputes', component: () => import('../views/admin/AdminDisputesView.vue'), meta: { title: '纠纷仲裁台', roles: ['ADMIN'] } },
  { path: '/admin/users', name: 'admin-users', component: () => import('../views/admin/AdminUsersView.vue'), meta: { title: '用户管理', roles: ['ADMIN'] } },

  { path: '/403', name: 'forbidden', component: () => import('../views/error/ForbiddenView.vue'), meta: { title: '无权限' } },
  { path: '/404', name: 'not-found-page', component: () => import('../views/error/NotFoundView.vue'), meta: { title: '页面不存在' } },
  // 兜底 404 路由：以 not-found 命名，守卫中放行
  { path: '/:pathMatch(.*)*', name: 'not-found', component: () => import('../views/error/NotFoundView.vue'), meta: { title: '页面不存在' } },
]

// GitHub Pages 没有 SPA history fallback，部署构建使用 hash 路由，本地开发仍用 history。
const history = import.meta.env.VITE_ROUTER_MODE === 'hash'
  ? createWebHashHistory(import.meta.env.BASE_URL)
  : createWebHistory(import.meta.env.BASE_URL)

const router = createRouter({
  history,
  routes,
})

// 全局守卫：白名单免登录 + meta.roles 角色双判
router.beforeEach((to) => {
  if (to.name === 'not-found') return true

  const inWhite = whitePass.some((p) => to.path === p || (p !== '/' && to.path.startsWith(p)))
  if (!inWhite && !getToken()) {
    // 目标为登录页时不携带 redirect，避免 query 无限嵌套
    if (to.path === '/login') return true
    return { path: '/login', query: { redirect: to.fullPath } }
  }

  const needRoles = to.meta?.roles
  if (needRoles?.length) {
    const role = getUserInfo()?.role
    if (!role || !needRoles.includes(role)) {
      return { path: '/403' }
    }
  }
  return true
})

router.afterEach((to) => {
  document.title = to.meta?.title ? `${to.meta.title} · 拾光约拍` : '拾光约拍'
})

export default router
