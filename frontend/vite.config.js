import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// In development, API calls go to the Spring Boot backend on port 8080.
// In production, the backend serves this built app, so /api is the same origin.
export default defineConfig({
  plugins: [react()],
  server: {
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
})
