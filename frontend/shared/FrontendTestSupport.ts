/** 纯 TS 断言工具：零第三方测试框架 import（阶段 4 疑问 1 A）。 */
export function check(condition: boolean, message: string): void {
    if (!condition) throw new Error(`assertion failed: ${message}`);
}

export function eq<T>(expected: T, actual: T, message: string): void {
    check(
        Object.is(expected, actual),
        `${message}: expected=${String(expected)} actual=${String(actual)}`
    );
}

export function deepEq(expected: unknown, actual: unknown, message: string): void {
    const left = JSON.stringify(expected);
    const right = JSON.stringify(actual);
    check(left === right, `${message}: expected=${left} actual=${right}`);
}

export function expectThrows(body: () => void, message: string): void {
    let thrown = false;
    try {
        body();
    } catch {
        thrown = true;
    }
    check(thrown, `${message}: expected exception`);
}