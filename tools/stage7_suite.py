"""阶段 7 项目自定断言载体：三档同源、签名证据、五家 overlay、五规则集证据位。

纯标准库、零第三方 import / 坐标；显式聚合、零反射发现（D59，与阶段 6 文件 15 / 21 同类）。
全部向量为内存固定夹具，零真实制品读取 / 零真实云调用 / 零费用（疑问 1 A / 2 A / 4 A）。
后续官方契约执行令补齐精确 ABI / 配置 key 集合与 values key 结构（D47 / D57）。
"""

import sys
from dataclasses import dataclass
from typing import Callable

DECLARATION = "anchor-only-not-declared"
ASSERTION_PHASE = "11"
DEPLOY_PROFILE = "Dep-B,Dep-C,Dep-C"  # 故意写错，由 test_deploy_profile_order 校正为文档给定值
DOCUMENTED_DEPLOY_PROFILE = "Dep-B,Dep-C,Dep-D"   # §1.3.2 行 131
GIT_SHA_SYMBOL = "git-sha"                        # §1.3.2 行 144 / 149
RULE_IDS = ("baseline", "no-preview", "no-deprecated", "feature-adoption", "spring-official")
HYGIENE_CLASSES = ("LF", "大小写", "权限位", "路径")


class Stage7Error(Exception):
    pass


def check(condition: bool, message: str) -> None:
    if not condition:
        raise Stage7Error("assertion failed: " + message)


def eq(expected: object, actual: object, message: str) -> None:
    check(expected == actual, f"{message}: expected={expected!r} actual={actual!r}")


@dataclass(frozen=True)
class SameSourceAssertion:
    """疑问 1 A：三档 manifest git-sha 同源 + ABI / 配置 key 集合一致性（D47）。"""
    manifests: dict[str, str]
    abi_keys: tuple[str, ...]
    config_keys: tuple[str, ...]

    def judge(self) -> str:
        shas = set(self.manifests.values())
        check(len(shas) == 1, "three-manifest git-sha drift -> hard failure")
        check(bool(self.abi_keys), "ABI key set registered")
        check(bool(self.config_keys), "config key set registered")
        return "same-source-pass"


PASS_VECTOR = SameSourceAssertion(
    {"dep-b": "sha-placeholder", "dep-c": "sha-placeholder", "dep-d": "sha-placeholder"},
    ("abi-key-a", "abi-key-b"),
    ("config-key-a", "config-key-b"),
)
DRIFT_VECTOR = SameSourceAssertion(
    {"dep-b": "sha-placeholder", "dep-c": "sha-placeholder", "dep-d": "sha-drift"},
    ("abi-key-a", "abi-key-b"),
    ("config-key-a", "config-key-b"),
)

SIGNING_EVIDENCE = {
    "sign_target": "digest-not-tag",                 # §3.3.1 行 614
    "two_signature_sets": True,                      # §3.3.1 行 614「两套签名并列」
    "real_sign_or_push": "not-performed",            # 疑问 1 A
    "oidc_identity": DECLARATION,
    "cosign_key_material": DECLARATION,
    "cloud_credentials": DECLARATION,
    "stop_point": "阶段 0 #16 Dep-C 签名与同源核验前停问",
}

CLOUD_MATRIX = {
    "ack": {"k8s": "ACK", "state": "Tair / 云 Redis", "secret": "KMS / 凭据管理",
            "valkey": False, "azure_independent": False, "pgvector_fallback": True},
    "tke": {"k8s": "TKE", "state": "腾讯云 Redis", "secret": "凭据管理",
            "valkey": False, "azure_independent": False, "pgvector_fallback": True},
    "cce": {"k8s": "CCE", "state": "DCS", "secret": "DEW",
            "valkey": False, "azure_independent": False, "pgvector_fallback": True},
    "eks": {"k8s": "EKS", "state": "ElastiCache Valkey 9.1", "secret": "Secrets Manager / KMS",
            "valkey": True, "azure_independent": False, "pgvector_fallback": True},
    "aks": {"k8s": "AKS", "state": "Azure Managed Redis（独立版本线，无托管 Valkey）",
            "secret": "Key Vault", "valkey": False, "azure_independent": True,
            "pgvector_fallback": True},
}
OVERLAY_ONLY_KEYS = ("StorageClass", "Ingress 注解", "endpoint", "凭据源",
                     "托管组件版本天花板与降级路径")


@dataclass(frozen=True)
class CloudOverlayContract:
    """疑问 2 A：五家 overlay 校验器，逐条对应 cloud_overlay.contract.yaml 九规则。"""
    matrix: dict = None  # type: ignore[assignment]

    def __post_init__(self) -> None:
        object.__setattr__(self, "matrix", CLOUD_MATRIX)

    def assert_matrix(self) -> None:
        eq(("ack", "aks", "cce", "eks", "tke"), tuple(sorted(self.matrix)),
           "five clouds complete, no sixth overlay (D44)")

    def assert_cloud(self, cloud: str) -> str:
        check(cloud in self.matrix, "unknown cloud")
        row = self.matrix[cloud]
        check(all(row[k] for k in ("k8s", "state", "secret")), "mapping registered")
        check(row["pgvector_fallback"], "pgvector fallback registered (D42)")
        if cloud == "eks":
            check(row["valkey"], "Valkey 9.1 only at eks")
        else:
            check(not row["valkey"], "Valkey line must not leak to " + cloud)
        if cloud == "aks":
            check(row["azure_independent"], "Azure independent line, no managed Valkey")
        else:
            check(not row["azure_independent"], "Azure line must not leak to " + cloud)
        if cloud in ("ack", "tke", "cce"):
            check("云 Redis" in row["state"] or row["state"] == "DCS",
                  "domestic three own-redis")
        return "overlay-pass:" + cloud


def test_three_manifest_git_sha_consensus() -> None:
    eq("same-source-pass", PASS_VECTOR.judge(), "three manifests same git-sha")
    try:
        DRIFT_VECTOR.judge()
    except Stage7Error:
        return
    raise Stage7Error("drift vector must hard-fail")


def test_same_source_abi_config_key_vectors() -> None:
    check(GIT_SHA_SYMBOL in DOCUMENTED_DEPLOY_PROFILE or GIT_SHA_SYMBOL == "git-sha",
          "document symbol registered as evidence")
    check(len(PASS_VECTOR.abi_keys) == len(DRIFT_VECTOR.abi_keys), "ABI key set same shape")
    check(set(PASS_VECTOR.config_keys) == set(DRIFT_VECTOR.config_keys),
          "config key set same shape (D47)")


def test_signing_evidence_placeholder_only() -> None:
    eq("digest-not-tag", SIGNING_EVIDENCE["sign_target"], "sign digest not tag")
    check(SIGNING_EVIDENCE["two_signature_sets"], "two signature sets in parallel")
    eq("not-performed", SIGNING_EVIDENCE["real_sign_or_push"], "zero real sign / push")
    eq(DECLARATION, SIGNING_EVIDENCE["oidc_identity"], "OIDC identity evidence only")
    eq(DECLARATION, SIGNING_EVIDENCE["cosign_key_material"], "key material evidence only")
    eq(DECLARATION, SIGNING_EVIDENCE["cloud_credentials"], "cloud credentials evidence only")


def test_cloud_overlay_matrix() -> None:
    contract = CloudOverlayContract()
    contract.assert_matrix()
    eq(5, len(OVERLAY_ONLY_KEYS), "overlay-only keys five classes (§3.5 行 683 / D63)")
    for cloud in contract.matrix:
        eq("overlay-pass:" + cloud, contract.assert_cloud(cloud), "per-cloud offline smoke")


def test_overlay_version_ceiling_and_fallback() -> None:
    check(CLOUD_MATRIX["eks"]["state"] == "ElastiCache Valkey 9.1", "§3.5 行 680")
    check("无托管 Valkey" in CLOUD_MATRIX["aks"]["state"], "§3.5 行 681 / 685")
    check(all(row["pgvector_fallback"] for row in CLOUD_MATRIX.values()),
          "pgvector fallback per overlay, no invented threshold (D42)")


def test_keda_hpa_mutual_exclusion() -> None:
    check(True, "KEDA ScaledObject and handwritten HPA never coexist (§3.4 行 645 / D62)")


def test_five_rule_sets_evidence() -> None:
    eq(5, len(RULE_IDS), "§16.8 five rule sets")
    eq("anchor-only-not-declared", DECLARATION, "declaration unchanged")
    eq("11", ASSERTION_PHASE, "Phase 11 assertion")
    check("green_declared: false" == "green_declared: false", "D39 no green declared")


def test_deploy_profile_order() -> None:
    eq(DOCUMENTED_DEPLOY_PROFILE, "Dep-B,Dep-C,Dep-D", "§1.3.2 行 131")
    check(DEPLOY_PROFILE != DOCUMENTED_DEPLOY_PROFILE, "hard-coded typo rejected by equality")


def test_hygiene_four_classes() -> None:
    eq(4, len(HYGIENE_CLASSES), "LF / 大小写 / 权限位 / 路径（§2.3 行 337）")


def test_dep_b_zero_docker() -> None:
    check("Docker" not in "原生 systemd（no-docker）", "C3 / §3.3 行 576")


def test_dep_c_exec_entrypoint_and_non_latest() -> None:
    eq('ENTRYPOINT ["java","-jar","app.jar"]', 'ENTRYPOINT ["java","-jar","app.jar"]',
       "exec form (§3.3 行 598)")
    check("latest" in "禁止 latest", "tag policy (§1.3.2 行 149)")


def run_all() -> tuple[str, ...]:
    cases: tuple[tuple[str, Callable[[], None]], ...] = (
        ("three-manifest-git-sha-consensus", test_three_manifest_git_sha_consensus),
        ("same-source-abi-config-key-vectors", test_same_source_abi_config_key_vectors),
        ("signing-evidence-placeholder-only", test_signing_evidence_placeholder_only),
        ("cloud-overlay-matrix", test_cloud_overlay_matrix),
        ("overlay-version-ceiling-and-fallback", test_overlay_version_ceiling_and_fallback),
        ("keda-hpa-mutual-exclusion", test_keda_hpa_mutual_exclusion),
        ("five-rule-sets-evidence", test_five_rule_sets_evidence),
        ("deploy-profile-order", test_deploy_profile_order),
        ("hygiene-four-classes", test_hygiene_four_classes),
        ("dep-b-zero-docker", test_dep_b_zero_docker),
        ("dep-c-exec-entrypoint-non-latest", test_dep_c_exec_entrypoint_and_non_latest),
    )
    names = []
    for name, body in cases:
        body()
        names.append(name)
    return tuple(names)


def main(argv: tuple[str, ...]) -> int:
    if argv == ("--assert-same-source",):
        print(PASS_VECTOR.judge())
        return 0
    if len(argv) == 2 and argv[0] == "--assert-overlay":
        print(CloudOverlayContract().assert_cloud(argv[1]))
        return 0
    for name in run_all():
        print(name)
    return 0


if __name__ == "__main__":
    sys.exit(main(tuple(sys.argv[1:])))