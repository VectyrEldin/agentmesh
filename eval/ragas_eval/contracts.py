"""评估流水线契约：提示词版本 → 批量推理 → 指标 → 门禁（§8.1 / §8.2 / §7.7 / 应用场景 §11）。"""

from dataclasses import dataclass
from typing import Protocol

# 文档给定符号按原名登记证据位；零第三方 import / 坐标（疑问 1 A）
RAGAS_EVALUATE_SYMBOL = "evaluate(dataset, metrics=[...])"
RESULT_TO_DICT_SYMBOL = "result.to_dict()"
FAITHFULNESS = "faithfulness"
ANSWER_RELEVANCY = "answer_relevancy"
CONTEXT_PRECISION = "context_precision"
METRIC_NAMES = (FAITHFULNESS, ANSWER_RELEVANCY, CONTEXT_PRECISION)
BASELINE_ONLY_METRICS = (ANSWER_RELEVANCY, CONTEXT_PRECISION)

LANGFUSE_V4_MODEL = "observations-first"
LANGFUSE_PYTHON_SDK_FLOOR = ">=4.7"
LANGFUSE_JS_TS_SDK_FLOOR = ">=5.4"
LANGFUSE_V4_OTLP_PATH = "v4 OTLP/HTTP path"


@dataclass(frozen=True)
class PromptVersion:
    version_id: str
    template_ref: str
    git_sha: str


@dataclass(frozen=True)
class PromptChange:
    version: PromptVersion
    changed_by: str
    reason: str


@dataclass(frozen=True)
class TestsetRecord:
    record_id: str
    question: str
    contexts: tuple[str, ...] = ()
    expected_answer: str = ""


@dataclass(frozen=True)
class InferenceRecord:
    record_id: str
    answer: str
    trace_id: str
    tenant_id: str


@dataclass(frozen=True)
class MetricSet:
    values: dict[str, float]

    def get(self, name: str) -> float:
        if name not in self.values:
            raise KeyError(name)
        return self.values[name]


class BatchInference(Protocol):
    def run(
        self, version: PromptVersion, testset: tuple[TestsetRecord, ...]
    ) -> tuple[InferenceRecord, ...]: ...


class MetricEvaluator(Protocol):
    def score(
        self,
        testset: tuple[TestsetRecord, ...],
        inferences: tuple[InferenceRecord, ...],
    ) -> MetricSet: ...