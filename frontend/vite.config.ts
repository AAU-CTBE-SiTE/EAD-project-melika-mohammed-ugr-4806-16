import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

export default defineConfig({
  plugins: [react()],
  // The Gateway accepts only http://localhost:3000 (CORS).
  // strictPort stops with an error if 3000 is busy, instead of moving to 3001.
  server: { port: 3000, strictPort: true },
})
