import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// LUMI frontend build configuration.
// In development the Vite dev server proxies /api to the Spring Boot backend so
// the browser never needs CORS during local work. In production the frontend is
// a static build and VITE_API_BASE_URL points at the deployed backend.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: process.env.VITE_DEV_PROXY_TARGET || 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
  build: {
    outDir: 'dist',
    sourcemap: false,
  },
  test: {
    environment: 'jsdom',
    globals: true,
    setupFiles: './src/test/setup.js',
    css: false,
  },
});
