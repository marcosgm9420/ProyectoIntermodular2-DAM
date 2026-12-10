import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// En desarrollo las llamadas a /api se redirigen al backend (HTTPS, puerto 8443).
// secure: false porque el certificado es autofirmado (generado con keytool).
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: process.env.VITE_API_URL ?? 'https://localhost:8443',
        changeOrigin: true,
        secure: false,
      },
    },
  },
})
