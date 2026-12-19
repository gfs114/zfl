import vue from '@vitejs/plugin-vue'
import { defineConfig } from 'vite'

// https://vite.dev/config/
const base = process.env.VITE_BASE_PATH || '/'

export default defineConfig({
  base: base.endsWith('/') ? base : `${base}/`,
  plugins: [vue()],
  server: {
    proxy: {
      // 后端接口：/api 前缀转发到后端。注意后端接口本身统一以 /api 为前缀，
      // 因此这里必须保留 /api，不能再用 rewrite 去掉前缀（否则请求会被转成无 /api 的路径，
      // 命中 Spring Security 的 anyRequest 认证拦截而返回 401，表现为"一登录就提示登录过期"）。
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      // 公开静态资源（头像/作品集/水印预览图）直传后端静态映射
      '/uploads': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
})
