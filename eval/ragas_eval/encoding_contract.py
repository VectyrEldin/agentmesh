"""编码规范载体：显式 encoding + 标准 import 策略（开发文档 §12.3 / §8.4 / §16.5 行 2191）。"""

import json
import subprocess
from pathlib import Path
from typing import Any

ENCODING = "utf-8"
STANDARD_IMPORT_POLICY = "standard-import-only"
LAZY_IMPORT_POLICY = "not-enabled"
JIT_POLICY = "not-enabled"
CP315_WHEEL_POLICY = "ci-precheck"

ALLOWED_STDLIB_ROOTS = frozenset({
    "json", "subprocess", "pathlib", "typing", "dataclasses",
    "collections", "hashlib", "enum", "abc", "math", "os", "sys",
})


def load_testset(path: str) -> list[dict[str, Any]]:
    """所有文本 IO 显式 encoding（§12.3 行 1786–1789 / §8.4 行 1396）。"""
    with open(path, encoding=ENCODING) as f:
        return json.load(f)


def write_result(path: str, result: dict[str, Any]) -> None:
    with open(path, "w", encoding=ENCODING) as f:
        json.dump(result, f, ensure_ascii=False, indent=2)


def run_subprocess(args: list[str]) -> subprocess.CompletedProcess[str]:
    """subprocess 显式 encoding（§12.3 行 1791–1797）。"""
    return subprocess.run(args, capture_output=True, text=True, encoding=ENCODING)


def assert_standard_import(source: str) -> None:
    """静态断言：源码只含标准 import；文档给定框架符号按原名登记证据位、不写第三方 import（D30）。"""
    for line in source.splitlines():
        stripped = line.strip()
        if stripped.startswith("from ") and " import " in stripped:
            module = stripped.split()[1]
        elif stripped.startswith("import "):
            module = stripped.split()[1].split(".")[0]
        else:
            continue
        if module not in ALLOWED_STDLIB_ROOTS:
            raise ValueError("only standard imports are allowed: " + module)