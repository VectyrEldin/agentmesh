"""评估门禁：文档给定阈值照抄 + 两指标基线对比证据位 + 合格/人工审核分流。"""

from dataclasses import dataclass
from enum import Enum

from thresholds import (
    FAITHFULNESS_THRESHOLD,
    FALSE_POSITIVE_CEILING,
    INJECTION_INTERCEPTION_FLOOR,
    L1_P99_BUDGET_MS,
    L2_P99_BUDGET_MS,
    PYTHON_COVERAGE_FLOOR,
)

from .contracts import (
    BASELINE_ONLY_METRICS,
    FAITHFULNESS,
    MetricSet,
)

# 阈值统一在 eval/thresholds.py 维护；此处按原名转出，保持用例导入面不变。

# answer_relevancy / context_precision 只登记基线对比证据位，不写具体数值（疑问 2 A）
BASELINE_COMPARISON_ANCHOR = "compare-against-baseline"
DEGRADATION_ALERT_SEVERITY = "Sev-1"    # §7.7 行 1339
DECLARATION = "anchor-only-not-declared"
ASSERTION_PHASE = "11"


class GateOutcome(Enum):
    PUBLISH = "publish"                 # 合格 → 自动发布到生产提示词版本（§8.1 行 1364）
    MANUAL_REVIEW = "manual-review"     # 不合格 → 标记需人工审核（§8.1 行 1365）


@dataclass(frozen=True)
class GateDecision:
    outcome: GateOutcome
    reasons: tuple[str, ...]
    below_baseline: tuple[str, ...] = ()


class EvalGate:
    def __init__(self, baseline: dict[str, float] | None = None) -> None:
        self._baseline = dict(baseline or {})

    def judge(self, metrics: MetricSet) -> GateDecision:
        reasons: list[str] = []
        below: list[str] = []
        if metrics.get(FAITHFULNESS) < FAITHFULNESS_THRESHOLD:
            reasons.append("faithfulness below threshold")
        for name in BASELINE_ONLY_METRICS:
            if name in self._baseline and metrics.get(name) < self._baseline[name]:
                below.append(name)
                reasons.append(name + " below baseline")
        if reasons:
            return GateDecision(GateOutcome.MANUAL_REVIEW, tuple(reasons), tuple(below))
        return GateDecision(GateOutcome.PUBLISH, ("metrics passed",))