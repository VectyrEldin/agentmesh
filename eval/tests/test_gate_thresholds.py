"""门禁阈值用例（疑问 2 A / 开发流程 §7.2 / §12.2 / §7.1 / §6.3）。"""

from ragas_eval.contracts import (
    ANSWER_RELEVANCY, BASELINE_ONLY_METRICS, CONTEXT_PRECISION, FAITHFULNESS,
    METRIC_NAMES, PromptChange, PromptVersion,
)
from ragas_eval.gate import (
    ASSERTION_PHASE, BASELINE_COMPARISON_ANCHOR, DECLARATION,
    DEGRADATION_ALERT_SEVERITY, FALSE_POSITIVE_CEILING, FAITHFULNESS_THRESHOLD,
    INJECTION_INTERCEPTION_FLOOR, L1_P99_BUDGET_MS, L2_P99_BUDGET_MS,
    PYTHON_COVERAGE_FLOOR, EvalGate, GateOutcome,
)
from ragas_eval.gitops import GITOPS_FLOW, PROMPTS_DIR, PROMPT_VERSIONS_TABLE, flow_for_change
from ragas_eval.pipeline import EvalPipeline, FixtureBatchInference, FixtureMetricEvaluator
from tests import support

TESTSET_PATH = str(support.path("eval/datasets/test_v2.json"))


def test_documented_thresholds() -> None:
    support.eq(0.85, FAITHFULNESS_THRESHOLD, "faithfulness §7.2")
    support.eq(0.95, INJECTION_INTERCEPTION_FLOOR, "interception §12.2")
    support.eq(0.02, FALSE_POSITIVE_CEILING, "false positive §12.2")
    support.eq(5, L1_P99_BUDGET_MS, "L1 p99 §12.2")
    support.eq(50, L2_P99_BUDGET_MS, "L2 p99 §12.2")
    support.eq(0.80, PYTHON_COVERAGE_FLOOR, "py coverage §7.1")
    support.eq("Sev-1", DEGRADATION_ALERT_SEVERITY, "§7.7 severity")
    support.eq("anchor-only-not-declared", DECLARATION, "evidence only")
    support.eq("11", ASSERTION_PHASE, "Phase 11 assertion")
    support.eq((ANSWER_RELEVANCY, CONTEXT_PRECISION), BASELINE_ONLY_METRICS,
               "two metrics baseline-only, no invented values")
    support.eq("compare-against-baseline", BASELINE_COMPARISON_ANCHOR, "baseline anchor")


def test_gate_publish_path() -> None:
    """合格 → 自动发布到生产提示词版本（§8.1 行 1364）。"""
    scores = {name: 0.90 for name in METRIC_NAMES}
    decision = EvalGate().judge(FixtureMetricEvaluator(scores).score((), ()))
    support.eq(GateOutcome.PUBLISH, decision.outcome, "qualified -> publish")


def test_gate_manual_review_below_threshold() -> None:
    """不合格 → 标记需人工审核（§8.1 行 1365）。"""
    scores = {name: 0.90 for name in METRIC_NAMES}
    scores[FAITHFULNESS] = 0.84
    decision = EvalGate().judge(FixtureMetricEvaluator(scores).score((), ()))
    support.eq(GateOutcome.MANUAL_REVIEW, decision.outcome, "unqualified -> manual review")
    support.check(any("faithfulness" in r for r in decision.reasons), "reason recorded")


def test_gate_baseline_comparison_evidence() -> None:
    """两指标只做基线对比证据位，不自行设定门禁数值（疑问 2 A）。"""
    baseline = {ANSWER_RELEVANCY: 0.90, CONTEXT_PRECISION: 0.88}
    scores = {name: 0.90 for name in METRIC_NAMES}
    scores[CONTEXT_PRECISION] = 0.87
    decision = EvalGate(baseline).judge(FixtureMetricEvaluator(scores).score((), ()))
    support.eq(GateOutcome.MANUAL_REVIEW, decision.outcome, "below baseline -> review")
    support.eq((CONTEXT_PRECISION,), decision.below_baseline, "below-baseline dimension")
    at_baseline = FixtureMetricEvaluator({name: 0.90 for name in METRIC_NAMES}).score((), ())
    support.eq(GateOutcome.PUBLISH, EvalGate(baseline).judge(at_baseline).outcome,
               "at baseline -> publish")
    support.eq(GateOutcome.PUBLISH, EvalGate().judge(at_baseline).outcome,
               "no baseline configured -> no invented threshold")


def test_change_triggered_pipeline() -> None:
    """变更触发 → 批量推理 → 指标 → 门禁 四段整链闭环（应用场景 §11 行 180）。"""
    version = PromptVersion("v2", PROMPTS_DIR + "planner.md", "placeholder-git-sha")
    change = PromptChange(version, "pr-author", "prompt change")
    scores = {name: 0.90 for name in METRIC_NAMES}
    pipeline = EvalPipeline(FixtureBatchInference(), FixtureMetricEvaluator(scores), EvalGate())
    result = pipeline.run_on_change(change, TESTSET_PATH)
    support.eq(GateOutcome.PUBLISH, result.decision.outcome, "gate reached")
    support.eq(3, len(result.metrics.values), "three metrics registered (D23)")
    support.eq(version, result.version, "prompt version propagated")
    support.eq(GITOPS_FLOW, flow_for_change(), "PR -> CI eval -> merge publish")
    support.eq("prompt_versions", PROMPT_VERSIONS_TABLE, "version table")