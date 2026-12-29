/** 测试期时间运行时（开发文档 §4.5 / §16.5 / §16.7）。
 * Node 26 LTS 原生提供 Temporal（TC39 Stage 4 / ES2026）；本机 Node 24 LTS 回归
 * 仅在本 setup 注入 polyfill，不进生产依赖、不进浏览器 bundle，业务代码仍禁裸 Date。
 */
import { Temporal as TemporalPolyfill } from 'temporal-polyfill';

if (!('Temporal' in globalThis)) {
    Object.defineProperty(globalThis, 'Temporal', {
        value: TemporalPolyfill,
        configurable: true,
        writable: false
    });
}
