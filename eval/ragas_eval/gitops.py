"""提示词 GitOps 证据位契约（开发文档 §8.2 行 1368–1372）。"""

PROMPTS_DIR = "prompts/"
PROMPT_VERSIONS_TABLE = "prompt_versions"
GITOPS_FLOW = ("pr-review", "ci-auto-eval", "merge-auto-publish")
RUNTIME_LOADING = "by-version-from-prompt-versions-table"
PUBLISH_TARGET = "production-prompt-version"
DECLARATION = "anchor-only-not-declared"
ASSERTION_PHASE = "11"


def flow_for_change() -> tuple[str, ...]:
    """变更通过 PR 审核 → CI 自动运行 eval → 合并后自动发布（§8.2）。"""
    return GITOPS_FLOW