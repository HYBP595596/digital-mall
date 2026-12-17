import { fileURLToPath, URL } from 'node:url'

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueDevTools from 'vite-plugin-vue-devtools'

// https://vite.dev/config/
export default defineConfig({
  plugins: [
    vue(),
    vueDevTools(),
  ],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  server: {
    // 前端开发服务器：http://localhost:8080
    port: 8080,
    // 端口被占用时直接报错，而不是自动换成 8081（避免和后端抢端口）
    strictPort: true,
    proxy: {
      // 前端统一请求 /api/**，由 Vite 去掉 /api 前缀后转发到 Spring Boot（8081）
      // 例如 /api/sysUser/login -> http://localhost:8081/sysUser/login
      '/api': {
        target: 'http://localhost:8081',
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/api/, ''),
      },
      // 上传的静态图片：路径本身就是 /uploads/**，不需要 rewrite
      '/uploads': {
        target: 'http://localhost:8081',
        changeOrigin: true,
      },
    },
  },
})
