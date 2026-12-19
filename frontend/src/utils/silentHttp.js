import axios from 'axios'
import { getToken } from './auth'
import { API_BASE_URL } from './url'

// 静默请求器：专供契约外的可选接口（通知铃铛、口碑墙等增强功能）
// 与 http.js 的区别：后端未实现这些接口时，不弹错误提示、不跳 404，统一静默返回 null
const silent = axios.create({ baseURL: API_BASE_URL, timeout: 8000 })

silent.interceptors.request.use((config) => {
  const token = getToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

silent.interceptors.response.use(
  (response) => (response.data?.code === 200 ? response.data.data : null),
  () => null // 网络错误/404/500 一律静默
)

export default silent
