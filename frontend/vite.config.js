import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  plugins: [react()],
  server: {
    // Forward requests starting with /auth to Spring Boot
        proxy: {
      '/auth': 'http://localhost:8080',
      '/problems': 'http://localhost:8080',
            '/submissions': 'http://localhost:8080',
    },
  },
})