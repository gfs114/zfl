const trimTrailingSlash = (value) => value.replace(/\/+$/, '')

const rawApiBase = import.meta.env.VITE_API_BASE_URL || '/api/'
export const API_BASE_URL = `${trimTrailingSlash(rawApiBase)}/`

const rawAppBase = import.meta.env.BASE_URL || '/'
const APP_BASE_URL = rawAppBase.endsWith('/') ? rawAppBase : `${rawAppBase}/`

let backendOrigin = trimTrailingSlash(import.meta.env.VITE_BACKEND_ORIGIN || '')
if (!backendOrigin && /^https?:\/\//i.test(rawApiBase)) {
  try {
    backendOrigin = new URL(rawApiBase).origin
  } catch {
    backendOrigin = ''
  }
}

export const UPLOAD_API_URL = `${API_BASE_URL}uploads`

export function apiUrl(path = '') {
  return `${API_BASE_URL}${String(path).replace(/^\/+/, '')}`
}

// 后端返回的 /uploads 资源在后端域名，/demo 演示图在当前前端站点。
export function mediaUrl(value) {
  if (!value) return ''
  const url = String(value).trim()
  if (!url) return ''
  if (/^[a-z][a-z0-9+.-]*:/i.test(url) || url.startsWith('//')) return url
  if (url.startsWith('/demo/')) return `${APP_BASE_URL}${url.slice(1)}`
  if (url.startsWith('demo/')) return `${APP_BASE_URL}${url}`
  if (backendOrigin && (url.startsWith('/uploads/') || url.startsWith('uploads/'))) {
    return `${backendOrigin}/${url.replace(/^\/+/, '')}`
  }
  return url
}
