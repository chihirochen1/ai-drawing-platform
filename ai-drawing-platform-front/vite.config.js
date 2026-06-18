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
  server: {
    port: 3000,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
        timeout: 300000,       // 代理超时300秒（适配AI图片生成的长响应）
        proxyTimeout: 300000   // Node.js端代理超时
      }
    }
  }
})
