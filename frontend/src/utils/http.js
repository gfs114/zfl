import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '../router'
import { clearAuth, getToken } from './auth'
import { API_BASE_URL } from './url'

// 统一 axios 实例：本地开发经 Vite 代理，GitHub Pages 构建时指向公网后端。
const service = axios.create({ baseURL: API_BASE_URL, timeout: 10000 })

// 请求拦截器：携带 JWT
service.interceptors.request.use((config) => {
  const token = getToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// 401 提示防抖标志：并发请求同时失效时只弹一次、只跳一次
let unauthorizedHandling = false

// 响应拦截器（实验四口径）：解包统一响应 data；401 清登录态跳登录；403/404 分流
service.interceptors.response.use(
  (response) => {
    const res = response.data
    if (res.code !== 200) {
      ElMessage.error(res.message || '请求失败，请稍后再试')
      return Promise.reject(new Error(res.message || '请求失败'))
    }
    return res.data
  },
  (error) => {
    const status = error.response?.status
    const current = router.currentRoute.value
    if (status === 401) {
      // 登录接口自身的 401 是业务失败（账号密码错误），直接提示后端消息，不清登录态不跳转
      const requestUrl = error.config?.url || ''
      if (requestUrl.includes('auth/login')) {
        ElMessage.error(error.response?.data?.message || '用户名或密码错误')
        return Promise.reject(error)
      }
      clearAuth()
      // 其余接口在登录页时静默处理：不再跳转、不再提示，避免 redirect 无限嵌套与 Toast 堆叠
      if (current.path !== '/login' && !unauthorizedHandling) {
        unauthorizedHandling = true
        ElMessage.warning('登录已过期，请重新登录')
        // redirect 只保留业务路径，防止把 /login 自身再拼进 query
        const redirect = current.fullPath && !current.fullPath.startsWith('/login')
          ? current.fullPath
          : undefined
        router
          .replace({ path: '/login', query: redirect ? { redirect } : {} })
          .finally(() => { unauthorizedHandling = false })
      }
    } else if (status === 403) {
      // 登录页/白名单页出现的 403 多为接口越权，不整页跳转以免打断操作
      if (current.path !== '/login') {
        router.replace('/403')
      }
    } else if (status === 404) {
      if (current.path !== '/login') {
        router.replace('/404')
      }
    } else {
      ElMessage.error(error.response?.data?.message || '网络异常，请稍后再试')
    }
    return Promise.reject(error)
  }
)

export default service
