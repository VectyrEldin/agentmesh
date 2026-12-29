"""Langfuse v4 消费侧与费用归因用例（疑问 3 A / §7.5 / §7.7）。"""

from observability.cost_attribution import (
    COMPRESSION_METRIC, DEGRADATION_ALERT_ATTACHMENT, DEGRADATION_ALERT_SEVERITY,
    EVAL_DATASET_REFLOW, GITOPS_RETRIGGER, IDEMPOTENCY_ANCHOR,
    INVOCATION_ID_ANCHOR, RETRY_TRACE_POLICY, TOKEN_COSTS_TABLE,
    TOKEN_COST_METRIC, TokenUsage, aggregate_session, degradation_alert,
)
from observability.observation_sample import (
    HELM_CHART_LINE, JS_TS_SDK_FLOOR, LANGFUSE_V4_MODEL, LEGACY_INGESTION,
    MIGRATION_ORDER, OTLP_PATH, PYTHON_SDK_FLOOR, SINGLE_STACK_ANCHOR,
    SPAN_MAPPING, ObservationSample, has_required_tags, stratified_sample,
)
from tests import support


def _sample(tenant: str, n: int, span: str = "GENERATION") -> tuple[ObservationSample, ...]:
    return tuple(
        ObservationSample(f"obs-{tenant}-{i}", f"trace-{tenant}-{i}", tenant, span, "inv-1")
        for i in range(n)
    )


def test_v4_model_and_sdk_floors() -> None:
    support.eq("observations-first", LANGFUSE_V4_MODEL, "§7.5 model")
    support.eq(">=4.7", PYTHON_SDK_FLOOR, "python sdk compatibility floor (D25)")
    support.eq(">=5.4", JS_TS_SDK_FLOOR, "js/ts sdk compatibility floor (D25)")
    support.eq("v4 OTLP/HTTP path", OTLP_PATH, "ingestion path")
    support.eq("not-used", LEGACY_INGESTION, "legacy ingestion forbidden")
    support.eq("v2", HELM_CHART_LINE, "helm chart line")
    support.eq(("upgrade-sdk", "switch-otlp", "migrate-evaluator-export", "upgrade-chart"),
               MIGRATION_ORDER, "§7.5 migration order")


def test_span_mapping_default_pgvector() -> None:
    support.eq({"GENERATION": "llm-node", "TOOL": "mcp-skill-call",
                "RETRIEVER": "pgvector-retrieval"}, SPAN_MAPPING,
               "span mapping with default pgvector (D32)")
    support.eq("Spring AI Observation + Spring Boot 4 OTel starter", SINGLE_STACK_ANCHOR,
               "single-stack attribution, no bypass instrumentation")


def test_stratified_sampling() -> None:
    observations = _sample("t-head", 20) + _sample("t-tail", 2)
    picked = stratified_sample(observations, per_tenant=1)
    support.eq(2, len(picked), "one per tenant, head tenant cannot flood long tail")
    support.eq(("t-head", "t-tail"), tuple(o.tenant_id for o in picked),
               "tenant layer preserved")
    support.eq(0, len(stratified_sample(_sample("", 3))), "empty tenant excluded")


def test_required_tags() -> None:
    support.check(has_required_tags(_sample("t-1", 1)[0]), "trace_id / tenant_id / span type")
    support.check(not has_required_tags(
        ObservationSample("o", "", "t-1", "GENERATION", "inv-1")), "missing trace_id")
    support.check(not has_required_tags(
        ObservationSample("o", "tr", "t-1", "UNKNOWN", "inv-1")), "unknown span type")


def test_session_cost_attribution() -> None:
    usages = (
        TokenUsage("s-1", "t-1", "planner", "model-a", 100, 50, "tr-1"),
        TokenUsage("s-1", "t-1", "planner", "model-a", 20, 10, "tr-2"),
        TokenUsage("s-2", "t-2", "reviewer", "model-b", 30, 40, "tr-3"),
    )
    buckets = aggregate_session(usages)
    # 三条会话用量按 (tenant, agent, model) 三维聚合为两组；同组两条相加 = 180。
    support.eq(3, len(usages), "three session usages as input")
    support.eq(2, len(buckets), "tenant / agent / model three-way split")
    support.eq(("t-1", "planner", "model-a", 180),
               (buckets[0].tenant_id, buckets[0].agent, buckets[0].model, buckets[0].tokens),
               "session aggregation")
    support.eq("token_costs", TOKEN_COSTS_TABLE, "write target evidence only")
    support.eq("agentmesh.agent.token.cost", TOKEN_COST_METRIC, "metric evidence only")
    support.eq("agentmesh.context.compressions", COMPRESSION_METRIC, "compression linkage")
    support.eq("Idempotency-Key", IDEMPOTENCY_ANCHOR, "idempotency anchor")


def test_degradation_alert_and_closure() -> None:
    alert = degradation_alert("faithfulness", 0.90, 0.85)
    support.eq("Sev-1", alert["severity"], "§7.7 Sev-1 issue")
    support.eq("langfuse-trace-link", alert["attachment"], "trace link")
    support.eq({}, degradation_alert("faithfulness", 0.90, 0.91), "no alert above baseline")
    support.eq("independent-span-per-retry", RETRY_TRACE_POLICY, "retry trace policy")
    support.eq("invocationId", INVOCATION_ID_ANCHOR, "single-stack attribution key")
    support.eq("auto-reflow-to-eval-dataset", EVAL_DATASET_REFLOW, "eval dataset reflow")
    support.eq("prompt-gitops-new-eval-round", GITOPS_RETRIGGER, "GitOps retrigger")