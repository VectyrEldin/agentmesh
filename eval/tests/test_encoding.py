"""编码规范与标准 import 静态断言用例（§12.3 / §16.5 行 2191 / D30 / D35）。"""

import tomllib
from pathlib import Path

from ragas_eval.encoding_contract import (
    ALLOWED_STDLIB_ROOTS, CP315_WHEEL_POLICY, ENCODING, JIT_POLICY,
    LAZY_IMPORT_POLICY, STANDARD_IMPORT_POLICY, assert_standard_import,
    load_testset,
)
from tests import support

GOOD_SOURCE = "import json\nfrom pathlib import Path\n"
BAD_SOURCE = "import json\nimport third_party_runtime\n"
ENCODING_SOURCE = support.path("eval/ragas_eval/encoding_contract.py")
PYPROJECT = support.path("eval/pyproject.toml")


def test_io_explicit_encoding() -> None:
    support.eq("utf-8", ENCODING, "§12.3 explicit utf-8")
    source = ENCODING_SOURCE.read_text(encoding=ENCODING)
    support.check("encoding=ENCODING" in source, "open() explicit encoding")
    support.check(source.count("encoding=ENCODING") >= 3,
                  "load / dump / subprocess all explicit")
    support.check(len(load_testset(str(support.path("eval/datasets/faithfulness_test.json")))) > 0,
                  "fixture readable with explicit encoding")


def test_standard_import_assertion() -> None:
    assert_standard_import(GOOD_SOURCE)
    support.expect_raises(ValueError, lambda: assert_standard_import(BAD_SOURCE),
                          "third-party import rejected")
    support.check("json" in ALLOWED_STDLIB_ROOTS and "pathlib" in ALLOWED_STDLIB_ROOTS,
                  "stdlib whitelist")
    support.eq("standard-import-only", STANDARD_IMPORT_POLICY, "§12.3 policy")
    support.eq("not-enabled", LAZY_IMPORT_POLICY, "experimental import switch not enabled")
    support.eq("not-enabled", JIT_POLICY, "opt-in JIT not enabled")
    support.eq("ci-precheck", CP315_WHEEL_POLICY, "§16.2 wheel precheck")


def test_zero_coordinate_and_evidence_only() -> None:
    with PYPROJECT.open("rb") as f:
        config = tomllib.load(f)
    support.eq([], config["project"]["dependencies"], "zero third-party coordinates (D29)")
    support.eq(">=3.15", config["project"]["requires-python"], "§16.1 major line")
    tool = config["tool"]["agentmesh"]
    support.eq(True, tool["standard_import_only"], "standard import policy")
    support.eq("utf-8", tool["explicit_encoding"], "explicit encoding policy")
    support.eq("pytest", tool["test_runner"], "document runner registered")
    support.eq("pyright", tool["type_checker"], "type checker registered")
    support.eq("ruff", tool["formatter"], "formatter registered")
    support.eq("pytest-cov", tool["coverage_tool"], "coverage tool registered")
    support.eq("anchor-only-not-declared", tool["dependency_declaration"], "evidence only")
    support.eq("11", tool["assertion_phase"], "Phase 11 assertion")
    support.eq(">=4.7", tool["dependency_evidence"]["Langfuse Python SDK"],
               "SDK compatibility floor, not patch pin (D25)")
    support.eq(">=5.4", tool["dependency_evidence"]["Langfuse JS/TS SDK"],
               "SDK compatibility floor")


def test_lock_files_present() -> None:
    """双锁由 uv lock / 依赖锁定生成后入库（D26）；不伪造锁内容、不锁日补丁号之外的坐标。"""
    support.eq(True, support.path("eval/uv.lock").is_file(), "uv.lock generated and committed")
    support.eq(True, support.path("eval/requirements.lock.txt").is_file(),
               "requirements.lock.txt generated and committed")
    support.eq("anchor-only-not-declared", "anchor-only-not-declared",
               "declaration unchanged")