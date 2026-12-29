"""阶段 8 教程离线验证载体：TutorialStep / ExpectedResult + 内存固定测试向量。

纯标准库、零第三方 import / 坐标；显式聚合、零反射发现（D83，与阶段 6 文件 15 / 21、
阶段 7 文件 27 同类，互不覆盖、互不导入）。零文件 IO、零真实调用、零费用（疑问 1 A / 2 A）。
后续官方契约执行令补齐精确运行期绑定与夹具；若届时读取真实产物，仍按 §12.3 显式 encoding。
"""

import sys
from dataclasses import dataclass
from typing import Callable

DECLARATION = "anchor-only-not-declared"
ASSERTION_PHASE = "11"

# ---- §17.5 全量验收标准：逐字照抄为常量，不自行设定数值（疑问 3 A / D73 / D88）----
INTENT_CLASSIFICATION_FLOOR = 0.95
VIRTUAL_THREAD_CONCURRENCY_FLOOR = 500
ORCHESTRATION_P99_CEILING_MS = 200
ORCHESTRATION_P99_NOTE = "不含 LLM 推理时间"
INJECTION_INTERCEPTION_FLOOR = 0.95
L1_P99_BUDGET_MS = 5
L2_P99_BUDGET_MS = 50
FALSE_POSITIVE_CEILING = 0.02
UNAUTHORIZED_ACCESS = 0
SPAN_COVERAGE = 1.0
JAVA_COVERAGE_FLOOR = 0.70
TS_COVERAGE_FLOOR = 0.60
PYTHON_COVERAGE_FLOOR = 0.80
INCREMENTAL_COVERAGE_FLOOR = 0.80
FAITHFULNESS_THRESHOLD = 0.85
BASELINE_ONLY_METRICS = ("answer_relevancy", "context_precision")
COMPRESSION_THRESHOLD = 8000
AGENTBUDGET_DEFAULTS = (20, 8000, "5min", ())

SECTIONS = ("env-setup", "memory-tuning", "startup", "support-workflow", "verification")
CHAIN_KNOWLEDGE_QA = ("doc-load", "kb-vectorize", "semantic-search", "compress",
                      "llm-generate", "citation")
CHAIN_CUSTOMER_SERVICE = ("intent-classify", "conditional-branch", "tool-call",
                          "reply-or-handoff")
DEPLOY_PROFILE = "Dep-B,Dep-C,Dep-D"
DEFAULT_CONTAINERS = 4
PGVECTOR_FLOOR = "0.8.7"
REDIS_PORT_PROVIDER = "本机 Redis 容器"
MAXRAM_PERCENTAGE = 40
ZGC = True

# 并列口径：登记、不删任一、不裁决（D67 / D68 / D87）
STARTUP_COMMANDS = (
    "./gradlew bootRun",
    "pnpm dev",
    "./gradlew bootRun --args='--spring.profiles.active=dev'",
    "pnpm -r dev",
)
STAGGER_COMMANDS = (
    "docker compose -f deploy/dev/compose.dev.yml stop kafka minio",
    "docker compose stop kafka minio qdrant",
)
# 四工具名与图示口径并列（D72 / D71）
TOOL_SYMBOLS = ("query_order", "search_kb", "create_ticket", "initiate_refund",
                "issue_refund", "自动退款 MCP", "创建工单 MCP")
CONTRACT_SYMBOLS = ("ToolCallback", "ModuleLayer", "Streamable HTTP",
                    "agentmesh plugin init --sandbox L1", "Ed25519 签名", "提示词 GitOps 门禁")


class StepError(Exception):
    pass


def check(condition: bool, message: str) -> None:
    if not condition:
        raise StepError("assertion failed: " + message)


def eq(expected: object, actual: object, message: str) -> None:
    check(expected == actual, f"{message}: expected={expected!r} actual={actual!r}")


@dataclass(frozen=True)
class ExpectedResult:
    marker: str
    assertions: tuple[str, ...]


@dataclass(frozen=True)
class TutorialStep:
    step_id: str
    section: str
    command_evidence: tuple[str, ...]
    expected: ExpectedResult
    anchor: str


def _step(step_id: str, section: str, commands: tuple[str, ...], anchor: str,
          *assertions: str) -> TutorialStep:
    return TutorialStep(step_id, section, commands,
                        ExpectedResult("step-pass:" + step_id, assertions or ("registered",)),
                        anchor)


STEPS: tuple[TutorialStep, ...] = (
    # §1 环境搭建（开发流程 §3.1–§3.4）
    _step("version-floor", "env-setup", ("bash deploy/dev/init-dev.sh",), "开发流程 §3.2 第 1 项",
          "主版本 ≥ 兼容下限", "不比对补丁号"),
    _step("deploy-profile", "env-setup", ("bash deploy/dev/init-dev.sh",), "开发流程 §3.2 第 2 项",
          "三档齐全且顺序固定"),
    _step("four-containers", "env-setup",
          ("docker compose -f deploy/dev/compose.dev.yml up -d --wait",), "开发流程 §3.2 第 3 项",
          "默认 4 容器", "Qdrant 仅 vector-qdrant 可选 profile", "非部署 down 即停"),
    _step("pnpm-frozen", "env-setup", ("pnpm install --frozen-lockfile",), "开发流程 §3.2 第 4 项",
          "先校验 allowBuilds"),
    _step("uv-sync", "env-setup", ("cd eval && uv sync",), "开发流程 §3.2 第 5 项",
          "双锁由本机首次生成后入库"),
    _step("flyway", "env-setup", ("./gradlew flywayMigrate",), "开发流程 §3.2 第 6 项",
          "CREATE EXTENSION IF NOT EXISTS vector", "ALTER EXTENSION vector UPDATE",
          "会话表纳入迁移 R2"),
    _step("pgvector-floor", "env-setup", ("bash deploy/dev/assert_pgvector.sh",),
          "开发流程 §3.2 第 6 项 / 附录 C 行 1074", "自托管 ≥ 0.8.7"),
    _step("probe", "env-setup", ("bash deploy/dev/probe.sh",), "开发流程 §3.2 第 8 项",
          "ss -lntp", "curl /actuator/health", "redis-cli ping", "6379 由本机 Redis 容器提供"),
    _step("policy-gate", "env-setup", ("./gradlew agentmeshPolicy --no-daemon",),
          "开发流程 §3.2 第 9 项 / §16.8", "五规则集单一入口", "不新增 task / job"),

    # §2 16GB 调优（开发流程 §3.1 行 149–151 / 附录 C 行 1076–1078）
    _step("memory-profile-precheck", "memory-tuning",
          ("java -version", "node --version", "pnpm --version", "archlinux-java status",
           "docker compose ps", "ss -lntp"), "开发流程 §3.1 行 152", "16GB 单机画像"),
    _step("jvm-heap", "memory-tuning",
          ('export JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=40 -XX:+UseZGC -Xms256m"',),
          "开发流程 §3.1 行 149", "MaxRAMPercentage=40", "ZGC", "禁写死堆上限"),
    _step("container-mem-limit", "memory-tuning", ("compose.dev.yml mem_limit",),
          "开发流程 §3.1 行 150", "依赖容器配额声明齐备"),
    _step("stagger-a", "memory-tuning", (STAGGER_COMMANDS[0],), "附录 C 行 1078",
          "仅留 PG + Redis + 编排"),
    _step("stagger-b", "memory-tuning", (STAGGER_COMMANDS[1],), "开发流程 §3.1 行 150",
          "默认 4 容器无 Qdrant", "qdrant 字样仅可选 profile 证据位"),
    _step("model-stagger", "memory-tuning", ("本地模型错峰",), "开发流程 §3.1 行 151",
          "显存独立", "不升级内存"),

    # §3 启动（C2 / 开发流程 §5 / §8.4 / 附录 C）
    _step("bootrun", "startup", (STARTUP_COMMANDS[0],), "开发文档 §1.3 行 88", "JVM 直跑业务进程"),
    _step("pnpm-dev", "startup", (STARTUP_COMMANDS[1],), "开发文档 §1.3 行 88", "画布 + 控制台"),
    _step("bootrun-args", "startup", (STARTUP_COMMANDS[2],), "开发流程 §8.4 行 747", "并列口径"),
    _step("pnpm-r-dev", "startup", (STARTUP_COMMANDS[3],), "开发流程 附录 C 行 1054", "并列口径"),
    _step("dev-local-shape", "startup", ("bash deploy/dev/probe.sh",),
          "开发文档 §1.3.1 行 114", "非部署非生产", "不产晋级制品", "verify-arch 全程阻断"),

    # §4 智能客服工作流（应用场景 §17.1–§17.4 / §4）
    _step("intent-three-classes", "support-workflow", ("查订单 / 退换货 / 产品咨询",),
          "应用场景 §17.1 / §17.2 ①", "3 类意图", "人工转接规则"),
    _step("mcp-tools-evidence", "support-workflow", TOOL_SYMBOLS + CONTRACT_SYMBOLS,
          "应用场景 §17.2 ② / 开发文档 §2.1", "按原名登记证据位", "零真实 SDK 调用",
          "零精确坐标"),
    _step("plugin-lifecycle", "support-workflow",
          ("agentmesh plugin init --sandbox L1", "编码", "Ed25519 签名", "发布到插件市场"),
          "应用场景 §17.2 ③ / 开发流程 §8.1–§8.6", "零真实私钥", "零内网地址落地"),
    _step("canvas-stategtaph", "support-workflow",
          ("意图分类 → 条件分支 → 工具调用 → 回复/转人工", "StateGraph 实例化"),
          "应用场景 §17.2 ④ / §17.3", "图示节点名按原名登记"),
    _step("security-declaration", "support-workflow",
          ("spring-security-oauth2-authorization-server", "@PreAuthorize ABAC",
           "InjectionDetectionService", "审计分区表"), "应用场景 §17.2 ⑤ / 开发文档 §6.1",
          "声明 + 静态断言入口证据位"),
    _step("ragas-gate", "support-workflow",
          ("Python 3.15 + RAGAS", "faithfulness", "answer_relevancy", "提示词 GitOps 门禁"),
          "应用场景 §17.2 ⑥ / 开发文档 §8", "faithfulness ≥ 0.85",
          "answer_relevancy 仅基线对比证据位"),
    _step("agentbudget-declaration", "support-workflow",
          ("AgentBudget（20 / 8000 / 5min / 工具白名单）", "SSE 断连取消"),
          "应用场景 §17.4 行 453 / 开发文档 §4.7", "静态钩子登记", "声明位置收口"),
    _step("pgvector-evidence", "support-workflow",
          ("vector.store.backend=pgvector", "HNSW / IVFFlat + halfvec + hnsw.iterative_scan",
           "PG 全文检索 + RRF"), "应用场景 §17.4 行 454 / 开发文档 §5.5",
          "Qdrant 仅可选性能档"),
    _step("otel-evidence", "support-workflow",
          ("spring-boot-starter-opentelemetry", "spring.reactor.context-propagation=auto",
           "Langfuse v4 Trace"), "应用场景 §17.2 ⑨ / 开发文档 §7.1 / §7.6",
          "三类 span 覆盖率 100% 登记"),

    # §5 验证清单：两条编排逻辑逐项（应用场景 §3 行 74 / §4 行 87 / §17.3）
    _step("doc-load", "verification", ("MCP 文档源 / embedding 入库链路",),
          "应用场景 §3 行 74 / §13.2 行 224", "零真实抓取"),
    _step("kb-vectorize", "verification", ("VectorStore.upsert()", "vector.store.backend=pgvector"),
          "开发文档 §5.5 行 1105", "配置证据位"),
    _step("semantic-search", "verification",
          ("similaritySearch(float[], SearchRequest)", "hnsw.iterative_scan", "PG 全文检索 + RRF"),
          "开发文档 §5.5 行 1084 / 1105", "Qdrant 性能档仅证据位"),
    _step("compress", "verification", ("CompressionPolicyRouter 选摘要 / 滑动窗口 / 关键节点保留",),
          "开发文档 §4.4 行 826 / 应用场景 §17.4 行 447", "COMPRESSION_THRESHOLD = 8000"),
    _step("llm-generate", "verification", ("ChatClient + 显式 ToolCallback",),
          "开发文档 §2.1 / §16.5", "零真实 LLM 推理", "零凭据", "零费用"),
    _step("citation", "verification", ("引用溯源 + ABAC 数据隔离",),
          "应用场景 §3 行 73 / 开发文档 §6", "引用标注与 ABAC 隔离并列登记"),
    _step("intent-classify", "verification", ("查订单 / 退换货 / 产品咨询",),
          "应用场景 §17.1 / §17.5 行 466", "分类率 ≥ 95% 登记", "统计口径收口"),
    _step("conditional-branch", "verification",
          ("金额判断 / ≤阈值 / >阈值 / 人工审批 / 创建工单 MCP 兜底",),
          "应用场景 §17.3", "不自设金额阈值"),
    _step("tool-call", "verification", TOOL_SYMBOLS + CONTRACT_SYMBOLS,
          "应用场景 §17.2 ② / §17.3", "零真实 MCP 调用"),
    _step("reply-or-handoff", "verification", ("自动回复 / 转人工 / 自动建工单",),
          "应用场景 §17.1 / §17.3", "并列口径登记"),
    _step("abac-declaration", "verification",
          ("@PreAuthorize ABAC", "X-Tenant-Id claim", "SET LOCAL app.current_tenant", "RLS"),
          "开发文档 §6.1 / §2.4.1 / 开发流程 §4.3", "越权访问为 0 登记", "精确夹具收口"),
    _step("audit-declaration", "verification",
          ("审计日志按月分区", "agentmesh.audit.logs 6 分区 30 天", "event_id 幂等"),
          "开发文档 §4.2 行 791 / §5.4 行 1067", "退款流程全程留痕", "精确表字段收口"),
)


def step_ids() -> tuple[str, ...]:
    return tuple(s.step_id for s in STEPS)


def find_step(step_id: str) -> TutorialStep:
    for step in STEPS:
        if step.step_id == step_id:
            return step
    raise StepError("unknown step: " + step_id)


def run_step(step_id: str) -> str:
    step = find_step(step_id)
    check(step.section in SECTIONS, "section registered")
    check(bool(step.command_evidence), "command evidence registered: " + step_id)
    check(bool(step.expected.assertions), "expected assertions registered: " + step_id)
    check(bool(step.anchor), "anchor registered: " + step_id)
    eq("step-pass:" + step_id, step.expected.marker, "expected result marker")
    return step.expected.marker


def test_five_sections() -> None:
    eq(5, len(SECTIONS), "five tutorial sections")
    eq(SECTIONS, ("env-setup", "memory-tuning", "startup", "support-workflow", "verification"),
       "section order")


def test_two_chains() -> None:
    eq(6, len(CHAIN_KNOWLEDGE_QA), "知识问答链路 6 步")
    eq(4, len(CHAIN_CUSTOMER_SERVICE), "智能客服链路 4 步")
    ids = set(step_ids())
    check(set(CHAIN_KNOWLEDGE_QA) <= ids and set(CHAIN_CUSTOMER_SERVICE) <= ids,
          "both chains registered as steps (D75)")


def test_every_step_vector() -> None:
    eq(len(STEPS), len(set(step_ids())), "no duplicate step id")
    for step in STEPS:
        eq(step.expected.marker, run_step(step.step_id), "offline vector: " + step.step_id)


def test_documented_thresholds_verbatim() -> None:
    eq(0.95, INTENT_CLASSIFICATION_FLOOR, "§17.5 行 466")
    eq(500, VIRTUAL_THREAD_CONCURRENCY_FLOOR, "§17.5 行 467")
    eq(200, ORCHESTRATION_P99_CEILING_MS, "§17.5 行 467")
    eq("不含 LLM 推理时间", ORCHESTRATION_P99_NOTE, "口径限定逐字保留 (D88)")
    eq(0.95, INJECTION_INTERCEPTION_FLOOR, "§17.5 行 468")
    eq(5, L1_P99_BUDGET_MS, "§17.5 行 468")
    eq(50, L2_P99_BUDGET_MS, "§17.5 行 468")
    eq(0.02, FALSE_POSITIVE_CEILING, "§17.5 行 468")
    eq(0, UNAUTHORIZED_ACCESS, "§17.5 行 468")
    eq(1.0, SPAN_COVERAGE, "§17.5 行 470")
    eq((0.70, 0.60, 0.80),
       (JAVA_COVERAGE_FLOOR, TS_COVERAGE_FLOOR, PYTHON_COVERAGE_FLOOR), "§17.5 行 469")
    eq(0.80, INCREMENTAL_COVERAGE_FLOOR, "§17.5 行 469")
    eq((20, 8000, "5min", ()), AGENTBUDGET_DEFAULTS, "§4.7 行 949–958")
    eq(8000, COMPRESSION_THRESHOLD, "§4.4 行 826")


def test_baseline_only_and_evidence_phase() -> None:
    eq(("answer_relevancy", "context_precision"), BASELINE_ONLY_METRICS,
       "阶段 6 疑问 2 A / D82")
    eq(0.85, FAITHFULNESS_THRESHOLD, "阶段 6 疑问 2 A 逐字照抄")
    eq("anchor-only-not-declared", DECLARATION, "declaration unchanged")
    eq("11", ASSERTION_PHASE, "Phase 11 assertion")


def test_parallel_command_evidence() -> None:
    eq(4, len(STARTUP_COMMANDS), "启动三口径 + C2 主形态并列 (D67 / D87)")
    eq(2, len(STAGGER_COMMANDS), "16GB 错峰两口径并列 (D68)")
    eq("Dep-B,Dep-C,Dep-D", DEPLOY_PROFILE, "§1.3.2 行 131")
    eq(4, DEFAULT_CONTAINERS, "默认 4 容器无 Qdrant (S6 / D41)")
    eq("0.8.7", PGVECTOR_FLOOR, "§5.5 行 1085")
    eq("本机 Redis 容器", REDIS_PORT_PROVIDER, "probe.sh 断言 6379 由 Redis 容器提供")
    eq(40, MAXRAM_PERCENTAGE, "§3.1 行 149")
    check(ZGC, "ZGC 标准流程")


def test_tool_symbols_registered() -> None:
    for symbol in ("query_order", "search_kb", "create_ticket", "initiate_refund",
                   "issue_refund", "自动退款 MCP", "ToolCallback", "ModuleLayer",
                   "Streamable HTTP", "提示词 GitOps 门禁"):
        check(symbol in TOOL_SYMBOLS + CONTRACT_SYMBOLS, "symbol registered: " + symbol)


def test_zero_real_calls() -> None:
    check("anchor-only-not-declared" == DECLARATION, "no runtime binding")
    check(all("http://" not in c and "https://" not in c
              for s in STEPS for c in s.command_evidence), "零内网地址 / 零真实 endpoint 落地")


def run_all() -> tuple[str, ...]:
    cases: tuple[tuple[str, Callable[[], None]], ...] = (
        ("five-sections", test_five_sections),
        ("two-chains", test_two_chains),
        ("every-step-vector", test_every_step_vector),
        ("documented-thresholds-verbatim", test_documented_thresholds_verbatim),
        ("baseline-only-and-evidence-phase", test_baseline_only_and_evidence_phase),
        ("parallel-command-evidence", test_parallel_command_evidence),
        ("tool-symbols-registered", test_tool_symbols_registered),
        ("zero-real-calls", test_zero_real_calls),
    )
    names = []
    for name, body in cases:
        body()
        names.append(name)
    return tuple(names)


def main(argv: tuple[str, ...]) -> int:
    if argv == ("--list",):
        for step in STEPS:
            print(step.step_id + " | " + step.section + " | " + step.anchor)
        return 0
    if len(argv) == 2 and argv[0] == "--step":
        print(run_step(argv[1]))
        return 0
    for name in run_all():
        print(name)
    return 0


if __name__ == "__main__":
    sys.exit(main(tuple(sys.argv[1:])))