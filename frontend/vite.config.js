import { fileURLToPath, URL } from 'node:url'

import vue from '@vitejs/plugin-vue'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [vue()],

  resolve: {
    alias: {
      // @ -> src，全项目统一使用绝对路径别名
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },

  server: {
    host: '0.0.0.0',
    port: 5173,
    // 启动时不自动打开浏览器，由自己手动访问 http://localhost:5173
    open: false,
    // 前端不直接访问后端域名，统一走 /api 前缀由 Vite 代理转发，规避跨域
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
})