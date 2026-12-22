import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  server: {
    // Anfragen an /api gehen an das Spring-Boot-Backend
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
})
