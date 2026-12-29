"""评估流水线：提示词变更触发 → 批量推理 → 指标计算 → 门禁判断（§8.1 / 应用场景 §11 行 180）。"""

from dataclasses import dataclass

from .contracts import (
    METRIC_NAMES,
    BatchInference,
    InferenceRecord,
    MetricEvaluator,
    MetricSet,
    PromptChange,
    PromptVersion,
    TestsetRecord,
)
from .encoding_contract import load_testset
from .gate import EvalGate, GateDecision


class FixtureBatchInference:
    """占位批量推理：不调用任何真实模型 / 外部系统（零真实调用、零费用）。"""

    def run(
        self, version: PromptVersion, testset: tuple[TestsetRecord, ...]
    ) -> tuple[InferenceRecord, ...]:
        return tuple(
            InferenceRecord(r.record_id, r.expected_answer, "placeholder-trace", "t-1")
            for r in testset
        )


class FixtureMetricEvaluator:
    """占位指标评估器：从夹具字典取分，不引入第三方评估库（D31）。"""

    def __init__(self, scores: dict[str, float]) -> None:
        self._scores = dict(scores)

    def score(
        self,
        testset: tuple[TestsetRecord, ...],
        inferences: tuple[InferenceRecord, ...],
    ) -> MetricSet:
        missing = [name for name in METRIC_NAMES if name not in self._scores]
        if missing:
            raise KeyError("missing metrics: " + ",".join(missing))
        return MetricSet(dict(self._scores))


def records_from(path: str) -> tuple[TestsetRecord, ...]:
    rows = load_testset(path)
    return tuple(
        TestsetRecord(
            record_id=str(row["record_id"]),
            question=str(row["question"]),
            contexts=tuple(str(c) for c in row.get("contexts", ())),
            expected_answer=str(row.get("expected_answer", "")),
        )
        for row in rows
    )


@dataclass(frozen=True)
class PipelineResult:
    version: PromptVersion
    metrics: MetricSet
    decision: GateDecision


class EvalPipeline:
    def __init__(
        self,
        inference: BatchInference,
        evaluator: MetricEvaluator,
        gate: EvalGate,
    ) -> None:
        self._inference = inference
        self._evaluator = evaluator
        self._gate = gate

    def run_on_change(self, change: PromptChange, testset_path: str) -> PipelineResult:
        """变更触发：PR 审核 → CI 自动运行 eval → 合并后发布（§8.2）。"""
        testset = records_from(testset_path)
        inferences = self._inference.run(change.version, testset)
        metrics = self._evaluator.score(testset, inferences)
        return PipelineResult(change.version, metrics, self._gate.judge(metrics))