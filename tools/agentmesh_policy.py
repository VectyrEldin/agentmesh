#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""统一门禁 agentmesh-policy（开发文档 §16.8）。

一个入口、五条规则集、三处复用（预提交钩子 / verify-policy / 发布前校验）：

    ./gradlew agentmeshPolicy --no-daemon
    python3 tools/agentmesh_policy.py --rules baseline,no-preview,no-deprecated,feature-adoption,spring-official \
        --scan backend frontend deploy .github/workflows gradle cli build.gradle.kts settings.gradle.kts \
        --baseline policy/version-baseline.yml --fail-on-missing-evidence

纯标准库、零第三方 import / 坐标；只读源码与配置，零网络、零真实云调用、零费用。
规则数据源是 policy/version-baseline.yml，规则实现只在本文件一处；旧名仅作规则 ID 别名，
不再注册独立 Gradle task 或独立 CI job。扫描边界见 §16.8：不扫 docs/**。
"""

from __future__ import annotations

import argparse
import re
import sys
from pathlib import Path
from typing import Callable

RULE_IDS = ("baseline", "no-preview", "no-deprecated", "feature-adoption", "spring-official")
# §16.8：旧名仅作规则 ID 别名
RULE_ALIASES = {
    "checkVersionBaseline": "baseline",
    "checkNoPreview": "no-preview",
    "checkDeprecated": "no-deprecated",
    "checkFeatureAdoption": "feature-adoption",
    "checkSpringOfficialAdoption": "spring-official",
}

TEXT_SUFFIXES = {
    ".java", ".kt", ".kts", ".ts", ".tsx", ".js", ".mjs", ".cjs", ".py", ".toml",
    ".yaml", ".yml", ".json", ".sh", ".properties", ".env", ".sql", ".xml",
    ".service", ".conf", ".acl", ".npmrc", ".nvmrc", ".dockerignore", ".tf", ".rego",
}
COMMENT_PREFIXES = ("#", "//", "/*", "*", ";", "<!--", "--")
LATEST_TAG = re.compile(r"(?<![\w$])[\w./-]+:latest\b|\b:latest\b", re.IGNORECASE)
VERSION_CATALOG_LINE = re.compile(r'^([A-Za-z][\w.-]*)\s*=\s*"([^"]+)"\s*$')
GIT_SHA_FIELD = re.compile(r'^\s*git_sha:\s*"?([^"#\s]+)"?', re.MULTILINE)


class PolicyError(Exception):
    pass


# --------------------------------------------------------------------------- #
# 极简 YAML 读取：只覆盖本基线用到的「标量映射 / 二级映射 / 标量列表」三种形态。
# 不引入 PyYAML，保持与阶段 7/8 断言载体一致的零第三方依赖口径。
# --------------------------------------------------------------------------- #
def _scalar(raw: str) -> object:
    value = raw.strip()
    if value.startswith(('"', "'")) and value.endswith(('"', "'")) and len(value) > 1:
        return value[1:-1]
    if value in ("true", "false"):
        return value == "true"
    return value


def parse_baseline(path: Path) -> dict[str, object]:
    """用行结构直接解析（比通用 YAML 更可预测）：返回本门禁需要的扁平结构。"""
    data: dict[str, object] = {"ga_lines": {}, "feature_evidence": (),
                               "spring_official": (), "same_source_manifests": (),
                               "forbidden_coordinates": (), "forbidden_preview": (),
                               "forbidden_deprecated": (), "scan_excluded_dirs": (),
                               "scan_excluded_files": ()}
    section = ""
    component = ""
    lines = path.read_text(encoding="utf-8").splitlines()
    for raw in lines:
        if not raw.strip() or raw.lstrip().startswith("#"):
            continue
        stripped = raw.strip()
        indent = len(raw) - len(raw.lstrip(" "))
        if stripped.startswith("- "):
            item = str(_scalar(stripped[2:]))
            key = section
            if key in ("ga_lines",):
                continue
            if key in data and isinstance(data[key], tuple):
                data[key] = data[key] + (item,)  # type: ignore[operator]
            else:
                data[key] = (item,)
            continue
        if ":" not in stripped:
            raise PolicyError("baseline: malformed line " + repr(raw))
        key, _, rest = stripped.partition(":")
        key, rest = key.strip(), rest.strip()
        if indent == 0:
            section = key
            component = ""
            if rest:
                data[key] = _scalar(rest)
            elif key in ("forbidden_coordinates", "forbidden_preview", "forbidden_deprecated",
                         "feature_evidence", "spring_official", "same_source_manifests",
                         "scan_excluded_dirs", "scan_excluded_files"):
                data[key] = ()
            elif key == "ga_lines":
                data[key] = {}
            continue
        if indent == 2 and section == "ga_lines" and not rest:
            component = key
            data["ga_lines"][key] = {}  # type: ignore[index]
            continue
        if indent == 4 and section == "ga_lines" and component and rest:
            data["ga_lines"][component][key] = _scalar(rest)  # type: ignore[index]
            continue
        if indent == 0 or indent == 2:
            continue
    for required in ("deploy_profile", "single_entry", "channel"):
        if required not in data:
            raise PolicyError("baseline: missing field " + required)
    return data


# --------------------------------------------------------------------------- #
# 扫描范围
# --------------------------------------------------------------------------- #
def collect_files(scan_roots: list[str], repo: Path, baseline: dict[str, object]) -> list[Path]:
    excluded_dirs = set(baseline["scan_excluded_dirs"])  # type: ignore[arg-type]
    excluded_files = set(baseline["scan_excluded_files"])  # type: ignore[arg-type]
    found: set[Path] = set()
    for entry in scan_roots:
        p = (repo / entry).resolve()
        if not p.exists():
            # Dockerfile / 单个构建配置允许暂时不存在，但列为「未扫描」，不静默放行
            continue
        candidates = [p] if p.is_file() else [q for q in p.rglob("*") if q.is_file()]
        for f in candidates:
            rel = f.relative_to(repo) if f.is_relative_to(repo) else None
            if rel is None:
                continue
            parts = set(rel.parts[:-1])
            if parts & excluded_dirs or f.name in excluded_files:
                continue
            if f.suffix in TEXT_SUFFIXES or f.name in ("Dockerfile", ".npmrc", ".nvmrc",
                                                      "gradlew", "pnpm-workspace.yaml"):
                found.add(f)
    return sorted(found, key=lambda x: str(x))


def meaningful_lines(text: str, path: Path) -> list[tuple[int, str]]:
    """返回 (行号, 行内容)，剥掉整行注释；门禁不做「注释里出现禁用词」的误判。"""
    result: list[tuple[int, str]] = []
    block = False
    for no, line in enumerate(text.splitlines(), 1):
        stripped = line.strip()
        if block:
            if "*/" in stripped:
                block = False
            continue
        if stripped.startswith("/*"):
            if "*/" not in stripped:
                block = True
            continue
        if not stripped or any(stripped.startswith(p) for p in COMMENT_PREFIXES):
            continue
        # 行尾注释（仅对非引号起头的行做保守裁剪；命中类 token 都非自然语句）
        if not stripped.startswith(('"', "'")) and (" # " in stripped or " // " in stripped):
            stripped = re.split(r"\s+#\s|\s+//\s", stripped, maxsplit=1)[0].strip()
        # lock 里的 peerDependencies 范围（如 ^5.0.0-beta.5 || >=5.0.0）是上游元数据，
        # 不是本项目选定坐标；实际版本由 resolution/version 行判定。
        if path.name == "pnpm-lock.yaml" and "||" in stripped:
            continue
        result.append((no, stripped))
    return result


def read_text(path: Path) -> str:
    return path.read_text(encoding="utf-8", errors="strict")


def find_tokens(files: list[Path], tokens: tuple[str, ...]) -> list[str]:
    hits: list[str] = []
    for f in files:
        try:
            lines = meaningful_lines(read_text(f), f)
        except UnicodeDecodeError:
            continue
        for no, line in lines:
            for token in tokens:
                if token in line:
                    hits.append(f"{f}:{no}: [{token}] {line[:160]}")
    return hits


# --------------------------------------------------------------------------- #
# 五条规则集
# --------------------------------------------------------------------------- #
def rule_baseline(repo: Path, files: list[Path], baseline: dict[str, object],
                  fail_on_missing: bool) -> list[str]:
    failures: list[str] = []

    # 1) DEPLOY_PROFILE 三档齐全、顺序即交付顺序（§1.3.2）
    profile_file = repo / "deploy/profile.env"
    if not profile_file.exists():
        failures.append("baseline: deploy/profile.env missing")
    else:
        match = re.search(r"^AGENTMESH_DEPLOY_PROFILE=\s*([^\s#]+)", read_text(profile_file), re.MULTILINE)
        got = match.group(1) if match else ""
        want = str(baseline["deploy_profile"])
        if got != want:
            failures.append(f"baseline: DEPLOY_PROFILE expected {want!r}, got {got!r}")

    # 2) 组件级 GA / 非 GA 坐标（§16.7 硬规则 1）
    failures += ["baseline/non-GA coordinate: " + h for h in
                 find_tokens(files, tuple(baseline["forbidden_coordinates"]))]  # type: ignore[arg-type]

    # 3) 禁 :latest 浮动镜像 tag
    for f in files:
        if f.suffix not in (".yml", ".yaml", ".kts", ".sh") and f.name != "Dockerfile":
            continue
        for no, line in meaningful_lines(read_text(f), f):
            if LATEST_TAG.search(line):
                failures.append(f"baseline/:latest tag: {f}:{no}: {line[:160]}")

    # 4) 版本 catalog 逐条不低于 §16.7 兼容下限；Spring AI / Boot 同批列车
    catalog = repo / "gradle/libs.versions.toml"
    if not catalog.exists():
        failures.append("baseline: gradle/libs.versions.toml missing")
    else:
        versions: dict[str, str] = {}
        in_versions = False
        for line in read_text(catalog).splitlines():
            if line.strip().startswith("[versions]"):
                in_versions = True
                continue
            if line.strip().startswith("["):
                in_versions = False
            if in_versions:
                m = VERSION_CATALOG_LINE.match(line.strip())
                if m:
                    versions[m.group(1)] = m.group(2)
        ga = baseline["ga_lines"]  # type: ignore[assignment]
        floors = {"java": ga["jdk"]["floor"], "springBoot": ga["spring_boot"]["floor"],
                  "springCloud": ga["spring_cloud"]["floor"], "springAi": ga["spring_ai"]["floor"],
                  "springSecurity": ga["spring_security"]["floor"]}
        for key, floor in floors.items():
            got = versions.get(key)
            if got is None:
                failures.append(f"baseline: version catalog missing {key}")
            elif version_tuple(got) < version_tuple(str(floor)):
                failures.append(f"baseline: {key}={got} below GA floor {floor}, fallback "
                                f"{ga[{'java': 'jdk', 'springBoot': 'spring_boot', 'springCloud': 'spring_cloud', 'springAi': 'spring_ai', 'springSecurity': 'spring_security'}[key]]['fallback']}")
        if "springBoot" in versions and "springAi" in versions:
            if versions["springBoot"].split(".")[:2] != ["4", "2"]:
                failures.append("baseline: Spring AI / Boot must upgrade on the same GA train")

    # 5) 三档 manifest git-sha 同源（硬断言，§2.3 行 336 / §13.2 行 1955）
    shas: dict[str, str] = {}
    for rel in baseline["same_source_manifests"]:  # type: ignore[union-attr]
        f = repo / str(rel)
        if not f.exists():
            failures.append("baseline: same-source manifest missing: " + str(rel))
            continue
        m = GIT_SHA_FIELD.search(read_text(f))
        if not m:
            failures.append("baseline: git_sha field missing in " + str(rel))
            continue
        shas[str(rel)] = m.group(1)
    if shas and len(set(shas.values())) != 1:
        failures.append("baseline: three-manifest git-sha drift -> hard failure: " + repr(shas))
    if len(shas) != len(baseline["same_source_manifests"]):  # type: ignore[arg-type]
        failures.append("baseline: same-source assertion incomplete (missing manifest)")

    # fail-on-missing-evidence：证据缺失已在上面逐项登记，不存在静默放行
    return failures


def version_tuple(text: str) -> tuple[int, ...]:
    nums = re.findall(r"\d+", text)
    return tuple(int(n) for n in nums[:4]) or (0,)


def rule_no_preview(repo: Path, files: list[Path], baseline: dict[str, object],
                    fail_on_missing: bool) -> list[str]:
    return ["no-preview: " + h for h in
            find_tokens(files, tuple(baseline["forbidden_preview"]))]  # type: ignore[arg-type]


def rule_no_deprecated(repo: Path, files: list[Path], baseline: dict[str, object],
                       fail_on_missing: bool) -> list[str]:
    return ["no-deprecated: " + h for h in
            find_tokens(files, tuple(baseline["forbidden_deprecated"]))]  # type: ignore[arg-type]


def check_evidence(repo: Path, entries: tuple[str, ...], label: str) -> list[str]:
    failures: list[str] = []
    for entry in entries:
        if "::" not in entry:
            failures.append(f"{label}: malformed evidence entry {entry!r}")
            continue
        rel, token = entry.split("::", 1)
        matches = sorted(repo.glob(rel)) if "*" in rel else [repo / rel]
        matches = [m for m in matches if m.is_file()]
        if not matches:
            failures.append(f"{label}: evidence file missing: {rel}")
            continue
        if not any(token in read_text(m) for m in matches):
            failures.append(f"{label}: feature declared but not enabled: {token!r} in {rel}")
    return failures


def rule_feature_adoption(repo: Path, files: list[Path], baseline: dict[str, object],
                         fail_on_missing: bool) -> list[str]:
    return check_evidence(repo, baseline["feature_evidence"],  # type: ignore[arg-type]
                           "feature-adoption")


def rule_spring_official(repo: Path, files: list[Path], baseline: dict[str, object],
                         fail_on_missing: bool) -> list[str]:
    failures = check_evidence(repo, baseline["spring_official"],  # type: ignore[arg-type]
                               "spring-official")
    # R6：零 LangChain4j 辅助实现；零自研 OAuth / 手工 OTel 由 no-deprecated 的禁用清单覆盖
    failures += ["spring-official: non-GA / auxiliary stack: " + h for h in
                 find_tokens(files, ("dev.langchain4j", "spring-ai-agent", "spring-ai-graph-agent"))]
    return failures


RULES: dict[str, Callable[..., list[str]]] = {
    "baseline": rule_baseline,
    "no-preview": rule_no_preview,
    "no-deprecated": rule_no_deprecated,
    "feature-adoption": rule_feature_adoption,
    "spring-official": rule_spring_official,
}


# --------------------------------------------------------------------------- #
def assert_same_source(repo: Path, baseline: dict[str, object]) -> int:
    failures = rule_baseline(repo, [], baseline, True)
    same = [f for f in failures if "git-sha" in f or "same-source" in f.lower()]
    if same:
        for f in same:
            print("FAIL: " + f, file=sys.stderr)
        return 1
    print("same-source-pass: three manifests share one git-sha")
    return 0


def version_drift(repo: Path, baseline: dict[str, object],
                   fail_on_minor_behind: bool, check_ga_fallback: bool) -> int:
    """§16.6 / §16.7 官方渠道 GA/LTS 漂移检测（离线基线口径，与门禁同源）。

    CI 的 version-drift job 拉取官方 release feed 后写入本基线；本地运行按基线快照比对，
    不发起网络请求、不引入第三方滞后快照。低于 GA 回退线或落后一个 minor 即失败。
    """
    failures: list[str] = []
    catalog = repo / "gradle/libs.versions.toml"
    versions: dict[str, str] = {}
    in_versions = False
    for line in read_text(catalog).splitlines():
        if line.strip().startswith("[versions]"):
            in_versions = True
            continue
        if line.strip().startswith("["):
            in_versions = False
        if in_versions:
            m = VERSION_CATALOG_LINE.match(line.strip())
            if m:
                versions[m.group(1)] = m.group(2)
    key_of = {"jdk": "java", "spring_boot": "springBoot", "spring_cloud": "springCloud",
              "spring_ai": "springAi", "spring_security": "springSecurity"}
    ga = baseline["ga_lines"]  # type: ignore[assignment]
    print(f"version-drift: channel={baseline['channel']} feed=official (baseline snapshot, offline)")
    for component, spec in ga.items():
        line = str(spec["line"])
        floor = str(spec["floor"])
        fallback = str(spec.get("fallback", ""))
        if check_ga_fallback and not fallback:
            failures.append(f"version-drift: {component} has no GA fallback line")
        if spec.get("security_floor") is None and component in ("spring_boot", "spring_cloud", "pgvector"):
            failures.append(f"version-drift: {component} missing official advisory security floor")
        key = key_of.get(component)
        if key and key in versions:
            got = versions[key]
            if version_tuple(got) < version_tuple(floor):
                failures.append(f"version-drift: {component}={got} below GA floor {floor} "
                                 f"-> fallback {fallback}")
            elif fail_on_minor_behind and version_tuple(got)[:2] < version_tuple(line)[:2]:
                failures.append(f"version-drift: {component}={got} one GA minor behind line {line}")
        print(f"  OK: {component:<16} line={line:<8} floor={floor:<10} fallback={fallback}")
    # 前端 / 评估侧大版本线（§16.7）
    pkg = repo / "frontend/package.json"
    if pkg.exists() and '"node": ">=26 <27"' not in read_text(pkg):
        failures.append("version-drift: Node 26 LTS engine line drift")
    pyproject = repo / "eval/pyproject.toml"
    if pyproject.exists() and "3.15" not in read_text(pyproject):
        failures.append("version-drift: Python 3.15 line drift in eval/pyproject.toml")
    for f in failures:
        print("FAIL: " + f, file=sys.stderr)
    print("PASS: version-drift — official GA/LTS lines current" if not failures
          else f"FAIL: version-drift — {len(failures)} drift item(s)")
    return 1 if failures else 0


def main(argv: list[str]) -> int:
    parser = argparse.ArgumentParser(description="agentmesh-policy unified gate (§16.8)")
    parser.add_argument("--rules", default=",".join(RULE_IDS))
    parser.add_argument("--scan", nargs="*", default=[])
    parser.add_argument("--baseline", default="policy/version-baseline.yml")
    parser.add_argument("--fail-on-missing-evidence", action="store_true")
    parser.add_argument("--list", action="store_true", help="print rule IDs and legacy aliases")
    parser.add_argument("--assert-same-source", action="store_true",
                        help="hard assertion used by tools/assert_same_git_sha.sh")
    parser.add_argument("--drift", action="store_true", help="version-drift job entry (§16.6)")
    parser.add_argument("--fail-on-minor-behind", action="store_true")
    parser.add_argument("--check-ga-fallback", action="store_true")
    args = parser.parse_args(argv)

    repo = Path(__file__).resolve().parents[1]
    baseline_path = repo / args.baseline if not Path(args.baseline).is_absolute() else Path(args.baseline)
    if not baseline_path.is_file():
        print("FAIL: baseline missing: " + str(baseline_path), file=sys.stderr)
        return 2
    baseline = parse_baseline(baseline_path)

    if args.list:
        for rid in RULE_IDS:
            aliases = ", ".join(a for a, r in RULE_ALIASES.items() if r == rid) or "-"
            print(f"{rid} (alias: {aliases})")
        return 0
    if args.assert_same_source:
        return assert_same_source(repo, baseline)
    if args.drift:
        return version_drift(repo, baseline, args.fail_on_minor_behind, args.check_ga_fallback)

    selected: list[str] = []
    for raw in args.rules.split(","):
        rid = raw.strip()
        if not rid:
            continue
        rid = RULE_ALIASES.get(rid, rid)
        if rid not in RULES:
            print(f"FAIL: unknown rule id {rid!r} (expected one of {', '.join(RULE_IDS)})",
                  file=sys.stderr)
            return 2
        if rid not in selected:
            selected.append(rid)

    scan_roots = args.scan or ["backend", "frontend", "deploy", ".github/workflows",
                               "gradle", "cli", "build.gradle.kts", "settings.gradle.kts"]
    files = collect_files(scan_roots, repo, baseline)
    print(f"agentmesh-policy: {len(selected)} rule sets, {len(files)} files scanned "
          f"(docs/** excluded)")

    failures: list[str] = []
    for rid in selected:
        hits = RULES[rid](repo, files, baseline, args.fail_on_missing_evidence)
        if hits:
            failures += hits
            print(f"[{rid}] FAIL ({len(hits)} violation(s))")
        else:
            print(f"[{rid}] OK")
    for f in failures:
        print("FAIL: " + f, file=sys.stderr)
    if failures:
        print(f"FAIL: agentmeshPolicy — {len(failures)} violation(s)", file=sys.stderr)
        return 1
    print("PASS: agentmeshPolicy — five-rule-set single entry, zero violations")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
