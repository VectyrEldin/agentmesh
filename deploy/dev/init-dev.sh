# deploy/dev/init-dev.sh（Dev-Local 唯一初始化入口）
# 以《开发文档》§3.2 的 0–7 步脚本为唯一实现口径；
# 阶段 2 授权：仅第 2 步 grep 键名由 AGENTMESH_DEPLOY_PROFILE 改为 DEPLOY_PROFILE（疑问 1 选 A）。
#!/usr/bin/env bash
set -euo pipefail

# 0. 16GB 内存画像（标准步骤，先于一切拉起动作）
#    编排堆不写死 -Xmx；依赖容器配额 + 按需停容器 + 本地模型错峰
export JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=40 -XX:+UseZGC -Xms256m"
export AGENTMESH_DEV_MEM_PROFILE=16g     # compose.dev.yml 据此套用 mem_limit
# 仅做前端时：docker compose -f deploy/dev/compose.dev.yml stop kafka minio
# 跑 Ollama 7B/8B Q4 前：先停大部分依赖容器，错峰加载权重与 KV cache

# 1. 校验主版本 ≥ 兼容下限（不比对精确补丁号）+ 组件级 GA 回退线判定（§16.7）
java -version 2>&1 | grep -Eq 'version "25' || { echo "JDK 25 LTS required"; exit 1; }
node --version | grep -Eq '^v26' || { echo "Node 26 LTS required"; exit 1; }
pnpm --version | grep -Eq '^12' || { echo "pnpm 12 required"; exit 1; }
PYTHON_BIN="$(command -v python || command -v python3)"
"${PYTHON_BIN}" --version | grep -Eq '^Python 3\.15' || { echo "Python 3.15 required"; exit 1; }
archlinux-java status | grep -q 'java-25-temurin' || echo "WARN: Temurin 25 not default"

# 2. 校验 DEPLOY_PROFILE 三档齐全且顺序固定
profile="$(sed -n 's/^AGENTMESH_DEPLOY_PROFILE=\([^#[:space:]]*\).*/\1/p' deploy/profile.env | head -n1)"
[[ "${profile}" == "Dep-B,Dep-C,Dep-D" ]] || { echo "DEPLOY_PROFILE must be Dep-B,Dep-C,Dep-D (§1.3.2)"; exit 1; }

# 3. 拉起本机依赖（非部署，down 即停）：默认 4 个容器，Qdrant 仅可选性能档
docker compose -f deploy/dev/compose.dev.yml up -d --wait
# 需原生 dense+BM25 混合检索时：docker compose --profile vector-qdrant ... up -d

# 4. 前端 / 评估依赖 + 数据库迁移（含 pgvector 扩展版本下限断言）
# pnpm workspace 根在 frontend/（pnpm-workspace.yaml / pnpm-lock.yaml 所在层）
(cd frontend && pnpm install --frozen-lockfile)
(cd eval && uv sync)
./gradlew flywayMigrate            # CREATE EXTENSION IF NOT EXISTS vector + ALTER EXTENSION vector UPDATE
bash deploy/dev/assert_pgvector.sh  # 自托管 >= 0.8.7（§5.5 安全下限）

# 5. 业务进程直跑（IDE 打断点 / bootRun 冒烟）
./gradlew bootRun --args='--spring.profiles.active=dev' &
echo $! > /tmp/agentmesh-bootRun.pid

# 6. bash 探活：ss + /actuator/health + 6379 由 Redis 容器提供 + 内存画像
bash deploy/dev/probe.sh

# 7. 单一门禁入口（§16.8）：GA 列车 / 三零 / 特性用满 / 同源断言 / GA 回退线
./gradlew agentmeshPolicy --no-daemon