/** 统一 Vitest 运行载体（§4.5 / §16.1 / §16.2 / §16.5）：globals 绑定 declare function test 载体。 */
import { fileURLToPath } from 'node:url';
import { defineConfig } from 'vitest/config';

const setup = fileURLToPath(new URL('./vitest.setup.ts', import.meta.url));

export default defineConfig({
    test: {
        globals: true,
        setupFiles: [setup],
        include: ['**/*.spec.ts'],
        environment: 'node',
        coverage: {
            provider: 'v8',
            reporter: ['text', 'lcov'],
            include: ['**/*.ts'],
            exclude: ['**/*.spec.ts', 'scripts/**', '**/node_modules/**', '**/dist/**']
        }
    }
});
