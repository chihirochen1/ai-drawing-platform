import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { resolve } from 'path'

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': resolve(__dirname, 'src')
    }
  },
  // ===== Sass 配置：屏蔽 Dart Sass 2.0 的 Legacy JS API 弃用警告 =====
  css: {
    preprocessorOptions: {
      scss: {
        // 方案一：静默 legacy-js-api 警告（临时方案，sass 1.77+ 兼容）
        silenceDeprecations: ['legacy-js-api']
      }
    }
  },
  build: {
    // element-plus 单 chunk gzip 后约 296KB，可接受，调高阈值消除构建噪音
    chunkSizeWarningLimit: 1000,
    rollupOptions: {
      output: {
        // 拆分第三方依赖，避免单个 chunk 超过 500KB 的构建警告
        manualChunks: {
          vue: ['vue', 'vue-router', 'pinia'],
          element: ['element-plus'],
          'element-icons': ['@element-plus/icons-vue']
        }
      }
    }
  },
  server: {
    port: 3000,
    proxy: {
      '/api': {
        // 用 127.0.0.1 而非 localhost：Node 17+ 优先解析 localhost 为 IPv6 ::1，
        // 而 SpringBoot 默认只监听 IPv4，会导致 ECONNREFUSED ::1:8080
        target: 'http://127.0.0.1:8080',
        changeOrigin: true,
        timeout: 300000,       // 代理超时300秒（适配AI图片生成的长响应）
        proxyTimeout: 300000   // Node.js端代理超时
      }
    }
  }
})
