import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// changeOrigin must stay false: the API then sees the browser's own host, so requests are same-origin
// whatever address the app is opened on (localhost, 127.0.0.1, a LAN name).
const proxy = { '/api': { target: process.env.API_URL ?? 'http://localhost:8081', changeOrigin: false } }

export default defineConfig({
  plugins: [react(), tailwindcss()],
  server: { port: 5173, strictPort: true, proxy },
  preview: { port: 5173, strictPort: true, proxy },
  build: { chunkSizeWarningLimit: 900 },
})
