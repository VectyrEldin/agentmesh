import type { TailwindConfigContract } from '../shared/contracts';

/** 主题 token 集中；组件内禁硬编码色值（§4.5）。 */
const config: TailwindConfigContract = {
    content: ['./app/**/*.{ts,tsx}', './components/**/*.{ts,tsx}'],
    tokens: {
        surface: 'token.surface',
        accent: 'token.accent',
        danger: 'token.danger'
    }
};

export default config;