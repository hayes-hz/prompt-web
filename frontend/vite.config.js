import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { fileURLToPath, URL } from 'node:url'

/**
 * Vite 默认把入口写成 <script type="module" crossorigin>，file:// 双击打开时
 * 模块脚本会被同源策略拦掉，页面直接空白。产物是 iife，改回普通 defer 脚本即可。
 */
const plainScriptForFileProtocol = {
  name: 'plain-script-for-file-protocol',
  apply: 'build',
  transformIndexHtml(html) {
    return html.replace(
      /<script type="module"([^>]*)src="([^"]+)"([^>]*)><\/script>/,
      '<script defer src="$2"></script>'
    )
  }
}

export default defineConfig({
  base: './',
  plugins: [vue(), plainScriptForFileProtocol],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    }
  },
  server: {
    port: 9323,
    open: true,
    proxy: {
      '/api': {
        target: 'http://127.0.0.1:9321',
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/api/, '')
      }
    }
  },
  build: {
    rollupOptions: {
      output: {
        format: 'iife',
        inlineDynamicImports: true,
        entryFileNames: 'assets/[name].js',
        chunkFileNames: 'assets/[name].js',
        assetFileNames: 'assets/[name][extname]'
      }
    }
  }
})