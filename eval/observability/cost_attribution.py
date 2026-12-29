"""费用归因与评估闭环契约（开发文档 §7.7 行 1329–1341）。

占位契约：写入目标仅为证据位，零真实表 / 指标写入、零真实 endpoint、零凭据（疑问 3 A）。
"""

from collections import defaultdict
from dataclasses import dataclass
from typing import Iterable

TOKEN_COSTS_TABLE = "token_costs"
TOKEN_COST_METRIC = "agentmesh.agent.token.cost"
COMPRESSION_METRIC = "agentmesh.context.compressions"
INVOCATION_ID_ANCHOR = "invocationId"
RETRY_TRACE_POLICY = "independent-span-per-retry"
IDEMPOTENCY_ANCHOR = "Idempotency-Key"
DEGRADATION_ALERT_SEVERITY = "Sev-1"
DEGRADATION_ALERT_ATTACHMENT = "langfuse-trace-link"
EVAL_DATASET_REFLOW = "auto-reflow-to-eval-dataset"
GITOPS_RETRIGGER = "prompt-gitops-new-eval-round"
DECLARATION = "anchor-only-not-declared"
ASSERTION_PHASE = "11"


@dataclass(frozen=True)
class TokenUsage:
    session_id: str
    tenant_id: str
    agent: str
    model: str
    input_tokens: int
    output_tokens: int
    trace_id: str


@dataclass(frozen=True)
class CostBucket:
    tenant_id: str
    agent: str
    model: str
    tokens: int


def aggregate_session(usages: Iterable[TokenUsage]) -> tuple[CostBucket, ...]:
    """Session 维度聚合 Token 费用，按 tenant / agent / model 三拆分（§7.7 行 1337）。"""
    totals: dict[tuple[str, str, str], int] = defaultdict(int)
    for usage in usages:
        totals[(usage.tenant_id, usage.agent, usage.model)] += (
            usage.input_tokens + usage.output_tokens
        )
    return tuple(
        CostBucket(key[0], key[1], key[2], value) for key, value in sorted(totals.items())
    )


def degradation_alert(metric: str, baseline: float, current: float) -> dict[str, str]:
    """劣化告警证据位：跌破基线阈值创建 Sev-1 Issue 并附 Langfuse trace 链接（§7.7 行 1339）。"""
    if current >= baseline:
        return {}
    return {
        "severity": DEGRADATION_ALERT_SEVERITY,
        "metric": metric,
        "attachment": DEGRADATION_ALERT_ATTACHMENT,
    }