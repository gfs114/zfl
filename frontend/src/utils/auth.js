// 登录态存取：默认 sessionStorage；勾选「记住登录」时写 localStorage 并带 7 天过期校验
const TOKEN_KEY = 'Authorization'
const USER_KEY = 'userInfo'
const EXPIRE_KEY = 'tokenExpireAt'
const REMEMBER_DAYS = 7

/** 读取 Token：优先 sessionStorage；localStorage 需未过期 */
export function getToken() {
  const sessionToken = sessionStorage.getItem(TOKEN_KEY)
  if (sessionToken) return sessionToken
  const localToken = localStorage.getItem(TOKEN_KEY)
  if (!localToken) return ''
  const expireAt = Number(localStorage.getItem(EXPIRE_KEY) || 0)
  if (expireAt && Date.now() > expireAt) {
    clearAuth() // 已过期则清理，避免携带失效凭证
    return ''
  }
  return localToken
}

/** 写入 Token 与用户信息；remember 为 true 时持久化 7 天 */
export function setAuth(token, userInfo, remember = false) {
  const storage = remember ? localStorage : sessionStorage
  storage.setItem(TOKEN_KEY, token)
  storage.setItem(USER_KEY, JSON.stringify(userInfo || {}))
  if (remember) {
    localStorage.setItem(EXPIRE_KEY, String(Date.now() + REMEMBER_DAYS * 24 * 3600 * 1000))
  }
}

/** 清理两侧登录态 */
export function clearAuth() {
  for (const storage of [sessionStorage, localStorage]) {
    storage.removeItem(TOKEN_KEY)
    storage.removeItem(USER_KEY)
    storage.removeItem(EXPIRE_KEY)
  }
}

/** 读取用户信息（userId / username / nickname / role 等），无则返回 null */
export function getUserInfo() {
  const raw = sessionStorage.getItem(USER_KEY) || localStorage.getItem(USER_KEY)
  if (!raw) return null
  try {
    return JSON.parse(raw)
  } catch {
    return null
  }
}
/** 局部更新用户信息（个人中心保存后同步顶栏展示），哪侧存储存在就写哪侧 */
export function updateUserInfo(patch) {
  const next = JSON.stringify({ ...(getUserInfo() || {}), ...patch })
  if (sessionStorage.getItem(USER_KEY)) sessionStorage.setItem(USER_KEY, next)
  if (localStorage.getItem(USER_KEY)) localStorage.setItem(USER_KEY, next)
}