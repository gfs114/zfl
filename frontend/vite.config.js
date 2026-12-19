import vue from '@vitejs/plugin-vue'
import { defineConfig } from 'vite'

// https://vite.dev/config/
const base = process.env.VITE_BASE_PATH || '/'
const devProxyTarget = process.env.VITE_DEV_PROXY_TARGET || 'https://shiguang.nineone.site'

export default defineConfig({
  base: base.endsWith('/') ? base : `${base}/`,
  plugins: [vue()],
  server: {
    proxy: {
      // 本地演示默认直连公网后端，其他人的电脑无需另装后端；如需本地 8080 后端，
      // 可设 VITE_DEV_PROXY_TARGET=http://localhost:8080。后端接口保留 /api 前缀。
      '/api': {
        target: devProxyTarget,
        changeOrigin: true,
      },
      // 公开静态资源（头像/作品集/水印预览图）直传后端静态映射
      '/uploads': {
        target: devProxyTarget,
        changeOrigin: true,
      },
    },
  },
})
