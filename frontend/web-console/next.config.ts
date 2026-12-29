import type { NextConfigContract } from '../shared/contracts';

/** React Compiler / Cache Components / Partial Prefetching 显式启用（§4.5 / §16.5）；零实验开关字段。 */
const config: NextConfigContract = {
    reactCompiler: true,
    cacheComponents: true,
    partialPrefetching: true
};

export default config;