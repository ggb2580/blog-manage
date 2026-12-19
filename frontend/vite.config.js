import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import AutoImport from 'unplugin-auto-import/vite'
import Components from 'unplugin-vue-components/vite'
import { ElementPlusResolver } from 'unplugin-vue-components/resolvers'

export default defineConfig({
  plugins: [
    vue(),
    // Element Plus 按需引入：模板组件与 ElMessage 等 API 自动导入（样式统一走 dist/index.css）
    AutoImport({ resolvers: [ElementPlusResolver({ importStyle: false })], dts: false }),
    Components({ resolvers: [ElementPlusResolver({ importStyle: false })], dts: false })
  ],
  optimizeDeps: {
    // 按需引入后 element-plus 不再被入口静态引入，这里显式声明避免运行时二次预构建
    include: [
      'vue',
      'vue-router',
      'pinia',
      'axios',
      'marked',
      'marked-highlight',
      'highlight.js/lib/core',
      'highlight.js/lib/languages/javascript',
      'highlight.js/lib/languages/typescript',
      'highlight.js/lib/languages/java',
      'highlight.js/lib/languages/kotlin',
      'highlight.js/lib/languages/xml',
      'highlight.js/lib/languages/css',
      'highlight.js/lib/languages/json',
      'highlight.js/lib/languages/bash',
      'highlight.js/lib/languages/sql',
      'highlight.js/lib/languages/python',
      'highlight.js/lib/languages/yaml',
      'highlight.js/lib/languages/markdown',
      'highlight.js/lib/languages/go',
      'highlight.js/lib/languages/csharp',
      'highlight.js/lib/languages/php',
      'highlight.js/lib/languages/cpp',
      'highlight.js/lib/languages/diff',
      'highlight.js/lib/languages/plaintext',
      'live2d-widget',
      '@element-plus/icons-vue',
      'element-plus/es'
    ]
  },
  server: {
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true
      },
      '/uploads': {
        target: 'http://localhost:8080',
        changeOrigin: true
      }
    }
  },
  test: {
    environment: 'jsdom',
    globals: true
  }
})
