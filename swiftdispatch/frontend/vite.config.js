import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// In development the API Gateway runs on :8080; in Docker, nginx proxies the same paths.
const gateway = process.env.GATEWAY_URL || 'http://localhost:8080';

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': gateway,
      '/auth': gateway,
    },
  },
  test: {
    environment: 'node',
  },
});
