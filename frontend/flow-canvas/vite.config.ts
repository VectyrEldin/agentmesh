/** flow-canvas 库构建：Vite 8 / Rolldown，React Flow 由 workspace 共享不重复打包。 */
import { defineConfig } from 'vite';

export default defineConfig({
    build: {
        lib: { entry: 'editor.ts', formats: ['es'], fileName: 'flow-canvas' },
        outDir: 'dist',
        rollupOptions: { external: ['@xyflow/react', 'zustand', '@tanstack/react-query'] }
    }
});
