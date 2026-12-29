"""Python 3.15 评估脚本 — 占位骨架（开发文档 §8.4 行 1387–1412）。

文档给定符号按原名登记为证据位；零第三方 import / 坐标（阶段 6 疑问 1 A）。
精确评估器绑定由后续官方契约执行令补齐。
"""

from typing import Any

from .contracts import (
    ANSWER_RELEVANCY,
    FAITHFULNESS,
    RAGAS_EVALUATE_SYMBOL,
    RESULT_TO_DICT_SYMBOL,
    MetricEvaluator,
)
from .encoding_contract import load_testset, write_result

TESTSET_PATH = "eval/datasets/test_v2.json"
RESULT_PATH = "eval/results/eval_v2_result.json"
REQUESTED_METRICS = (FAITHFULNESS, ANSWER_RELEVANCY)


def load_testset_records(path: str = TESTSET_PATH) -> list[dict[str, Any]]:
    return load_testset(path)


def run_evaluation(
    testset_path: str = TESTSET_PATH,
    output_path: str = RESULT_PATH,
    evaluator: MetricEvaluator | None = None,
) -> dict[str, float]:
    """照抄 §8.4 的 testset → evaluate → 结果落盘结构，评估器由外层注入。"""
    load_testset(testset_path)
    if evaluator is None:
        raise RuntimeError("evaluator binding pending official contract order")
    result = evaluator.score((), ())
    payload = {
        "metrics": result.values,
        "anchor": RAGAS_EVALUATE_SYMBOL,
        "serializer": RESULT_TO_DICT_SYMBOL,
    }
    write_result(output_path, payload)
    return result.values


def main() -> None:
    """运行入口占位：不触发任何真实模型 / 外部调用（零真实调用、零费用）。"""
    run_evaluation()


if __name__ == "__main__":
    main()