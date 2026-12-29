"""项目自定测试载体显式聚合入口（D36 / 疑问 1 A / 疑问 5 A）。

零反射发现、零第三方测试框架 import；运行期绑定 pytest eval/tests -q
由后续官方契约执行令收口（D19 / D34 同类口径）。
"""

# 兼容两种入口：`python3 -m tests.suite`（eval 为工作目录）与 `python3 eval/tests/suite.py`。
# 显式补 sys.path，避免脚本直跑时把 eval/tests 而不是 eval 放进导入根。
import sys
from pathlib import Path as _Path

_EVAL_ROOT = _Path(__file__).resolve().parents[1]
if str(_EVAL_ROOT) not in sys.path:
    sys.path.insert(0, str(_EVAL_ROOT))

import tests.test_encoding as t_encoding
import tests.test_faithfulness_threshold as t_faithfulness
import tests.test_gate_thresholds as t_gate
import tests.test_observability_contract as t_observability
import tests.test_redteam_gate as t_redteam
from tests import support

TEST_RUNNER_SYMBOL = support.TEST_RUNNER_SYMBOL
DECLARATION = "anchor-only-not-declared"
ASSERTION_PHASE = "11"


def build_suite() -> support.TestSuite:
    return (support.TestSuite()
        .add("faithfulness-threshold", t_faithfulness.test_faithfulness_threshold)
        .add("faithfulness-below-threshold",
             t_faithfulness.test_faithfulness_below_threshold_fixture)
        .add("documented-thresholds", t_gate.test_documented_thresholds)
        .add("gate-publish-path", t_gate.test_gate_publish_path)
        .add("gate-manual-review", t_gate.test_gate_manual_review_below_threshold)
        .add("gate-baseline-comparison", t_gate.test_gate_baseline_comparison_evidence)
        .add("change-triggered-pipeline", t_gate.test_change_triggered_pipeline)
        .add("v4-model-and-sdk-floors", t_observability.test_v4_model_and_sdk_floors)
        .add("span-mapping-default-pgvector", t_observability.test_span_mapping_default_pgvector)
        .add("stratified-sampling", t_observability.test_stratified_sampling)
        .add("required-tags", t_observability.test_required_tags)
        .add("session-cost-attribution", t_observability.test_session_cost_attribution)
        .add("degradation-alert-closure", t_observability.test_degradation_alert_and_closure)
        .add("attack-set-composition", t_redteam.test_attack_set_composition)
        .add("interception-rate-floor", t_redteam.test_interception_rate_floor)
        .add("false-positive-ceiling", t_redteam.test_false_positive_ceiling)
        .add("gate-pass-and-archive", t_redteam.test_gate_pass_and_archive)
        .add("gate-block-interception", t_redteam.test_gate_block_interception)
        .add("gate-block-false-positive", t_redteam.test_gate_block_false_positive)
        .add("latency-budgets-evidence-only", t_redteam.test_latency_budgets_are_evidence_only)
        .add("io-explicit-encoding", t_encoding.test_io_explicit_encoding)
        .add("standard-import-assertion", t_encoding.test_standard_import_assertion)
        .add("zero-coordinate-evidence-only", t_encoding.test_zero_coordinate_and_evidence_only)
        .add("lock-files-present", t_encoding.test_lock_files_present)
    )


def run_all() -> tuple[support.CaseResult, ...]:
    return build_suite().run_all()


if __name__ == "__main__":
    for result in run_all():
        print(result.name)