"""Langfuse v4 observations 消费侧契约（§7.5 / §7.7 行 1329 / 1336）。

占位消费侧：只读 observations 做 tenant 分层抽样，不写 observation、不手工装配 OTel、
不形成第二套埋点（疑问 3 A）；真实 SDK 接入与 endpoint 由官方契约执行令 + 凭据停问点补齐。
"""

from collections import defaultdict
from dataclasses import dataclass
from typing import Iterable

from ragas_eval.contracts import LANGFUSE_V4_MODEL
SPAN_MAPPING = {
    "GENERATION": "llm-node",
    "TOOL": "mcp-skill-call",
    "RETRIEVER": "pgvector-retrieval",   # D32：按 S6 默认 pgvector 登记
}
OTLP_PATH = "v4 OTLP/HTTP path"
LEGACY_INGESTION = "not-used"
PYTHON_SDK_FLOOR = ">=4.7"
JS_TS_SDK_FLOOR = ">=5.4"
HELM_CHART_LINE = "v2"
MIGRATION_ORDER = ("upgrade-sdk", "switch-otlp", "migrate-evaluator-export", "upgrade-chart")
SINGLE_STACK_ANCHOR = "Spring AI Observation + Spring Boot 4 OTel starter"
DECLARATION = "anchor-only-not-declared"
ASSERTION_PHASE = "11"


@dataclass(frozen=True)
class ObservationSample:
    observation_id: str
    trace_id: str
    tenant_id: str
    span_type: str
    invocation_id: str


def stratified_sample(
    observations: Iterable[ObservationSample], per_tenant: int = 1
) -> tuple[ObservationSample, ...]:
    """按 tenant_id 分层抽样，避免头部租户淹没长尾（§7.7 行 1336）。"""
    buckets: dict[str, list[ObservationSample]] = defaultdict(list)
    for obs in observations:
        if obs.tenant_id:
            buckets[obs.tenant_id].append(obs)
    picked: list[ObservationSample] = []
    for tenant in sorted(buckets):
        picked.extend(buckets[tenant][:per_tenant])
    return tuple(picked)


def has_required_tags(obs: ObservationSample) -> bool:
    """observation 上写 trace_id / tenant_id（§7.5 行 1288）。"""
    return bool(obs.trace_id and obs.tenant_id and obs.span_type in SPAN_MAPPING)