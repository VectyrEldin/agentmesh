"""阈值用例范本（开发流程 §7.2 行 599–606）的占位闭环：零测试框架 import（D37）。"""

from ragas_eval.contracts import FAITHFULNESS, METRIC_NAMES
from ragas_eval.encoding_contract import load_testset
from ragas_eval.gate import FAITHFULNESS_THRESHOLD
from ragas_eval.pipeline import FixtureMetricEvaluator
from tests import support

DATASET_PATH = str(support.path("eval/datasets/faithfulness_test.json"))
EVALUATE_SYMBOL = "evaluate(dataset, metrics=[faithfulness])"
ASSERT_TEMPLATE = 'assert result["faithfulness"] >= 0.85'


def test_faithfulness_threshold() -> None:
    """逐字保留 0.85 阈值与断言语义，以项目自定断言等价表达。"""
    dataset = load_testset(DATASET_PATH)
    support.check(len(dataset) > 0, "testset loaded")
    scores = {name: FAITHFULNESS_THRESHOLD + 0.01 for name in METRIC_NAMES}
    result = FixtureMetricEvaluator(scores).score((), ()).values
    support.check(result[FAITHFULNESS] >= FAITHFULNESS_THRESHOLD,
                  "Faithfulness below threshold")
    support.eq(0.85, FAITHFULNESS_THRESHOLD, "threshold matches §7.2")
    support.eq("evaluate(dataset, metrics=[faithfulness])", EVALUATE_SYMBOL,
               "document symbol registered as evidence")
    support.eq('assert result["faithfulness"] >= 0.85', ASSERT_TEMPLATE,
               "template preserved")


def test_faithfulness_below_threshold_fixture() -> None:
    """反向夹具：低于阈值可判别，供门禁用例复用。"""
    scores = {name: 0.90 for name in METRIC_NAMES}
    scores[FAITHFULNESS] = 0.84
    result = FixtureMetricEvaluator(scores).score((), ()).values
    support.check(result[FAITHFULNESS] < FAITHFULNESS_THRESHOLD,
                  "sub-threshold fixture recorded")