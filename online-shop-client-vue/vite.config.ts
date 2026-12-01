import { fileURLToPath } from 'node:url';
import tailwindcss from '@tailwindcss/vite';
import vue from '@vitejs/plugin-vue';
import { defineConfig } from 'vitest/config';

const src = (path: string) => fileURLToPath(new URL(`./src/${path}`, import.meta.url));

export default defineConfig(({ mode }) => ({
  plugins: [vue(), tailwindcss()],
  resolve: {
    alias: [
      ...(mode === 'e2e'
        ? [{ find: /^@\/core\/auth\/auth-client$/, replacement: src('core/auth/auth-client.e2e.ts') }]
        : []),
      { find: /^@\//, replacement: src('') },
    ],
  },
  server: { port: 5174, strictPort: true },
  test: { include: ['src/**/*.spec.ts'] },
}));
