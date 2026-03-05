import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import { resolve } from 'path';

export default defineConfig({
  plugins: [react()],
  resolve: {
    alias: {
      '@': resolve(__dirname, 'src'),
      '@modules': resolve(__dirname, 'src/modules'),
      '@shared': resolve(__dirname, 'src/shared'),
      '@auth': resolve(__dirname, 'src/modules/auth'),
      '@tutor': resolve(__dirname, 'src/modules/tutor'),
      '@chat': resolve(__dirname, 'src/modules/chat'),
    },
  },
  server: {
    port: 5173,
  },
})
