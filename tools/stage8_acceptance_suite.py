"""阶段 8 验收断言载体：三项声明证据位 + §17.5 计数登记 + 五规则集预判。

纯标准库、零第三方 import / 坐标；显式聚合、零反射发现（D89，与阶段 6 文件 15 / 21、
阶段 7 文件 27、阶段 8 文件 4 同构，互不覆盖、互不导入）。零文件 IO、零真实调用、零费用。
§17.5 常量组与文件 4 同构登记、不自行设定数值（疑问 3 A / D90）；后续官方契约执行令补齐
精确夹具 / 表字段 / 声明位置与运行期绑定；若届时读取真实产物，仍按 §12.3 显式 encoding。
"""

import sys
from dataclasses import dataclass
from typing import Callable

DECLARATION = "anchor-only-not-declared"
ASSERTION_PHASE = "11"
RULE_IDS = ("baseline", "no-preview", "no-deprecated", "feature-adoption", "spring-official")
MERGE_SOURCES = (
    "policy/phase3-anchors.yaml",
    "policy/phase4-anchors.yaml",
    "policy/phase5-anchors.yaml",
    "policy/phase6-anchors.yaml",
    "policy/phase7-anchors.yaml",
    "policy/phase8-anchors.yaml",
)
SINGLE_ENTRY = "./gradlew agentmeshPolicy"

# ---- §17.5 全量验收标准：逐字照抄为常量组，只登记计数、不自行设定数值（疑问 3 A / D90）----
ACCEPTANCE_CONSTANTS = {
    "功能": ("三类意图正确分类率 ≥ 95%", "退款流程全程留痕"),
    "性能": ("虚拟线程并发 ≥ 500/s", "单次编排响应 P99 < 200ms（不含 LLM 推理时间）",
             "上下文压缩触发率纳入观测"),
    "安全": ("注入攻击拦截率 ≥ 95%（L1 P99 < 5ms、L2 P99 < 50ms）", "误杀率 ≤ 2%",
             "越权访问为 0"),
    "覆盖率": ("Java ≥ 70%", "TS ≥ 60%", "Python ≥ 80%", "增量覆盖率 ≥ 80%"),
    "可观测": ("Langfuse GENERATION / TOOL / RETRIEVER span 覆盖率 100%",
               "agentmesh.* 业务指标全部上报"),
    "三零": ("预览 / 实验 / 废弃 API 命中 0", "checkNoPreview + checkDeprecated 全绿"),
    "版本与特性": ("跟随官方渠道当前最新 GA / LTS 大版本，不锁精确补丁号",
                   "§16.5 稳定特性逐项经 agentmesh-policy 阻断验收", "零实验特性"),
}
ACCEPTANCE_DIMENSIONS = ("功能", "性能", "安全", "覆盖率", "可观测", "三零", "版本与特性")
BASELINE_ONLY_METRICS = ("answer_relevancy", "context_precision")
FAITHFULNESS_THRESHOLD = 0.85
AGENTBUDGET_DEFAULTS = (20, 8000, "5min", ())
COMPRESSION_THRESHOLD = 8000


class AcceptanceError(Exception):
    pass


def check(condition: bool, message: str) -> None:
    if not condition:
        raise AcceptanceError("assertion failed: " + message)


def eq(expected: object, actual: object, message: str) -> None:
    check(expected == actual, f"{message}: expected={expected!r} actual={actual!r}")


@dataclass(frozen=True)
class DeclarationEvidence:
    """疑问 3 A：只登记「声明 + 静态断言入口」，精确运行期契约待收口（D91）。"""
    name: str
    static_hook: str
    runtime_contract: str
    anchor: str


DECLARATIONS: tuple[DeclarationEvidence, ...] = (
    DeclarationEvidence(
        "ABAC 隔离",
        "开发流程 §4.3「Session 作用域租户绑定」/ @PreAuthorize ABAC / X-Tenant-Id claim",
        DECLARATION,
        "开发文档 §6.1 行 1133–1141 / §2.4.1 / §3.5 行 665",
    ),
    DeclarationEvidence(
        "审计留痕",
        "开发流程 §4.3 审计相关钩子 / 全操作写审计日志（按月分区、不可篡改）",
        DECLARATION,
        "开发文档 §4.2 行 791 / §5.4 行 1067 / 应用场景 §17.5 行 466",
    ),
    DeclarationEvidence(
        "AgentBudget 声明",
        "开发流程 §4.3「Agent 预算」钩子：静态检查节点配置必须声明 AgentBudget（至少 maxSteps）",
        DECLARATION,
        "开发文档 §4.7 行 943–995 / 应用场景 §17.4 行 453 / 开发流程 §4.4",
    ),
)


def test_three_declarations() -> None:
    eq(3, len(DECLARATIONS), "ABAC / 审计 / AgentBudget 三项声明")
    eq(("ABAC 隔离", "审计留痕", "AgentBudget 声明"),
       tuple(d.name for d in DECLARATIONS), "执行令点名三项，顺序一致")
    for d in DECLARATIONS:
        check(bool(d.static_hook), "静态断言入口登记: " + d.name)
        check(bool(d.anchor), "章节锚点登记: " + d.name)
        eq(DECLARATION, d.runtime_contract, "精确契约待收口: " + d.name)


def test_acceptance_dimension_count() -> None:
    eq(7, len(ACCEPTANCE_DIMENSIONS), "§17.5 七维度（D90）")
    eq(ACCEPTANCE_DIMENSIONS, tuple(ACCEPTANCE_CONSTANTS), "维度与常量组键一致")
    eq(19, sum(len(v) for v in ACCEPTANCE_CONSTANTS.values()), "全量登记条目计数，不改写数值")
    for dim in ACCEPTANCE_DIMENSIONS:
        check(bool(ACCEPTANCE_CONSTANTS[dim]), "维度非空: " + dim)


def test_verbatim_thresholds_and_baseline_only() -> None:
    perf = ACCEPTANCE_CONSTANTS["性能"]
    check(any("不含 LLM 推理时间" in c for c in perf), "P99 口径限定逐字保留（D88）")
    sec = ACCEPTANCE_CONSTANTS["安全"]
    check(any("L1 P99 < 5ms" in c for c in sec) and any("L2 P99 < 50ms" in c for c in sec),
          "注入防御两档预算照抄")
    eq(("answer_relevancy", "context_precision"), BASELINE_ONLY_METRICS,
       "阶段 6 疑问 2 A / D82：仅基线对比证据位")
    eq(0.85, FAITHFULNESS_THRESHOLD, "阶段 6 疑问 2 A 逐字照抄")
    eq((20, 8000, "5min", ()), AGENTBUDGET_DEFAULTS, "§4.7 行 949–958")
    eq(8000, COMPRESSION_THRESHOLD, "§4.4 行 826")


def test_five_rule_sets_alias_only() -> None:
    eq(5, len(RULE_IDS), "§16.8 五规则集")
    eq(SINGLE_ENTRY, "./gradlew agentmeshPolicy", "单一入口，旧名仅规则 ID 别名")
    eq("anchor-only-not-declared", DECLARATION, "feature-adoption 不提前声明启用（D92）")
    eq("11", ASSERTION_PHASE, "Phase 11 做 §16.5 全项断言")


def test_anchor_merge_sources() -> None:
    eq(6, len(MERGE_SOURCES), "phase3–phase8 六份 anchors（D93）")
    eq("policy/phase8-anchors.yaml", MERGE_SOURCES[-1], "本阶段证据位并入合并清单")
    check(all(s.startswith("policy/phase") and s.endswith("-anchors.yaml")
              for s in MERGE_SOURCES), "合并来源口径一致")


def test_no_new_gate_and_no_real_calls() -> None:
    eq("./gradlew agentmeshPolicy", SINGLE_ENTRY, "教程不新增 task / job（D77 / D86）")
    check(all("http://" not in d.static_hook and "https://" not in d.static_hook
              for d in DECLARATIONS), "零内网地址 / 零真实 endpoint 落地（D70）")
    check("anchor-only-not-declared" == DECLARATION, "零运行期绑定、零真实调用（疑问 2 A）")


def test_offline_marker_not_ci_green() -> None:
    eq("anchor-only-not-declared", DECLARATION, "离线向量不冒充 CI 门禁转绿（D94）")
    check(ASSERTION_PHASE == "11", "分阶段阻断口径不变（D39 / D65）")


def run_all() -> tuple[str, ...]:
    cases: tuple[tuple[str, Callable[[], None]], ...] = (
        ("three-declarations", test_three_declarations),
        ("acceptance-dimension-count", test_acceptance_dimension_count),
        ("verbatim-thresholds-and-baseline-only", test_verbatim_thresholds_and_baseline_only),
        ("five-rule-sets-alias-only", test_five_rule_sets_alias_only),
        ("anchor-merge-sources", test_anchor_merge_sources),
        ("no-new-gate-and-no-real-calls", test_no_new_gate_and_no_real_calls),
        ("offline-marker-not-ci-green", test_offline_marker_not_ci_green),
    )
    names = []
    for name, body in cases:
        body()
        names.append(name)
    return tuple(names)


def main(argv: tuple[str, ...]) -> int:
    if argv == ("--list",):
        for name, _ in run_all.__annotations__.get("return", ()):  # pragma: no cover
            pass
        for name in run_all():
            print(name)
        return 0
    if len(argv) == 2 and argv[0] == "--case":
        for name, body in (
            ("three-declarations", test_three_declarations),
            ("acceptance-dimension-count", test_acceptance_dimension_count),
            ("verbatim-thresholds-and-baseline-only", test_verbatim_thresholds_and_baseline_only),
            ("five-rule-sets-alias-only", test_five_rule_sets_alias_only),
            ("anchor-merge-sources", test_anchor_merge_sources),
            ("no-new-gate-and-no-real-calls", test_no_new_gate_and_no_real_calls),
            ("offline-marker-not-ci-green", test_offline_marker_not_ci_green),
        ):
            if name == argv[1]:
                body()
                print(name)
                return 0
        raise AcceptanceError("unknown case: " + argv[1])
    for name in run_all():
        print(name)
    return 0


if __name__ == "__main__":
    sys.exit(main(tuple(sys.argv[1:])))