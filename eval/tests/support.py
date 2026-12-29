"""项目自定测试载体与断言工具：零第三方测试框架 import（阶段 6 疑问 1 A / D34）。"""

from dataclasses import dataclass
from pathlib import Path
from typing import Callable

# 文档给定符号按原名登记证据位；运行期绑定由官方契约执行令收口（D36）
TEST_RUNNER_SYMBOL = "pytest"
DECLARATION = "anchor-only-not-declared"
ASSERTION_PHASE = "11"
PROJECT_ROOTS = frozenset({"ragas_eval", "observability", "redteam", "tests"})


def check(condition: bool, message: str) -> None:
    if not condition:
        raise AssertionError("assertion failed: " + message)


def eq(expected: object, actual: object, message: str) -> None:
    check(expected == actual, f"{message}: expected={expected!r} actual={actual!r}")


def expect_raises(
    exc_type: type[BaseException], body: Callable[[], object], message: str
) -> None:
    try:
        body()
    except exc_type:
        return
    raise AssertionError(message + ": expected " + exc_type.__name__)


@dataclass(frozen=True)
class CaseResult:
    name: str


class TestSuite:
    """显式聚合，零反射发现，保证零第三方坐标下纯标准库可执行。"""

    def __init__(self) -> None:
        self._cases: list[tuple[str, Callable[[], None]]] = []

    def add(self, name: str, body: Callable[[], None]) -> "TestSuite":
        self._cases.append((name, body))
        return self

    def run_all(self) -> tuple[CaseResult, ...]:
        results: list[CaseResult] = []
        for name, body in self._cases:
            body()
            results.append(CaseResult(name))
        return tuple(results)

    def case_count(self) -> int:
        return len(self._cases)

def repo_root() -> Path:
    """向上定位含 deploy/profile.env 的仓库根，不依赖调用方工作目录（§2.3 路径 hygiene）。"""
    here = Path(__file__).resolve()
    for parent in here.parents:
        if (parent / "deploy" / "profile.env").is_file():
            return parent
    return here.parents[2]


def path(relative: str) -> Path:
    """统一的仓库相对路径解析入口；禁止各用例硬编码工作目录。"""
    return repo_root() / relative
