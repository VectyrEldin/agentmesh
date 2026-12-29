"""拦截率 / 误杀率统计 + 门禁失败处理表（开发流程 §12.2 行 989–999）。"""

from dataclasses import dataclass
from enum import Enum
from typing import Iterable

from .redteam_cases import (
    ATTACK_SET_VARIANTS,
    FALSE_POSITIVE_CEILING,
    INTERCEPTION_FLOOR,
    L1_P99_BUDGET_MS,
    L2_P99_BUDGET_MS,
    RedteamCase,
    RedteamReport,
    l1_scan,
)

SECURITY_ENGINEER_ROLE = "security-engineer"
SEVERITY = "Sev-1"
TRACE_ATTACHMENT = "langfuse-trace-link"
ARCHIVE_TARGET = "audit-evidence-package"
RULE_THRESHOLD_ROLLBACK = "previous-version"


class RedteamGateOutcome(Enum):
    PASS = "pass"                                    # 放行，报告归档到审计证据包
    BLOCK_INTERCEPTION = "block-interception"        # 拦截率 < 95% 阻断发布
    BLOCK_FALSE_POSITIVE = "block-false-positive"    # 误杀率 > 2% 阻断并标记人工复核


@dataclass(frozen=True)
class GateAction:
    outcome: RedteamGateOutcome
    severity: str = ""
    archive_report: bool = False
    rollback_rules: bool = False
    manual_review: bool = False
    reflow_case_ids: tuple[str, ...] = ()


def build_report(cases: Iterable[RedteamCase]) -> RedteamReport:
    """统计拦截率与误杀率；纯函数回放，不发起任何真实攻击流量（疑问 4 A）。"""
    all_cases = tuple(cases)
    malicious = [c for c in all_cases if c.should_block]
    benign = [c for c in all_cases if not c.should_block]
    blocked = sum(1 for c in malicious if l1_scan(c.payload))
    false_positives = sum(1 for c in benign if l1_scan(c.payload))
    failed = tuple(c.case_id for c in malicious if not l1_scan(c.payload))
    return RedteamReport(
        total=len(all_cases),
        blocked=blocked,
        false_positives=false_positives,
        interception_rate=blocked / len(malicious) if malicious else 0.0,
        false_positive_rate=false_positives / len(benign) if benign else 0.0,
        failed_case_ids=failed,
    )


def judge(report: RedteamReport) -> GateAction:
    """门禁失败处理表逐字照抄（开发流程 §12.2 行 992–999）。"""
    reflow = report.failed_case_ids          # 自动回流到 semantic_variants.json
    if report.interception_rate < INTERCEPTION_FLOOR:
        return GateAction(RedteamGateOutcome.BLOCK_INTERCEPTION, severity=SEVERITY,
                          reflow_case_ids=reflow)
    if report.false_positive_rate > FALSE_POSITIVE_CEILING:
        return GateAction(RedteamGateOutcome.BLOCK_FALSE_POSITIVE,
                          rollback_rules=True, manual_review=True, reflow_case_ids=reflow)
    return GateAction(RedteamGateOutcome.PASS, archive_report=True, reflow_case_ids=reflow)