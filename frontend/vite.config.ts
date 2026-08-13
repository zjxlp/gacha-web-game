import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import path from 'path'

// https://vite.dev/config/
export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': path.resolve(__dirname, './src'),
    },
  },
  server: {
    port: 5173,
    proxy: {
      // 开发时前端在 5173，接口在同源 /api 下转发到 Spring，避免浏览器 CORS，也与线上 nginx 习惯一致
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      '/static': {
        target: 'http://localhost:8082',   // ← 新增，直接代理到 bag-service
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/static/, '')  // ← 去掉 /static 前缀
      }
    },
  },
  build: {
    // 构建结果交给 Spring Boot 的 classpath:/static，一条 jar 即可部署（企业里也可用 CDN，再把 base 改成 CDN 地址）
    outDir: './dist',
    emptyOutDir: true,
    rollupOptions: {
      output: {
        assetFileNames: 'assets/[name]-[hash][extname]',
        chunkFileNames: 'assets/[name]-[hash].js',
        entryFileNames: 'assets/[name]-[hash].js',
      },
    },
  },
})
