"""pytest 运行期路径绑定：三种文档入口（cd eval && pytest -q / pytest eval/tests -q /
pytest eval/tests -q --cov=eval --cov-report=xml）都能导入 eval 下的纯标准库模块。"""
import sys
from pathlib import Path

_EVAL_ROOT = Path(__file__).resolve().parents[1]
if str(_EVAL_ROOT) not in sys.path:
    sys.path.insert(0, str(_EVAL_ROOT))
