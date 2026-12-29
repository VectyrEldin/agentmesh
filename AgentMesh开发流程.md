# AgentMesh 多智能体协同应用开发平台

## 项目开发流程 v1.0.0

> 本文档配套《AgentMesh 开发文档 v1.0.0》（[链接](./AgentMesh开发文档.md)），规定从需求到上线的完整开发流程、规范与协作方式。  
> 场景与业务边界见《应用场景 v1.0.0》（[链接](./AgentMesh应用场景.md)）。  
> 技术基线统一引用《开发文档》[第 16 章版本策略与兼容基线](./AgentMesh开发文档.md#16-版本策略与兼容基线)：**跟随最新 GA / LTS 大版本，不锁精确补丁号**；本文不重复声明。---

## 目录

1. [流程总览](#1-流程总览)
2. [分支管理策略](#2-分支管理策略)
3. [开发环境搭建](#3-开发环境搭建)
4. [编码与提交规范](#4-编码与提交规范)
5. [环境管理（dev/staging/prod）](#5-环境管理devstagingprod)
6. [CI/CD 流水线](#6-cicd-流水线)
7. [测试策略](#7-测试策略)
8. [插件开发专项流程](#8-插件开发专项流程)
9. [发布流程](#9-发布流程)
10. [里程碑验收流程](#10-里程碑验收流程)
11. [紧急修复流程（Hotfix）](#11-紧急修复流程hotfix)
12. [安全审查融入](#12-安全审查融入)
13. [附录：规范速查表](#13-附录规范速查表)

---

## 1. 流程总览

### 1.1 主干流程

```
需求评审 → 技术设计 → 分支创建 → 编码实现 → 本地验证（Arch 本机）
    → 提交代码 → CI 自动构建 → 代码审查 → 合并主干
    → 集成测试 → 制品发布 → 部署验证 → 里程碑验收
```

> **开发顺序（强制，见《开发文档》§1.3.2 与 C1–C7）**：**Dev-Local 本机运行（全程前置，非部署）→ ① Dep-B Linux 服务器 → ② Dep-C Docker → ③ Dep-D 云服务器**。前一档验收通过才进入下一档开发；顺序是里程碑解锁，不要求每个 PR 串行等待。本机只跑 Dev-Local（JVM 直跑 + 容器化依赖），三部署档验证**全部前移 CI `ubuntu-latest` + 按量云资源**；本机安装 Docker 仅用于拉起依赖，不要求把依赖服务化常驻。

### 1.2 角色与职责

| 角色 | 职责 |
|------|------|
| 产品经理（PM） | 需求评审、验收标准、里程碑跟进 |
| 技术负责人（Tech Lead） | 技术设计评审、架构决策、合并把关 |
| 后端开发 | Java 25 服务、插件运行时、MCP/A2A 协议实现 |
| 前端开发 | Next.js + React Flow 画布、TypeScript 7 开发 |
| 评估开发 | Python 3.15 评估脚本、RAGAS 评估 |
| QA | 测试策略、自动化用例、验收验证 |
| 运维/SRE | **Dev-Local `compose.dev.yml` / `init-dev.sh` / `probe.sh` 维护**、Dep-B systemd、Dep-C 镜像与 compose、Dep-D Helm/ArgoCD/云托管组件、可观测性 |

### 1.3 三大协作原则

1. **小步快跑** — 特性分支生命周期 ≤ 3 天，每日至少推送一次
2. **门禁前置** — 质量检查（编译、测试、风格、安全）在提交与 PR 阶段完成，不遗留到发布
3. **主干可发布** — `main` 分支始终处于可部署状态，任何时刻都能拉出版本

---

## 2. 分支管理策略

### 2.1 分支模型（Trunk-Based Development）

| 分支 | 用途 | 生命周期 | 保护规则 |
|------|------|----------|----------|
| `main` | 生产就绪代码 | 永久 | 禁止直推，需 PR + CI 全绿 + 至少 1 人审批 |
| `develop` | 集成环境主干 | 永久 | 需 CI 全绿，允许自动化合并 |
| `feature/*` | 新功能开发 | 短期（≤3 天） | 开发者自由推送 |
| `fix/*` | 缺陷修复 | 短期（≤1 天） | 同上 |
| `plugin/*` | 插件独立开发 | 按插件周期 | 需插件签名验证 |
| `release/v*` | 版本发布准备 | 发布窗口期 | 仅接受修复，禁止新功能 |

### 2.2 分支命名规范

```
feature/01-orchestrator-skeleton    # 功能：Phase 1 编排骨架
feature/05-canvas-node-drag         # 功能：Phase 5 画布拖拽
fix/03-mcp-timeout-handling         # 修复：Phase 3 MCP 超时
plugin/mcp-github-search            # 插件：MCP GitHub 搜索
release/v1.0                        # 发布：v1.0 版本
```

### 2.3 典型工作流

```bash
# 1. 从 develop 拉取最新
git checkout develop && git pull origin develop

# 2. 创建特性分支
git checkout -b feature/02-state-graph

# 3. 开发 + 提交（见 §4 提交规范）
git add .
git commit -m "feat(orchestrator): implement StateGraph with conditional edges"

# 4. 推送并创建 PR 到 develop
git push origin feature/02-state-graph
# → 在 GitHub/GitLab 创建 PR，目标分支：develop

# 5. CI 全绿 + 代码审查通过后，Squash Merge 回 develop
# 6. 删除特性分支
git branch -d feature/02-state-graph
```

### 2.4 合并方式

| 场景 | 合并方式 | 说明 |
|------|----------|------|
| `feature/*` → `develop` | Squash Merge | 保持历史线性、原子 |
| `fix/*` → `develop` | Squash Merge | 同上 |
| `release/*` → `main` | Merge Commit（`--no-ff`） | 保留版本合并节点，便于追溯 |
| `release/*` → `develop` | Merge Commit | 回同步修复内容 |
| `hotfix/*` → `main`/`develop` | Squash Merge | 快速修复 |

---

## 3. 开发环境搭建

### 3.1 环境前置要求

| 工具 | 版本口径 | 用途 | 验证命令 |
|------|------|------|----------|
| JDK | **Eclipse Temurin 25 LTS**（本机 AUR `jdk25-temurin` / 服务器 Adoptium 官方源 / 容器云官方镜像） | 后端、编排、MCP Server | `java -version`、`archlinux-java status` |
| Node.js | **26 LTS**（`>=26 <27`） | 前端构建（Vite 8 / Next.js 16） | `node --version` |
| Python | **3.15** | 评估子系统 | `python --version` |
| Gradle | **9**（项目自带 wrapper） | 后端构建 | `./gradlew -v` |
| uv | 当前 GA | Python 依赖管理 | `uv --version` |
| Docker + docker compose | Arch `extra` 源当前 GA | Dev-Local 拉起依赖；Dep-C 部署验证在 CI | `docker compose version` |
| PostgreSQL 18（含 pgvector 0.8.7）/ Kafka 4.x / MinIO / Redis 8 | 大版本线，跟随最新 GA | Dev-Local 容器依赖 / Dep-B 原生 / Dep-C 镜像 / Dep-D 托管（pgvector 与 Redis/Valkey 版本天花板按《开发文档》§3.5 逐家 overlay） | `docker compose ps` / `ss -lntp` |
| Git | ≥ 2.40 | 版本控制 | `git --version` |
| AgentMesh CLI | 与平台版本对齐（见 §8.2） | 插件脚手架、签名、发布（见 §8） | `agentmesh --version` |
| **pnpm** | **12 大版本线**（`packageManager` 记大版本，精确解析以 `pnpm-lock.yaml` 为准） | 前端唯一包管理器；workspace / 依赖锁 | `pnpm --version` |

> **版本说明**：跟随各项目**当前最新正式版 / LTS 大版本，不锁精确补丁号**；只保留兼容下限与官方 advisory 安全下限（见《开发文档》§16）。可复现性由 `gradle.lockfile` / `pnpm-lock.yaml` / `uv.lock` / `requirements.lock.txt` 与**发布期镜像 digest** 保证；`init-dev.sh` 只校验主版本 ≥ 下限，不逐项比对补丁号。升级走常规 `chore(deps)` PR + CI 回归，**不做锁定日补丁号复核**；「跟随最新」由《开发文档》§16.6 的 `version-drift` CI job + 官方渠道保证。
>
> Node 26 LTS / pnpm 12 约束：`package.json` 声明 `"engines": {"node": ">=26 <27"}` 与 `"packageManager": "pnpm@12"`；`.npmrc` 设 `engine-strict=true`；仓库根 `.nvmrc` 写 `26`。全档用 `install.sh` 的 standalone script 安装 pnpm，**不用 Corepack、不用全局包管理器安装**。Vite 8 / Vitest 5.x 当前 GA / Next.js 16 当前 GA 的 Node 下限均 ≤ 26，26 LTS 满足全部下限。
>
> **JDK 渠道差异**：Arch 本机 `paru -S jdk25-temurin` 后用 `archlinux-java status` 确认注册，随 `yay -Syu` 跟随 Adoptium 最新 25 LTS 补丁；服务器走 Adoptium 官方 APT/YUM 源或官方 tarball；容器 / 云走 `eclipse-temurin:25-jdk`。三者**都不钉补丁号**。
>
> **三零特性（硬约束，见《开发文档》§1.4 原则 11 / §16.5 / §16.7）**：编译 / 测试 / 运行参数不得出现 `--enable-preview`、`--experimental-*`、`--experimental-transform-types`（Node 26 已移除）、`@Beta`、`incubating`、**deprecated / 已移除 API**、`-X lazy_imports`、`node:ffi`、`graalvmNative`；禁用清单含 `ChatMemory` 全家桶、自 Spring AI 2.1.0 起废弃的会话 API、`spring.ai.*.chat.options.model`、`toolNames`、Jackson 2、`middleware.ts` / `experimental.ppr`、`ScopedValue.runWhere/callWhere/getWhere`。**本轮新增禁用**：`tsgo` / `@typescript/native-preview`（TS 7 预览期包名，命令应为 `tsc`）、Endive Redline/Cranelift（实验）、Kotlin 2.4 Experimental 清单（《开发文档》§4.6）、Next 16 `experimental.agentUpgrade` / `agentFeedback` / Build Adapters alpha、Valkey 9.2 RC。`init-dev.sh` 与 CI 统一执行 **`./gradlew agentmeshPolicy`**（五条规则集，见《开发文档》§16.8），命中即失败；**零预发布组件**：未 GA 的 Spring 项目 / 模块（RC / Milestone / SNAPSHOT / Spring AI Agent·GraphAgent 一类）不进依赖与源码。JDK 25 LTS 只用 final 特性（虚拟线程、`ScopedValue`、FFM API、Stream Gatherers、分代 ZGC）。
>
> **组件级 GA 判定（§16.7）**：环境表版本仅表示「当前 GA / LTS 大版本线」，**组件是否 GA 以官方 release feed 为准，不以文档写死的版本号为准**。`version-drift` 每次 PR 校验 RC / Milestone / SNAPSHOT / 预览包名；目标大版本未 GA 时走 §16.7 回退线。已核实：Spring Boot 4.2.0 / Spring Cloud 2026.0.0 / Spring AI 2.1.0 / Java 25 LTS / Node 26 LTS / TS 7.0 / Kotlin 2.4 / Python 3.15 / pgvector 0.8.7 / Endive 1.0 均为 GA；Endive Redline/Cranelift 仍为实验，禁用。

#### 16GB 单机开发机调优（容器化依赖，不升级内存）

> 目标机型：Ryzen 9 7940HX / RTX 4060 Laptop 8GB / **16GB DDR5 单条** / Arch Linux。CPU/GPU/磁盘够用，内存是唯一瓶颈；Dev-Local 为**JVM 直跑 + 容器化依赖按需启停**。

| 项 | 配置 |
|----|------|
| 编排服务堆 | `JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=40 -XX:+UseZGC -Xms256m"`，禁止写死 `-Xmx` |
| 依赖容器配额 | `compose.dev.yml` 设 `mem_limit`；做前端只留 PG + Redis + 编排，`docker compose stop kafka minio qdrant` |
| 本地模型错峰 | 跑 Ollama 7B/8B Q4 前先停大部分依赖容器；显存独立，系统内存压力主要在权重加载与 KV cache |
| 前置自检 | `java -version` / `node --version` / `pnpm --version` / `archlinux-java status` / `docker compose ps` / `ss -lntp` |

**分档前置说明**：本机安装 Docker（Arch `extra` 源）**仅用于 Dev-Local 拉起依赖**；Dep-B（Linux 原生 systemd，零 Docker）、Dep-C（Docker 部署验证）、Dep-D（云）所需工具链由 CI / 目标机提供，不要求开发者本地常驻云集群或第二台物理机。本机**不要求**把依赖服务化常驻、不要求开机自启。

### 3.2 一键初始化

```bash
# Dev-Local：Arch 本机运行（默认开发基线，非部署）
bash deploy/dev/init-dev.sh

# Dep-B/C/D：部署目标侧的初始化（CI / 目标机执行，本机不需要）
./deploy/linux/install.sh        # Dep-B：Linux 服务器（原生 systemd，零 Docker）
docker compose -f deploy/portable/compose.linux.yml up -d --wait   # Dep-C：Docker（CI 执行）
helm install agentmesh deploy/portable/charts/agentmesh            # Dep-D：云 / K8s（CI 执行）
```

初始化脚本执行内容（`init-dev.sh`）：

1. 校验 **JDK 25 LTS / Node 26 LTS / pnpm 12 / Python 3.15** 的**主版本 ≥ 兼容下限**（不比对补丁号），校验 `engines`、`packageManager` 与 `.nvmrc` 一致
2. 校验 `AGENTMESH_DEPLOY_PROFILE=Dep-B,Dep-C,Dep-D` 三档齐全且顺序固定（《开发文档》§1.3.2 / C7）
3. `docker compose -f deploy/dev/compose.dev.yml up -d --wait` 拉起 **PostgreSQL 18（含 pgvector 0.8.7）/ Kafka / MinIO / Redis**（默认 4 容器，Qdrant 仅 `vector-qdrant` 可选 profile；**非部署，down 即停**）；先执行 §3.1 的 **16GB 内存画像**（`MaxRAMPercentage=40` + ZGC + 容器 `mem_limit` + 本地模型错峰），不升级内存
4. 安装前端依赖（`pnpm install --frozen-lockfile`；先校验 `pnpm-workspace.yaml` 的 `allowBuilds`，否则 `strictDepBuilds` 会抛 `ERR_PNPM_IGNORED_BUILDS` 直接挂）
5. 安装 Python 评估依赖（`cd eval && uv sync`）
6. 执行数据库迁移（`./gradlew flywayMigrate`；会话表经 Spring AI Session API / 自建 `SessionPort` 纳入迁移，R2）
6. 执行数据库迁移（`./gradlew flywayMigrate`；含 `CREATE EXTENSION IF NOT EXISTS vector` + `ALTER EXTENSION vector UPDATE`，`assert_pgvector.sh` 断言 ≥ 0.8.7；会话表经 Spring AI 2.1.x Session API / 自建 `SessionPort` 纳入迁移，R2）
8. **`bash deploy/dev/probe.sh` 探活**：`ss -lntp` + `curl /actuator/health` + `redis-cli ping` + **`assert_pgvector.sh` 扩展版本断言**；PG 5432（含 pgvector）/ Kafka 9092 / MinIO 9000 / Redis 6379 / 网关+编排 8080；**断言 6379 由本机 Redis 容器提供**；默认无 Qdrant 6333（仅可选性能档 profile 启用）
9. 执行 **`./gradlew agentmeshPolicy`**（《开发文档》§16.8 统一入口：GA 列车 / 组件级 GA 回退线 / 兼容下限 / 官方 advisory 安全下限 / 三零 / 特性用满 / Spring 官方 GA 替换 / 非 `:latest` / 三档 `git-sha` 同源**硬断言** / 零预发布组件坐标）、网关 GA 列车断言、Spring Boot 虚拟线程开关断言与 CLI 版本对齐检查
10. **不做**：systemd 单元服务注册、systemd 服务清单、无 6379 断言、精确补丁号逐项校验、`*.service` 单元入库检查。**LF / 大小写 / 权限位 / 路径四类 hygiene 由预提交钩子与 CI 全量纳管（C6），不在「不做」之列**

### 3.3 本地配置

```bash
# 复制环境变量模板（已纳入 .gitignore，禁止提交）
cp .env.example .env
cp backend/.env.example backend/.env
cp frontend/.env.example frontend/.env.local

# 编辑 .env 填入本地配置（数据库密码、LLM API Key 等）
```

### 3.4 基础设施启动

**Dev-Local（本机，非部署）**：

```bash
docker compose -f deploy/dev/compose.dev.yml up -d --wait
docker compose -f deploy/dev/compose.dev.yml ps
bash deploy/dev/probe.sh          # ss -lntp + curl /actuator/health + redis-cli ping

# 调试单个中间件时可用 systemd 用户单元（不 enable、不 enable-linger）
systemctl --user start agentmesh-redis
```

**Dep-C（Docker 部署档，CI `ubuntu-latest` 执行）**：

```bash
docker compose -f deploy/portable/compose.linux.yml up -d --wait
docker compose -f deploy/portable/compose.linux.yml ps
```

> `--wait` 基于 healthcheck 阻塞，用于 Dev-Local 依赖拉起与 Dep-C 部署冒烟；Dep-B 用 `systemctl` 管理原生服务，同样零 Docker。Dev-Local 的容器是**运行辅助**，不是部署档。

## 4. 编码与提交规范

### 4.1 提交信息格式

```
<type>(<scope>): <subject>

<body>（可选，说明 what 和 why，而非 how）

<footer>（可选，关联 Issue / BREAKING CHANGE）
```

| Type | 用途 | 示例 |
|------|------|------|
| `feat` | 新功能 | `feat(canvas): add node drag-and-drop` |
| `fix` | 缺陷修复 | `fix(mcp): handle timeout for external plugin` |
| `docs` | 文档变更 | `docs(readme): add deployment steps` |
| `style` | 代码格式（不影响逻辑） | `style(orchestrator): format with google-java-format` |
| `refactor` | 重构 | `refactor(plugin): replace URLClassLoader with ModuleLayer` |
| `test` | 测试相关 | `test(eval): add faithfulness threshold case` |
| `chore` | 构建/工具/依赖 | `chore(deps): bump spring boot to current GA` |
| `eval` | AI 评估脚本/提示词 | `eval(prompt): update planner few-shot examples` |

### 4.2 提交示例

```
feat(plugin): add JPMS ModuleLayer isolation for MCP plugins

Implement plugin loading via ModuleLayer.defineModules() with
ServiceLoader discovery. Replaces raw URLClassLoader approach
to enable proper JVM-level package encapsulation and
Metaspace reclamation.

Closes #142
```

### 4.3 预提交钩子

项目配置 `.githooks/` 钩子，提交前自动执行：

| 检查项 | 工具 | 触发条件 |
|--------|------|----------|
| Java 编译 + 单元测试 | Gradle | `**/*.java` |
| Java 代码风格 | Spotless + google-java-format | `**/*.java` |
| TypeScript 类型检查 | **TS 7 原生 `tsc --noEmit` + TS 6 bridge 双线**（`@typescript/typescript6` / `tsc6`；`tsgo` / `@typescript/native-preview` 为预览期包名，禁用） | `frontend/**/*.ts` |
| TS 代码风格 | **Biome / Oxlint**（先验证 `no-restricted-globals: Date` 等规则等价，R4） | `frontend/**/*.ts` |
| Python 格式 | ruff format | `eval/**/*.py` |
| Python 类型 | pyright | `eval/**/*.py` |
| 敏感信息扫描 | git-secrets | 全量文件 |
| 术语一致性（可选启用） | 检查「扩展」是否被当作「插件」同义混称（见《开发文档》§17.2） | `docs/**/*.md` |
| 换行符 / 大小写 / 权限 | 全量文本 LF（`*.sh` / `Dockerfile` / `*.yaml`）、`.sh` 可执行位、大小写冲突扫描（Linux 敏感） | 全量文本 / 新增文件 |
| pnpm 锁文件 | `pnpm-lock.yaml` 与 `package.json` / `packageManager` 一致性；`package-lock.json` 禁止入库 | `frontend/**` |
| Agent 预算 | 静态检查节点配置必须声明 `AgentBudget`（至少 `maxSteps`），缺失即拒绝合并（《开发文档》§4.7） | `backend/**/*.java` |
| 部署档配置 | `profile.env` 的 `DEPLOY_PROFILE` 三档齐全且顺序为 `Dep-B,Dep-C,Dep-D` | `deploy/profile.env` |
| **三零 + 版本基线（统一规则集）** | **`agentmesh-policy:baseline` + `no-preview` + `no-deprecated`**（`jdeprscan` / ESLint deprecation / `spring-boot-properties-migrator` / 官方 codemod + grep 禁用清单）；**新增扫描**：`tsgo` / `@typescript/native-preview`、Endive Redline/Cranelift、Kotlin 2.4 Experimental 清单、Next 16 `experimental.*`、Valkey 9.2 RC；不扫 `docs/**`（《开发文档》§16.8） | 源码 / `*.gradle.kts` / `.github/workflows/*.yml` / `Dockerfile` / `deploy/**` |
| **Session 作用域租户绑定** | 静态检查 `SessionPort` 使用点必须显式绑定租户级 `tenant_id + workflow_id + session_id`；`no-deprecated` 拦截 `ChatMemory` 全家桶（自 Spring AI 2.1.0 起废弃） | `backend/**/*.java` |
| **Redis 8 ACL（全档）** | 审计 `+@read` / `+@write` / `+@all -@write` 规则：8.0 起 `@read` 含 `FT.SEARCH`、`@write` 含 `JSON.SET`；Dep-D 云档按《开发文档》§3.5 overlay 逐家映射 | `deploy/**/*.conf` / `values-*.yaml` |
| **稳定新特性利用（阻断）** | **`agentmesh-policy:feature-adoption`** 对照《开发文档》§16.5 矩阵逐条断言：虚拟线程开关、Session API（`SessionAdvisors.session()`）、`SemanticCacheScopeResolver`、显式 `ToolCallback` + `spring.ai.tools.limits.*`、Jackson 3、**pgvector HNSW + `hnsw.iterative_scan` + `halfvec`**、`proxy.ts` / `cacheComponents` / `reactCompiler: true`、TS 7 `tsc` 双线、`uuidv7()`、`Temporal`、Endive WasmGC 主机集成、Spring Security 7 授权服务器 / Boot 4 OTel starter / Spring AI 单一栈 / Modulith；**声明未启用即失败** | 配置 / 迁移脚本 / `frontend/**/*.ts` |
| **Spring 官方 GA 能力 + 零预发布（阻断）** | **`agentmesh-policy:spring-official`**：① 授权服务器模块启用；② Session API 调用点 + `SessionPort` 仅 PG 适配；③ OTel starter + context-propagation；④ 零 `dev.langchain4j.*`；⑤ `ApplicationModules.verify()` 全绿、JPMS `ModuleLayer` 用例零回归；⑥ RC / Milestone / SNAPSHOT / 未 GA 模块坐标零命中 | `backend/**` / `*.gradle.kts` / `application-*.yml` |
| **Dev-Local 配置静态扫描** | 禁止出现 `winsw` / `memurai` / `*.ps1` / Windows 服务化字样 / 废弃 API；`etcd` / `apisix` 仅 Dep-C/D 可选 profile 放行；校验 `SharedStatePort` = `RedisCache` 全档单一实现、无 Caffeine 实现 | `deploy/dev/**` / `application-dev.yml` |
| **网关正式版 / SharedStatePort 校验** | `spring-cloud-dependencies` BOM 锁 GA 列车，断言网关依赖版本不含 `M` / `RC` / `SNAPSHOT`；`SharedStatePort` 唯一实现 = `RedisCache`（全档） | `*.gradle.kts` / `application-*.yml` |
| **Redis 探活** | `verify-arch` 断言 Dev-Local 启动后 6379 由本机 Redis 容器提供（`redis-cli ping` 通过） | `.github/workflows/*.yml` |
| **同源 ABI 断言** | 同一 `git-sha` jar 在 Dev-Local `bootRun` / Dep-B systemd / OCI 镜像的 ABI + 配置 key 集合一致性（C6） | `tools/assert_same_git_sha.sh` |
| **glibc 基线 / 时区** | 禁 musl / Alpine 镜像变体；时间统一 UTC + `Temporal` | `Dockerfile` / `deploy/**` |
| **版本漂移 / 安全下限 / GA 回退线** | `version-drift` 比对官方 feed；安全下限引用官方 advisory 编号；目标大版本未 GA 时走《开发文档》§16.7 回退线 | `.github/workflows/*.yml` |
| **跨平台三道门** | ① 同源产物硬断言（SBOM + cosign + `assert_same_git_sha.sh` ABI/配置 key 比对）；② hygiene 自动化（LF / 大小写 / 权限位 / 硬编码路径 / glibc 禁 musl / UTC + `Temporal`）；③ 五家云逐家 overlay + `verify-cloud` 五家 smoke | 预提交钩子 + CI 双执行（《开发文档》§2.3） |


```bash
# 首次安装钩子
git config core.hooksPath .githooks

# 紧急情况下跳过钩子（需说明原因）
git commit --no-verify -m "chore: emergency fix"
```

### 4.4 编码规范速查

> 规范定义见《开发文档》[第 12 章](./AgentMesh开发文档.md#12-开发规范)，本节仅作执行层面的速查。

| 语言 | 规范要点 | 强制工具 |
|------|----------|----------|
| Java 25 LTS | **三零硬约束**：禁用预览 / 实验 / 废弃 API（清单见《开发文档》§1.4 原则 11）。虚拟线程（final）用于 I/O 密集任务；`ScopedValue`（JEP 506 final）替代 `ThreadLocal`；并发编排统一用 `CompletableFuture` + `Executors.newVirtualThreadPerTaskExecutor()` + 协作式取消；`synchronized` 无 pinning（JEP 491）但 I/O 路径优先 `ReentrantLock`；`record` / `sealed class` | Spotless + SpotBugs + jdeprscan + **`checkNoPreview` + `checkDeprecated`** |
| TypeScript 7.0 | 命令为 `tsc`（`tsgo` / `@typescript/native-preview` 预览包名禁用）；启用 `strict` + `noUncheckedIndexedAccess`；`using` 管理资源；类型收窄代替类型断言；**TS 7 原生 `tsc --noEmit` + TS 6 bridge 双线**（编译器 API 型工具走 `@typescript/typescript6` / `tsc6`） | Biome/Oxlint + TS 7 `tsc` + TS 6 lint |
| Node 26 LTS | 新代码禁用 `Date`、统一 `Temporal`；`fs.Stats.mtimeInstant` 直接使用；**禁用实验模块 `node:ffi`** | ESLint `no-restricted-globals: Date` |
| Python 3.15 | 所有文件 IO 显式 `encoding="utf-8"`；**统一标准 import，不启用 PEP 810 `lazy import` / `-X lazy_imports` 实验开关** | ruff + pyright |
| pnpm 12 | 唯一前端包管理器；`packageManager` 记大版本线，精确解析以 `pnpm-lock.yaml` 为准；禁止 npm 系命令进入脚本与 CI | `pnpm --version` + lock 校验 |
| Agent 预算 | 每个 Agent 节点配置声明 `AgentBudget`（`maxSteps` 等），缺失拒绝合并 | 《开发文档》§4.7 静态检查 |
| 共享状态（Java 25 LTS） | 业务只依赖 `SharedStatePort`（`RedisCache` 全档唯一实现）；会话模型走 Spring AI Session Memory API、`SessionPort` 仅作 PG 适配；可选加速走 `AccelerationCachePort`（NoOp 默认）；幂等用 PG 唯一约束，不用 SETNX | 《开发文档》§2.1 / §4.7 |
| Spring 官方 GA 能力（Java 侧） | 授权服务器走 Spring Security 7 内置模块；会话模型走 Spring AI Session Memory API；埋点走 Boot 4 OTel starter；AI 编排单一 Spring AI 栈（零 `dev.langchain4j.*`）；业务模块边界走 Spring Modulith（不替代 JPMS `ModuleLayer`）；**零预发布组件** | 《开发文档》§2.1 / §6.1 / §7.6 / §16.5 |
| **零实验 / 零废弃（补充，横切）** | 禁 `tsgo` / `@typescript/native-preview`、Endive Redline/Cranelift、Kotlin 2.4 Experimental 清单（《开发文档》§4.6）、Next 16 `experimental.agentUpgrade` / `agentFeedback` / Build Adapters alpha、`experimental.ppr`、Valkey 9.2 RC；`reactCompiler` / `cacheComponents` 须显式开启（Next 16 默认关闭） | `agentmesh-policy:no-preview` / `feature-adoption` 断言 |


---

## 5. 环境管理（dev/staging/prod）

> 平台需区分开发、预发、生产三套环境，配置与数据严格隔离。**Dev-Local 是本机运行档，不是 `dev` 环境的部署档**。

### 5.1 环境矩阵

| 环境 | 用途 | 部署档 | 部署方式 | 数据 | 触发方式 |
|------|------|:---:|----------|------|----------|
| `dev`（本机） | 开发自测、集成、本地冒烟（**非部署、非生产**） | **Dev-Local（运行档）** | Arch 本机 `bootRun` + `pnpm dev`；依赖由 `compose.dev.yml` 容器化按需拉起 | 开发测试数据 | 本机 `bash deploy/dev/init-dev.sh` |
| `staging` | 预发验收、三档演示 | Dep-B → Dep-C | Linux 服务器（systemd）→ Docker Compose（`compose.linux.yml`） | 脱敏生产数据子集 | `release/*` 分支 + CI `ubuntu-latest` |
| `prod` | 生产运行 | **Dep-B / Dep-C / Dep-D** | Linux systemd（零 Docker）；OCI 镜像；托管 K8s + Helm/ArgoCD | 真实生产数据 | `main` 分支 + Tag + GA 门禁 |

> **口径**：Dev-Local 为**Arch 本机运行档、非部署、非生产、不产出晋级制品**；prod 自 Dep-B 起。三部署档顺序即环境晋级顺序（§5.2 / C7）；一机多环境用独立 PG schema + 端口偏移 + 独立 MinIO bucket 前缀隔离（《开发文档》§3.1）。

### 5.2 环境晋级流程

```
develop（构建制品）→ staging（部署验证）→ main（正式发布）
   ↑ 制品不可变，晋级不重新构建，仅重新打标签重新部署
```

**制品标签晋级规则**（同一镜像 digest 全程不变）：

| 阶段 | 镜像标签 | 说明 |
|------|----------|------|
| develop 构建 | `agentmesh/orchestrator:develop-<git-sha>` | CI-Develop 生成，写入制品清单 |
| staging 晋级 | `agentmesh/orchestrator:staging` | 仅 `docker tag` + 推送，不重新 build |
| 正式发布 | `agentmesh/orchestrator:1.0.0` | Tag `v*` 触发，同时写 SBOM 与签名 |

> 配置不随制品晋级：dev 用 `.env`、staging 用环境变量 / ConfigMap、prod 用 Vault / 阿里云 KMS / 腾讯云凭据管理 / AWS Secrets Manager / Azure Key Vault，经 **External Secrets Operator** 同步；**任何环境禁止把密钥写入镜像或 Git 仓库**。
>
> **制品形态对照**：上表镜像标签适用于容器化形态；**`orchestrator.jar` 是三部署档同源主产物**，Dep-B 附 systemd 单元 + Linux tar，Dep-C/D 的 OCI 镜像**携带同一份 jar**（同源、同 §16 大版本线、可核验），全程不重新编译，靠 SBOM + Ed25519 / cosign 签名 + 同一 `git-sha` 保证等价；**发布时把解析到的镜像 digest 写进制品清单**（跟随最新 GA / LTS 的可复现锚点）。**Dev-Local 不产出任何晋级制品、不进 `develop → staging → prod` 链（C2 非部署）**。三档 manifest 引用的 `git-sha` 一致性由 `agentmesh-policy:baseline` 做**硬断言**（不一致即失败），同源 ABI + 配置 key 集合由 `tools/assert_same_git_sha.sh` 复核。

**三部署档晋级与门禁（顺序强制）**：

| 顺序 | 部署档 | 晋级动作 | 门禁 |
|:---:|:---:|----------|------|
| 前置 | Dev-Local | 本机可运行冒烟（`init-dev.sh` + `probe.sh`），**非部署、不产制品** | `verify-arch` 全程阻断合并与打 tag |
| ① | Dep-B | 同一 jar + systemd 单元 + 优雅停机 | `verify-linux` Phase 4 起阻断 |
| ② | Dep-C | 多架构 OCI 镜像 + compose 全栈 + cosign/SBOM | `verify-docker` Phase 6 起阻断 |
| ③ | Dep-D | Helm / Kustomize / ArgoCD + 云托管组件 | `verify-cloud` Phase 9 / GA 门禁阻断 |

> 顺序为里程碑解锁，不要求每个 PR 串行等待；前一档验收通过才进入下一档开发。制品不可变原则不变：**晋级只重新打标签，不重新构建**。

### 5.3 配置管理

- 本机（Dev-Local）：`application-dev.yml` + `.env`
- 预发（Dep-B/C）：环境变量 / systemd `Environment` / Compose `environment` + `application-staging.yml`
- 生产（Dep-D）：`application-prod.yml` + K8s ConfigMap（非敏感）；密钥走 Vault / 云 KMS，经 **External Secrets Operator** 同步为 K8s Secret

> **配置契约**：同一配置项在三部署档中**语义等价、载体不同**；新增适配器不得改变默认值。环境变量优先级高于 `application-*.yml`，Compose 里只放最小必需项。任何档密钥都不入 Git、不入镜像层。

### 5.4 数据库迁移

```bash
# dev 环境自动迁移（见 §3.2 初始化脚本）
./gradlew flywayMigrate

# staging/prod 迁移需手动审批后执行
./gradlew flywayMigrate -Dspring.profiles.active=staging
```

## 6. CI/CD 流水线

### 6.1 流水线触发矩阵

| 事件 | 流水线 | 执行内容 |
|------|--------|----------|
| Push to `feature/*` | **CI-Feature** | 编译 + 单元测试 + 代码风格 |
| PR to `develop` | **CI-PR** | 全量构建 + 集成测试 + 安全扫描 |
| Push to `develop` | **CI-Develop** | 构建镜像 + 部署集成环境 |
| PR to `main` | **CI-Release** | 全量 + 性能基准 + E2E |
| Tag `v*` | **CD-Release** | 制品签名 + 发布包生成（三档制品） |
| 部署档解锁 | **verify-dep-B/C/D** | 按 §1.3.2 顺序转阻断：Linux 服务器 → Docker → 云（见 §6.2、§10） |


### 6.2 CI-PR 流水线详解

```yaml
# .github/workflows/ci-pr.yml 核心步骤（门禁按三部署档分阶段转阻断；**策略类门禁已收敛为 verify-policy 单一入口 + version-drift**）
jobs:
  verify-arch:                             # 前置：Dev-Local 本机运行，全程阻断 job 之一
    runs-on: archlinux                    # 真 Arch runner 或 archlinux:base-devel 容器（建议至少一次真 runner 验滚动库/glibc）
    steps:
      - setup-java: 25 (temurin)         # 主线 25 LTS，不钉补丁号
      - setup-node: 26                  # 主线 26 LTS
      - run: sh <(curl -sSfL https://get.pnpm.io/install.sh)      # pnpm 12 standalone
      - run: pnpm install --frozen-lockfile
      - run: ./gradlew build integrationTest --no-daemon
      # agentmeshPolicy：baseline / no-preview / no-deprecated / feature-adoption / spring-official 五条规则集一次跑完（《开发文档》§16.8）
      - run: pnpm -r type-check            # TS 7 原生 tsc --noEmit + TS 6 bridge 双线
      - run: pnpm -r test --coverage       # Vitest 5.x 当前 GA --coverage
      - run: pnpm -r build                 # Vite 8 / Next.js 16
      - run: bash deploy/dev/init-dev.sh   # compose.dev.yml 拉依赖 + bootRun 冒烟 + probe.sh 探活（含 6379 by Redis）
      - run: ./gradlew agentmeshPolicy --no-daemon
      # 静态断言：组件级 GA / 回退线 / 兼容下限 / 官方 advisory 安全下限 / 三零 / 特性用满 / 非 :latest / 三档 git-sha 同源（硬断言）
      - run: bash deploy/dev/assert-dev-local.sh
      - run: pnpm audit / OWASP Dependency-Check / pip-audit / 提示词注入红队测试

  verify-linux:                            # ① Dep-B：Phase 4 起阻断（no-docker / 原生 systemd）
    runs-on: ubuntu-latest
    steps:
      - setup-java: 25 (temurin)
      - run: ./gradlew build integrationTest --no-daemon
      - run: ./gradlew agentmeshPolicy --no-daemon
      - run: bash deploy/linux/install.sh --dry-run
      - run: pnpm install --frozen-lockfile && pnpm -r type-check

  verify-docker:                           # ② Dep-C：Phase 6 起阻断
    runs-on: ubuntu-latest
    steps:
      - docker/setup-qemu-action + docker/setup-buildx-action
      - run: docker buildx build --platform linux/amd64,linux/arm64 --push -t agentmesh:${{ github.sha }} .
      - run: docker buildx imagetools inspect agentmesh:${{ github.sha }}
      - run: docker compose -f deploy/portable/compose.linux.yml up -d --wait
      - run: syft / trivy / cosign sign --yes <digest> / cosign attest --type cyclonedx
      # 可选：docker compose -f deploy/portable/compose.apisix.yml up -d --wait（APISIX 边缘 profile 冒烟）

  verify-cloud:                            # ③ Dep-D：Phase 9 / GA 门禁阻断
    runs-on: ubuntu-latest
    steps:
      - run: kind create cluster
      - run: helm install agentmesh deploy/portable/charts/agentmesh
      - run: kubectl rollout status deploy/agentmesh-orchestrator
      - run: kubectl apply -k deploy/portable/kustomize/overlays/prod
      - run: cosign verify <digest> / argocd app diff
      # 五家云逐家 smoke（strategy.matrix.cloud: ack/tke/cce/eks/aks）
      # overlay：values-ack.yaml / values-tke.yaml / values-cce.yaml / values-eks.yaml / values-aks.yaml（见《开发文档》§3.5）
      # External Secrets（含阿里云 KMS / 华为云 DEW）/ KEDA ScaledObject / 同源 ABI 断言生效检查

  version-drift:                         # 全程阻断：官方渠道 GA / LTS 漂移检测（《开发文档》§16.6）
    runs-on: ubuntu-latest
    steps:
      - run: bash tools/version_drift.sh --feed official --fail-on-minor-behind --check-ga-fallback

  verify-policy:                         # 全程阻断：单一入口，五条规则集一次跑完（《开发文档》§16.8）
    runs-on: ubuntu-latest
    steps:
      - run: ./gradlew agentmeshPolicy --no-daemon
      - run: bash tools/assert_features.sh          # §16.5 矩阵：声明未启用即失败
      - run: pnpm -r lint:deprecation
      - run: bash tools/assert_no_deprecated.sh
      - run: bash tools/assert_spring_official.sh   # R6–R9 五项 GA 替换 + 零预发布组件
      - run: bash tools/assert_same_git_sha.sh      # 同源 ABI + 配置 key 集合硬断言

  eval-tests:
    matrix: { os: [archlinux, ubuntu-latest], python: [3.15] }
    steps:
      - setup-python: 3.15
      - uv sync
      - pytest eval/tests -q --cov=eval --cov-report=xml
```

> **门禁收敛（《开发文档》§16.8）**：`agentmeshPolicy` 是单一 Gradle 约定插件入口（`build-logic/` + OPA/Rego 规则包），预提交钩子、PR 门禁、发布前校验调用同一规则集；旧 `checkVersionBaseline` / `checkNoPreview` / `checkDeprecated` / `checkFeatureAdoption` / `checkSpringOfficialAdoption` 仅作规则 ID 别名，不再注册独立 task 或独立 CI job。**门禁分层**：`verify-arch` / `verify-policy` / `version-drift` 全程阻断合并与打 tag；`verify-linux` / `verify-docker` / `verify-cloud` 按 §1.3.2 阶段转阻断，GA 前三部署档 + 五家云逐家 smoke 全绿。Linux / Docker / 云验证全部前移到 `ubuntu-latest` + 按量临时云资源；本机只跑 Dev-Local。三档制品 `git-sha` 一致性为**硬断言**（不一致即失败），同源 ABI + 配置 key 集合由 `tools/assert_same_git_sha.sh` 硬校验。

### 6.3 质量门禁

| 指标 | 阈值 | 是否阻断合并 | 生成方式 |
|------|------|:---:|----------|
| 单元测试通过率 | 100% | ✅ | Gradle Test Report |
| Java 行覆盖率 | ≥ 70% | ✅ | JaCoCo XML 报告，PR 评论展示增量覆盖率 |
| TS 行覆盖率 | ≥ 60% | ✅ | Vitest `--coverage` |
| Python 行覆盖率 | ≥ 80% | ✅ | pytest-cov |
| 严重/高危漏洞 | 0 | ✅ | OWASP Dependency-Check / pnpm audit / pip-audit |
| 构建耗时 | < 15 min | ⚠️ 仅告警 | CI 计时 |
| 重复代码率 | < 5% | ⚠️ 仅告警 | SonarQube |
| Agent 预算配置 | 每个 Agent 节点声明 `AgentBudget`（至少 `maxSteps`） | ✅ | 静态扫描（《开发文档》§4.7） |
| 部署档配置 | `DEPLOY_PROFILE=Dep-B,Dep-C,Dep-D` 三档齐全且顺序固定 | ✅ | `agentmesh-policy:baseline` |
| LF / 大小写 / 权限 / 锁文件 | 全量 LF、`.sh` 可执行位、无大小写冲突、`pnpm-lock.yaml` 一致 | ✅ | 预提交钩子（§4.3） |
| 三部署档制品同源 | 同一 `git-sha`；ABI + 配置 key 集合一致 | ✅ 硬阻断（不一致即失败） | `agentmesh-policy:baseline` + `assert_same_git_sha.sh` |
| **Spring 官方 GA 能力采用 + 零预发布组件** | 5 项 GA 替换逐条有启用证据；`dev.langchain4j.*` / 自研 OAuth / 手工 OTel 装配 / 未 GA 模块坐标零命中 | ✅ | `agentmesh-policy:spring-official` + `verify-policy` 全程阻断 |


**覆盖率与静态检查落地配置**：

```yaml
# codecov.yml —— 按语言分组门禁，PR 评论展示增量覆盖率
coverage:
  status:
    project:
      default: { target: 70%, threshold: 1% }
      java:    { target: 70%, threshold: 1%, flags: [java] }
      ts:      { target: 60%, threshold: 1%, flags: [ts] }
      py:      { target: 80%, threshold: 1%, flags: [py] }
    patch:
      default: { target: 80%, threshold: 1% }   # 新增代码增量覆盖率
comment:
  layout: "reach, diff, flags, files"
  behavior: default
flags:
  java: { paths: [backend/] }
  ts:   { paths: [frontend/] }
  py:   { paths: [eval/] }
```

```bash
# Java：JaCoCo XML → Codecov；并用 jdeprscan 拦截废弃 API
# agentmeshPolicy / jdeprscanAll 为项目自定义 task，定义见《开发文档》§13.1 / §16.8
./gradlew jacocoTestReport agentmeshPolicy

# 前端：Vitest 5.x 当前 GA + @vitest/coverage-v8（Node 26 / Vite 8 / pnpm 12）
pnpm -r test --coverage

# Python：pytest-cov + pyright 类型检查（Python 3.15）
pytest eval/tests -q --cov=eval --cov-report=xml
pyright eval/
```

| 检查 | 工具 | 门禁动作 |
|------|------|----------|
| Java 覆盖率 | JaCoCo XML → Codecov / jacoco-badge-generator | PR 评论 + 未达标阻断 |
| Java 废弃 API | `jdeprscan --release 25`（Gradle task `jdeprscanAll`） | 新增调用阻断 |
| **零预览 / 零实验 / 零废弃（三零）** | `agentmesh-policy`（`no-preview` + `no-deprecated` + `baseline`）+ grep（同上） | **命中即拒绝合并**；不扫 `docs/**` |
| Session 作用域租户绑定 | 静态扫描 `SessionPort` 使用点的租户级作用域绑定 + `checkDeprecated` 拦截废弃会话 API | 缺失 / 命中废弃 API 即拒绝合并（R2 防串租户） |
| Redis 8 ACL | ACL 规则静态审计（`@read` 含 `FT.SEARCH`、`@write` 含 `JSON.SET`） | 越权 / 误拒规则阻断 |
| **稳定特性利用（阻断）** | `agentmesh-policy:feature-adoption` 对照《开发文档》§16.5 矩阵逐条断言：虚拟线程开关、Session API、`SemanticCacheScopeResolver`、显式 `ToolCallback`、Jackson 3、Cache Components / `proxy.ts` / `reactCompiler: true`、TS 7 `tsc` 双线、`uuidv7()`、**pgvector HNSW + iterative scan + `halfvec`**、`Temporal`、Endive 解释器 SIMD + WasmGC、Spring Security 7 授权服务器 / Boot 4 OTel starter / Spring AI 单一栈 / Spring Modulith | **声明未启用即拒绝合并**（§16.5 阻断门禁） |
| **Spring 官方 GA 能力采用 + 零预发布（阻断）** | `agentmesh-policy:spring-official` 对照《开发文档》§16.5 替换对照表逐条断言 5 项已启用；`baseline` 命中 RC / Milestone / SNAPSHOT / 未 GA 模块坐标即失败 | **声明未启用或残留非 GA 组件即拒绝合并**（R6–R9） |
| TS 类型与覆盖率 | TS 7 原生 `tsc --noEmit` + TS 6 bridge lint + Vitest coverage | 阻断 |
| Python 类型与覆盖率 | `pyright` + `pytest-cov` | 阻断 |
| 依赖收敛 | `gradle dependencies` / `pnpm ls` / `uv pip check` | 冲突阻断 |
| Agent 预算 | 静态扫描 `AgentBudget` 声明（《开发文档》§4.7） | 缺失拒绝合并 |
| 部署档配置 | `profile.env` 校验（§1.3.2） | 被改即失败 |

> **三零四处一致的实际对象**：《开发文档》§13.1（Gradle `JavaCompile` / `JavaExec` / `Test`）、§13.2（CI）、§3.2（本机运行）、§3.3（systemd），以及 §3.1 容器的 `JAVA_TOOL_OPTIONS`，**均不得出现 `--enable-preview` / 废弃 / 实验 API**；`agentmesh-policy` 扫描上述全部位置与源码，命中即失败。并发编排统一用 `CompletableFuture` + 虚拟线程池，Native Image 已禁用（《开发文档》§13.3）。**门禁收敛**：预提交钩子、PR 门禁、发布前校验都调用同一 `agentmesh-policy` 规则集，旧 `check*` 名仅作规则 ID 别名（《开发文档》§16.8）。

### 6.4 制品发布流程

```
代码合并到 main → CD-Release 触发
    → 构建后端 JAR（Gradle bootJar）              ← 三档同源主产物（Dev-Local 不产制品）
    → 构建前端静态包（pnpm -r build）
    → 按 §1.3.2 顺序产出三档制品（Dev-Local 不产制品）：
          ① Dep-B：systemd 单元 + Linux tar
          ② Dep-C：buildx 多架构 OCI 镜像（amd64/arm64）+ compose.linux.yml
          ③ Dep-D：Helm chart / Kustomize overlay / ArgoCD Application + values-{cloud}.yaml
    → cosign keyless 签 digest（非 tag）+ SBOM（CycloneDX）+ Trivy 扫描 + OCI referrers attestation
    → Ed25519 验签 jar + cosign 验签镜像 digest；制品上传 MinIO / OCI Registry
    → 创建 GitHub Release + 三部署档发布说明 + 签名校验清单（含 digest 清单）
```

---

## 7. 测试策略

### 7.1 测试分层

```
┌─────────────────────────────────────────┐
│  E2E 测试（Playwright）                  │  ← 用户工作流完整路径
│  覆盖率目标：核心路径 100%               │
├─────────────────────────────────────────┤
│  集成测试（Testcontainers）              │  ← 模块间交互
│  覆盖率目标：API 端点 100%              │
├─────────────────────────────────────────┤
│  单元测试（JUnit 5 / Vitest / pytest）   │  ← 函数/类级别
│  覆盖率目标：Java ≥70%, TS ≥60%, Py ≥80%│
├─────────────────────────────────────────┤
│  静态分析（SpotBugs / ESLint / ruff）    │  ← 代码质量
└─────────────────────────────────────────┘
```

### 7.2 单元测试示例

**Java（JUnit 5 + MockMvc）— 验证编排服务入参校验：**

```java
@Test
void should_return_400_when_workflow_definition_invalid() {
    var invalidDef = """
        {"nodes": [], "edges": [{"from": "n1", "to": "n2"}]}
        """;

    mockMvc.perform(post("/api/workflows")
            .contentType(MediaType.APPLICATION_JSON)
            .content(invalidDef))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").value("NODE_NOT_FOUND"));
}
```

**TypeScript（Vitest + Testing Library）— 验证画布节点面板渲染：**

```typescript
it('should render node palette with MCP tools', async () => {
  render(<NodePalette plugins={mockMcpPlugins} />);
  expect(await screen.findByText('GitHub Search')).toBeInTheDocument();
  expect(screen.getByText('Calculator')).toBeInTheDocument();
});
```

**Python（pytest）— 验证评估指标阈值：**

```python
def test_faithfulness_threshold():
    dataset = load_testset("eval/datasets/faithfulness_test.json")
    result = evaluate(dataset, metrics=[faithfulness])
    assert result["faithfulness"] >= 0.85, "Faithfulness below threshold"
```

### 7.3 集成测试

使用 Testcontainers 启动真实依赖容器（PostgreSQL / Redis / Kafka），验证跨模块交互：

```java
@Testcontainers
@SpringBootTest
class WorkflowIntegrationTest {

    @Container
    static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:18-alpine");

    @Test
    void should_execute_workflow_end_to_end() {
        // 创建工作流 → 触发执行 → 验证状态流转
    }
}
```

### 7.4 测试命名与组织

- 测试类与被测类同包，命名 `被测类名 + Test`
- 测试方法命名：`should_<预期结果>_when_<条件>`
- 每个测试只验证一个行为，独立可重复运行

### 7.5 Arch 本机运行档 / CI 注意项

| 项 | 处理 |
|----|------|
| Testcontainers | 集成测试容器统一由 CI `ubuntu-latest` 承担（Dep-B/C/D 门禁）；**Dev-Local 本机不依赖 Docker（`extra` 源原生提供）**；容器内路径用 `/` 风格，避免 `\` 转义 |
| Bind mount I/O | CI 一律用命名卷（Docker Volume），与生产一致；本机开发目录放原生 ext4 / btrfs，不跨文件系统挂载 |
| Playwright | 浏览器矩阵至少含 Chromium + WebKit；用 `pnpm exec playwright install`，不依赖 `--with-deps` |
| Shell | 脚本用 `bash`（跨平台 bash 7），避免 `powershell.exe` 与 CI 默认 shell 差异 |
| 路径与换行 | 测试断言统一用 `Path` 拼装；`.gitattributes` 强制 `eol=lf` + `.sh` 可执行位 |
| 零预览 / 零预发布组件 | `verify-arch` / `verify-linux` 两个 job 都跑 `checkNoPreview` + `checkSpringOfficialAdoption`，**不得出现 `--enable-preview` 或任何 RC / Milestone / SNAPSHOT / 未 GA 模块坐标**；与《开发文档》§13.1 / §13.3 / §16.5 的禁用口径对齐 |
| Node 26 LTS / Temporal | `engines` + `engine-strict=true` + `packageManager`；镜像用 `node:26-bookworm-slim`，禁止 `:latest`；前端新代码用 `Temporal` 替代 `Date`，禁用实验模块 `node:ffi` |
| pnpm 12 | 全档 `install.sh`；CI 缓存 `~/.pnpm-store`（连带 metadata cache）而非 `node_modules`；`pnpm install --frozen-lockfile` 在 CI 自动生效 |
| 16GB 内存 | Arch 本机 CI 不跑全量容器 + 本地模型；`verify-arch` 按 §3.1 限额，重负载前移 Linux job |


---

## 8. 插件开发专项流程

### 8.1 插件开发生命周期

```
需求确认 → 脚手架生成 → 编码实现 → 本地调试（热重载）
    → 单元测试 → 打包 → 本地安装验证 → 提交插件仓库
    → CI 扫描 → 签名 → 发布到插件市场 → 用户安装
```

### 8.2 前置准备：安装 AgentMesh CLI

AgentMesh CLI 是插件开发的必备工具，随仓库 `cli/` 目录构建，或直接从 Maven 中央仓库获取：

```bash
# 方式一：从源码构建（开发版）
./gradlew :cli:installDist
# 将 cli/build/install/agentmesh-cli/bin 加入 PATH

# 方式二：通过 scoop（Arch 本机）/ Homebrew（Linux / macOS）
scoop bucket add agentmesh https://github.com/agentmesh/scoop-bucket.git
scoop install agentmesh-cli

# 方式三：从 Maven Central 拉取发布版
mvn dependency:copy -Dartifact=io.agentmesh:agentmesh-cli:1.0.0:jar -DoutputDirectory=./cli

# 验证安装（全档 bash / POSIX shell 一致）
agentmesh --version
# AgentMesh CLI 1.0.0 (Java 25 LTS / Node 26 LTS)
```

> **CLI 版本对齐（强制）**：CLI 的 `MAJOR.MINOR` 必须与目标平台版本一致（`agentmesh-cli 1.0.x` ↔ 平台 `1.0.x`），避免脚手架生成的 `plugin.json` 与平台 `minPlatformVersion` 不兼容。`init-dev.sh` / `init-dev.sh` 会把该校验作为第 6 步。
>
> 该 CLI 提供 `plugin init / dev / sign / publish` 四个子命令，详细用法见下文。

### 8.3 使用脚手架生成插件

```bash
# 生成 MCP 插件骨架（Java 25）
agentmesh plugin init mcp-github-search \
    --type mcp \
    --lang java \
    --output plugins/mcp-github-search

# 生成 Skill 插件骨架（L3 深沙箱，Wasm / Rust 编译目标）
agentmesh plugin init skill-code-formatter \
    --type skill \
    --lang wasm \
    --sandbox L3 \
    --output plugins/skills/code-formatter

# 生成内部可信 Skill（L1 浅沙箱，Java，MVP 默认）
agentmesh plugin init skill-internal-formatter \
    --type skill \
    --lang java \
    --sandbox L1 \
    --output plugins/skills/internal-formatter
```

> `--sandbox` 取值 `L1|L2|L3`，与《开发文档》[§9.1 分级隔离](./AgentMesh开发文档.md#911-为什么必须分级) 一致。**平台会对 `publisher=community` 的插件忽略自声明档位、强制提升到 L3**；CLI 在 `plugin publish` 阶段即做校验并给出提示。

生成结构：

```
plugins/mcp-github-search/
├── plugin.json             # 元数据（ID、版本、权限声明）
├── build.gradle.kts        # 构建配置
├── src/main/java/...       # 入口类（实现 McpPlugin）
└── tests/                  # 测试
    ├── unit/               # 逻辑测试
    └── integration/        # 沙箱执行测试
```

**L3（Wasm / Rust）插件结构**（`--sandbox L3` 生成，与上面的 Java MCP 骨架不同）：

```
plugins/skills/code-formatter/
├── plugin.json             # sandboxLevel: L3、publisher、capability 声明
├── Cargo.toml              # crate-type = ["cdylib"]，目标 wasm32-wasip1
├── wit/                    # WASI 接口定义（host function 声明）
├── src/lib.rs              # Skill 逻辑，导出 wit-bindgen 生成的接口
└── tests/                  # 实例化测试 + capability 越权测试
```

```bash
# 构建（Rust → Wasm，锁目标三元组）
rustup target add wasm32-wasip1
cargo build --release --target wasm32-wasip1
cp target/wasm32-wasip1/release/code_formatter.wasm dist/
```

> 产物为 `.wasm` 字节码，安装时同样走 Ed25519 验签（§8.5）；`publisher=community` 强制 L3，见上文。L1/L2 的 Java Skill 仍产出 JAR。

### 8.4 本地调试（热重载）

```bash
# 终端 1：启动平台开发模式
./gradlew bootRun --args='--spring.profiles.active=dev'

# 终端 2：监听插件变更，自动卸载旧版并加载新版
agentmesh plugin dev plugins/mcp-github-search
```

### 8.5 插件测试专项

每个插件在 CI 中额外执行：

1. **沙箱分级加载测试** — L1 验证 ModuleLayer 封装与 Metaspace 回收；L2 验证 Worker JVM 进程边界与低权账号；L3 验证 Wasm 模块可实例化、WASI capability 未声明即不可见
2. **权限声明校验** — 检查 `plugin.json` 是否超范围申请系统权限 / host function
3. **签名验证** — 安装时用 Ed25519 公钥校验插件完整性（Wasm 字节码同样验签）
4. **资源配额测试** — 验证 CPU/内存/并发限制在对应 `SandboxExecutor` 实现下生效
5. **来源提升校验** — `publisher=community` 的插件必须被强制提升到 L3，否则 CI 失败

### 8.6 插件发布

```bash
# 1. 打包
cd plugins/mcp-github-search && gradle build

# 2. 签名（开发者私钥）
agentmesh plugin sign build/libs/github-search-1.0.0.jar \
    --private-key ~/.agentmesh/dev-key.pem

# 3. 发布到市场（需开发者权限）
agentmesh plugin publish build/libs/github-search-1.0.0.jar.signed \
    --registry https://plugins.agentmesh.local
```

---

## 9. 发布流程

### 9.1 版本号规则（语义化版本 2.0）

`MAJOR.MINOR.PATCH`

| 变更类型 | 版本变更 | 示例 |
|----------|----------|------|
| 不兼容的 API 变更 | MAJOR | 1.0.0 → 2.0.0 |
| 向后兼容的新功能 | MINOR | 1.0.0 → 1.1.0 |
| 向后兼容的缺陷修复 | PATCH | 1.0.0 → 1.0.1 |

### 9.2 发布窗口

| 里程碑 | 发布类型 | 内容 |
|--------|----------|------|
| Phase 结束 | SNAPSHOT | 集成环境验证 |
| 每 3 周 | Alpha | 内部测试，功能冻结 |
| 每 5 周 | Beta | 外部有限测试 |
| 第 15 周 | GA (v1.0.0) | 正式发布 |

> **文档版本 ≠ 产品版本**：三份文档统一标注 **v2.0.0**，与上表的**产品版本 1.0.0** 语义独立、数值不必一致。v1.0.0 阶段经历多轮架构基线级整体重排，本轮依语义化版本规则**升 MAJOR 至 v2.0.0**，后续按 `v2.x.y` 递增，**不再「内容修订不改号」**（《开发文档》§17.3）。文档修订不触发产品发版；产品发版也不要求文档改号。§8.2 的「CLI 1.0.x ↔ 平台 1.0.x」对齐规则同样只针对产品版本。
>
> **零预发布组件口径澄清**：上表的 Alpha / Beta / SNAPSHOT 仅为**产品版本阶段标签**，不代表采用任何技术的预览 / 实验 / 预发布组件；所有第三方依赖与 Spring 官方模块仍须为当前 GA / LTS 正式列车，由 `agentmesh-policy:baseline` + `spring-official` + `version-drift` 阻断，RC / Milestone / SNAPSHOT 依赖坐标与预览期包名一律禁入（《开发文档》§1.4 原则 11 / §16.7 / §16.8）。

### 9.3 GA 发布步骤

```bash
# 1. 从 develop 创建发布分支
git checkout develop && git pull
git checkout -b release/v1.0

# 2. 版本号对齐
./gradlew setVersion --version=1.0.0
cd frontend && pnpm version 1.0.0

# 3. 发布候选构建
git commit -am "chore: release v1.0.0-rc1"
git tag v1.0.0-rc1
git push origin release/v1.0 --tags

# 4. CI 构建制品 → 部署预发环境（见 §5 环境管理）→ 验收测试

# 5. 验收通过后，打正式标签
git tag -a v1.0.0 -m "AgentMesh v1.0.0 GA"
git push origin v1.0.0

# 6. 合并回 main 和 develop
git checkout main && git merge release/v1.0 --no-ff
git checkout develop && git merge release/v1.0 --no-ff
git push origin main develop

# 7. 生成发布说明
gh release create v1.0.0 --generate-notes
```

### 9.4 发布制品清单

| 制品 | 格式 | 存储位置 |
|------|------|----------|
| 后端 JAR | `orchestrator-1.0.0.jar` | GitHub Releases + MinIO |
| 前端静态包 | `web-console-1.0.0.tar.gz` | 同上 |
| Docker 镜像 | `agentmesh/orchestrator:1.0.0` | 私有 Registry |
| Docker Compose 包 | `agentmesh-stack-1.0.0.zip` | GitHub Releases |

| 插件 SDK | `plugin-sdk-1.0.0.jar` | Maven Central / 插件市场 |
| CLI 工具 | `agentmesh-cli-1.0.0.zip` | GitHub Releases |
| Dep-B Linux 服务包 | `agentmesh-linux-1.0.0.tar.gz`（jar + systemd 单元 + install.sh） | GitHub Releases（**强制**） |
| Dep-C 容器包 | `agentmesh-stack-1.0.0.zip` 已含 compose.linux.yml；多架构 OCI 镜像 `agentmesh/orchestrator:1.0.0` | 私有 Registry（**强制**） |
| Dep-D 云部署包 | `agentmesh-chart-1.0.0.tgz` + kustomize overlays + ArgoCD ApplicationSet | OCI Registry / GitHub Releases（**强制**） |
| 供应链附件（可选增强） | `sbom.cdx.json` + cosign 签名 / attestation + Trivy 扫描报告 | OCI referrers |
| 前端生产目录 | `pnpm --filter <app> --prod deploy <dir>` 的自包含目录（剔除 devDependencies） | 随静态包发布 |

> **三部署档制品全部为强制交付物**，引用同一 `git-sha`；`orchestrator.jar` 为三档同源主产物。
> **Dev-Local 不产出任何晋级制品（C2 非部署）；prod 自 Dep-B 起。**


---

## 10. 里程碑验收流程

> 每个 Phase 结束需通过验收，验收通过后合并入 `develop` 进入下一 Phase。各 Phase 对应的业务场景见《应用场景》对应章节。

| 验收项 | 负责人 | 验收标准 | 关联场景 |
|--------|--------|----------|----------|
| 功能完成度 | Tech Lead | 该 Phase 所有用户故事 Done | — |
| 测试覆盖率 | QA | Java ≥70%、TS ≥60%、Python ≥80% | — |
| 性能基准 | 性能工程师 | 虚拟线程并发 ≥500/s，P99 < 200ms | ITSM 场景 |
| 安全扫描 | 安全工程师 | 零高危漏洞 | 合规风控场景 |
| 文档完整性 | Tech Writer | API 文档 + 用户指南已更新 | — |
| 演示验证 | PM | 端到端场景现场演示通过 | 每 Phase 至少 1 个场景演示 |
| 画布复杂度标记 | PM | `complexityWarning` 工作流已人工确认或转代码式开发（见《应用场景》§13.5），未处理项登记 Issue | 低代码开发场景 |
| 部署档解锁 | Tech Lead / SRE | 前置 Dev-Local 可运行冒烟全绿（非部署、无签名回滚门禁）→ ① Dep-B systemd/优雅停机 → ② Dep-C 多架构镜像 + cosign → ③ Dep-D Helm/ArgoCD + **五家云逐家 smoke**；**前一档验收通过才进入下一档开发** | 全场景（非功能性） |
| Agent 预算 | Tech Lead | 所有 Agent 节点声明 `AgentBudget`，静态检查全绿（《开发文档》§4.7） | 全场景 |
| 跨平台 hygiene | QA | LF / 大小写 / 权限 / 路径四类检查全绿；统一 glibc 基线（无 musl/Alpine 变体）、UTC + `Temporal`、同源 ABI + 配置 key 集合断言全绿 | 全场景 |
| **R1 重构解锁（先做）** | Tech Lead | `SharedStatePort` 全档单一 `RedisCache` 实现、`AccelerationCachePort` 可选注入；源码 0 处 Caffeine 残留；共享状态用例一次覆盖三档 | 全场景 |
| **R2 重构解锁（先做）** | Tech Lead | 会话全量迁 Spring AI 2.1.x Session API（`SessionAdvisors.session()` + PG dialect）；`no-deprecated` 对 `ChatMemory` 全家桶零命中；跨租户会话渗透用例全绿 | 全场景 |
| **R6 重构解锁（先做）** | Tech Lead | AI 编排收敛到 Spring AI 2.1.x 单一栈；源码 / 构建配置 / lock 文件零 `dev.langchain4j.*`；决策 / 本地推理 / RAG 三类原辅助用例单一栈回归全绿 | 全场景 |
| **R3 重构解锁（再做）** | Tech Lead | 工具统一显式 `ToolCallback` + `ToolCallingAdvisor`；MCP 全量 Streamable HTTP；`spring.ai.*.chat.options.model` / `toolNames` 零命中 | 全场景 |
| **R7 重构解锁（再做）** | Tech Lead | OAuth 2.1 授权服务器由 Spring Security 7 内置模块承载；授权码 / DPoP / Token Exchange 用例全绿；零自研 OAuth / 第三方 IdP 协议栈 | 全场景 |
| **R8 重构解锁（再做）** | Tech Lead | `spring-boot-starter-opentelemetry` 统一埋点 + `spring.reactor.context-propagation=auto`；零手工 `OpenTelemetrySdk` 装配；SCG → 编排 → MCP TraceId 贯通用例全绿 | 全场景 |
| **R4 重构解锁（再做 / 编译器切换最后）** | Tech Lead | `proxy.ts` + `cacheComponents: true` + `reactCompiler: true` 迁移完成；Biome/Oxlint 规则等价验证通过；TS 7 `tsc` / TS 6 bridge 双线登记进 §16.5；零实验 flag；**编译器切换须先过《开发文档》§16.7 GA 回退线验收** | 全场景 |
| **R5 重构解锁（最后，可选）** | Tech Lead | OpenAPI 3.1 生成 TS 客户端与手写 DTO 零差异；前后端契约用例全绿；排在回退线验收之后 | 全场景 |
| **R9 重构解锁（最后）** | Tech Lead | Spring Modulith `ApplicationModules.verify()` 全绿；模块依赖红线用例通过；L1/L2/L3 沙箱（JPMS `ModuleLayer` / Endive Wasm）用例零回归；**不替代沙箱边界** | 全场景 |
| **统一门禁（三零 + 特性用满）** | QA | **`./gradlew agentmeshPolicy` 全绿**（baseline / no-preview / no-deprecated / feature-adoption / spring-official）；源码 0 命中预览 / 实验 / 废弃 API / **未 GA 预发布组件**；§16.5 矩阵声明特性 100% 有启用证据 | 全场景 |
| **版本漂移 / GA 回退线** | SRE | `version-drift` 无落后 GA minor；安全下限引用官方 advisory 编号；目标大版本未 GA 时回退线生效；升级 PR 通过 CI 双跑回归 | 全场景 |
| **跨平台三道门** | QA / SRE | 同源产物硬断言（SBOM + cosign + ABI/配置 key）、hygiene 自动化、五家云逐家 overlay + smoke 全绿 | 全场景（非功能性） |
| **16GB Dev-Local 标准流程** | SRE | `init-dev.sh` 步骤 0 内存画像全绿；`compose.dev.yml` 默认 4 容器、pgvector 扩展 ≥ 0.8.7；本机无 OOM | 全场景（非功能性） |


### 验收会议流程

1. **演示（Demo）** — 开发团队现场演示该 Phase 对应的核心业务场景（场景清单见《应用场景》）
2. **数据核对** — 展示测试报告、覆盖率、安全扫描结果
3. **问题记录** — 遗留问题登记到 Issue，标注责任人与截止日期
4. **签字确认** — PM、Tech Lead、QA 三方确认，Phase 状态置为 Done

---

## 11. 紧急修复流程（Hotfix）

### 11.1 触发与响应

```
发现生产缺陷 → 评估严重等级 → Sev-0 / Sev-1 触发 Hotfix
    → 从 main 拉取 hotfix 分支
    → 修复 + 测试 + PR → 紧急审查（2 人快速审批）
    → 合并 main + develop → 打补丁标签 → 紧急部署
```

| 等级 | 响应时间 | 部署方式 |
|------|----------|----------|
| **Sev-0**（系统不可用） | 30 分钟内 | 热修复 + 滚动重启 |
| **Sev-1**（核心功能受损） | 2 小时内 | 补丁版本 + 标准部署 |
| **Sev-2**（一般缺陷） | 下一常规发布 | 走正常流程 |

> **编号图例（三份文档统一）**：`Pri-*` = 场景业务优先级（《应用场景》§2）；`Ph*` = 里程碑 Phase（《应用场景》各表「Phase」列）；`Sev-*` = 缺陷严重等级（本节）；`Dev-Local` = Arch 本机运行档（非部署、非生产）；`Dep-B / Dep-C / Dep-D` = Linux 服务器 / Docker / 云服务器三部署档，开发顺序即档位顺序（《开发文档》§1.3.2）。禁止再用裸 `P<n>` 同时表达多种含义。

### 11.2 Hotfix 操作

```bash
# 1. 从 main 拉取（必须是当前生产代码）
git checkout main && git pull
git checkout -b hotfix/01-critical-mcp-crash

# 2. 修复 + 测试 + 提交
git commit -m "fix(mcp): prevent NPE when tool result is null"

# 3. 创建 PR 到 main（紧急审查，2 人审批）

# 4. 合并后同步回 develop
git checkout develop
git merge hotfix/01-critical-mcp-crash --no-ff

# 5. 打补丁标签
git tag v1.0.1
git push origin v1.0.1

# 6. 触发 CD-Release 紧急部署
```

### 11.3 Dev-Local 本机运行回滚（非部署）

> Dev-Local 非部署、非生产、不产出晋级制品，**不设签名回滚门禁**；本机回退只需切回可运行的源码 / 依赖版本并重新冒烟。

| 步骤 | 操作（bash） |
|------|-------------------|
| 1 停止 | `kill $(cat /tmp/agentmesh-bootRun.pid)` 或 IDE 停 `bootRun` |
| 2 依赖回退 | `docker compose -f deploy/dev/compose.dev.yml down`；如需换镜像 tag，改 `deploy/dev/.env` 后重新 `up -d --wait` |
| 3 代码回退 | `git checkout <上一可用 commit>` / `git revert` |
| 4 重新冒烟 | `bash deploy/dev/init-dev.sh` + `bash deploy/dev/probe.sh` |
| 5 验证 | `curl /actuator/health` + 执行一个只读工作流 |

> 本机回退目标可以是本地构建产物，**不需要 Ed25519 验签**；签名校验只针对 Dep-B/C/D 的晋级制品（§9.4 / §6.4）。

**三部署档回滚（并列，不互相替换）**：

| 部署档 | 回滚动作 | 校验 |
|--------|----------|------|
| Dep-B | 换回上一版本 jar → `systemctl restart agentmesh` | Ed25519 验签 + `/actuator/health` |
| Dep-C | `docker compose up -d` 指向上一 digest | `cosign verify <digest>` |
| Dep-D | `kubectl rollout undo` / ArgoCD sync 到上一 revision | 签名 + SBOM attestation + readiness probe |

> 三部署档回滚**不影响 Dev-Local 本机运行**；本机始终是可随时重建的开发基线，但不是发布基线。

## 12. 安全审查融入

> 安全是门禁的一部分，融入全流程而非事后补充。详见《开发文档》[第 6 章](./AgentMesh开发文档.md#6-安全治理)。

### 12.1 各阶段安全动作

| 阶段 | 安全动作 |
|------|----------|
| 需求评审 | 安全工程师参与威胁建模，标注敏感数据流向 |
| 编码 | 预提交钩子扫描密钥；代码层面遵循 ABAC + 注入检测规范 |
| PR 审查 | SAST（SpotBugs/ESLint）+ SCA（OWASP/**pnpm audit**/pip-audit）+ Agent 预算静态检查 |
| 插件开发 | 沙箱**分级**加载、来源提升校验、权限声明校验、签名验证、资源配额（见 §8.5） |
| 发布前 | **红队测试**：对 Agent 做注入攻击测试，验证拦截率达标 |
| 生产运行 | 持续审计日志监控 + PII 扫描 + 定期合规检查 |

### 12.2 红队测试执行

```bash
# 攻击集基线：OWASP Top 10 LLM（提示词注入 / 越权 / 数据泄露）+ 平台自建语义变体
cd eval/redteam
agentmesh eval redteam --target https://staging.agentmesh.local \
    --dataset owasp_llm_top10.json \
    --dataset semantic_variants.json \
    --report redteam_report.html
# 要求：注入攻击拦截率 ≥ 95%，L1 层 P99 < 5ms、L2 层 P99 < 50ms
```

**门禁失败处理**：

| 结果 | 动作 |
|------|------|
| 拦截率 ≥ 95% 且延迟达标 | 放行，报告归档到审计证据包 |
| 拦截率 < 95% | **阻断发布**；CI 自动创建 **Sev-1** Issue 指派安全工程师，附失败用例明细与 Langfuse trace 链接 |
| 误杀率 > 2% | 阻断并标记需人工复核，规则 / 分类器阈值回退到上一版本 |
| 失败用例 | 自动回流到 `semantic_variants.json`，作为下一轮回归基线 |

> 被测对象为《开发文档》[§6.3 分层注入检测服务](./AgentMesh开发文档.md#63-提示词注入检测)；攻击集与用例版本纳入 Git 管理，变更需 PR 审查。

---

## 13. 附录：规范速查表

### A. 语言与工具规范

| 语言/工具 | 规范要点 |
|-----------|----------|
| Java 25 LTS | **三零硬约束**：禁用预览 / 实验 / 废弃 API（清单见《开发文档》§1.4 原则 11）。虚拟线程用于 I/O 密集任务、一任务一线程不池化；`ScopedValue`（JEP 506 final）替代 `ThreadLocal`；并发用 `CompletableFuture` + 虚拟线程池 + 协作式取消；`synchronized` 无 pinning（JEP 491）但 I/O 路径优先 `ReentrantLock` |
| TypeScript 7.0 | Go 原生编译器，命令 `tsc`（8–12× 提速；`tsgo` / `@typescript/native-preview` 预览包名禁用）+ TS 6 bridge 双线（编译器 API 型工具）；`strict: true` + `noUncheckedIndexedAccess`；用 `using` 管理资源；利用类型收窄 |
| Python 3.15 | PEP 686 默认 UTF-8 但文件 IO 仍显式 `encoding="utf-8"`；PEP 814 `frozendict` / PEP 799 Tachyon；**统一标准 import，不启用 PEP 810 `lazy import` / `-X lazy_imports`** |
| Node 26 LTS | `engines` + `engine-strict=true` + `packageManager`；镜像用 `node:26-bookworm-slim`，禁止 `:latest`；`Temporal` 替代 `Date`；禁用实验模块 `node:ffi` |
| pnpm 12 | 唯一前端包管理器；standalone script 全档 `install.sh`；`pnpm-lock.yaml` 入库，`package-lock.json` 禁止入库；`allowBuilds` 显式审批；`--prod deploy` 裁剪生产目录 |
| Gradle 9 | 用 `toolchain` 声明 JDK 25 LTS；所有编译任务设 `options.encoding = "UTF-8"`；`agentmeshPolicy` 单一约定插件（五条规则集；旧 `check*` 名仅作规则 ID 别名，§16.8） |
| Spring 官方 GA 能力（R6–R9） | 授权服务器 = Spring Security 7 内置模块；会话模型 = Spring AI Session Memory API（`SessionPort` 仅 PG 适配）；埋点 = Boot 4 OTel starter；AI 编排 = Spring AI 单一栈（零 `dev.langchain4j.*`）；模块边界 = Spring Modulith（不替代 JPMS `ModuleLayer`）；**全部当前 GA 正式列车，零预发布组件** |
| Git | 禁止直推 `main`/`develop`；提交前跑预提交钩子 |

### B. 提交类型速查

| Type | 用途 |
|------|------|
| feat | 新功能 |
| fix | 缺陷修复 |
| docs | 文档变更 |
| style | 代码格式（不影响逻辑） |
| refactor | 重构 |
| test | 测试相关 |
| chore | 构建/工具/依赖 |
| eval | AI 评估/提示词 |

### C. 常用命令速查

```bash
# 环境初始化（Dev-Local 本机运行 / 其余按部署档）
bash deploy/dev/init-dev.sh          # Arch 本机（默认开发基线，非部署）
./deploy/linux/install.sh                  # Dep-B Linux 服务器（systemd）
docker compose -f deploy/portable/compose.linux.yml up -d --wait  # Dep-C Docker
helm install agentmesh deploy/portable/charts/agentmesh             # Dep-D 云 / K8s

# 启动基础设施
# Dev-Local（本机，非部署）：bash deploy/dev/init-dev.sh   # 容器依赖拉起 + bootRun 冒烟 + probe.sh 探活
# Dep-C（CI 执行）：docker compose -f deploy/portable/compose.linux.yml up -d --wait

# 后端开发（含零预览 / 版本基线校验）
./gradlew bootRun --args='--spring.profiles.active=dev'
./gradlew agentmeshPolicy --no-daemon
./gradlew build
./gradlew integrationTest

# 前端开发（pnpm 12）
cd frontend && pnpm install --frozen-lockfile
pnpm -r dev

# Python 评估
cd eval && uv sync
pytest eval/tests -q

# 版本基线 / 三零 / 特性用满（统一入口，定义见《开发文档》§13.1 / §16.8）
./gradlew agentmeshPolicy jdeprscanAll
jdeprscan --release 25 --class-path backend/build/classes

# 插件开发（需先安装 AgentMesh CLI，见 §8.2）
agentmesh plugin init <name> --type <mcp|skill|a2a> --lang <java|wasm> --sandbox <L1|L2|L3>
agentmesh plugin dev <plugin-path>
agentmesh plugin sign <jar> --private-key <key>
agentmesh plugin publish <jar.signed> --registry <url>

# 数据库迁移
./gradlew flywayMigrate
# 默认向量后端（PG 18 扩展，安全下限 >= 0.8.7）
psql -c "CREATE EXTENSION IF NOT EXISTS vector; ALTER EXTENSION vector UPDATE;"
bash deploy/dev/assert_pgvector.sh

# 16GB 单机：内存画像 + 本地模型错峰（Dev-Local 标准步骤 0）
export JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=40 -XX:+UseZGC -Xms256m"
docker compose -f deploy/dev/compose.dev.yml stop kafka minio   # 仅做前端 / 跑 Ollama 7B Q4 前

# 五家云逐家 smoke（CI 执行，见《开发文档》§3.5 / §13.2）
for c in ack tke cce eks aks; do helm install agentmesh deploy/portable/charts/agentmesh -f deploy/portable/values-$c.yaml; done

# 三部署档制品构建（顺序：① 服务器 systemd → ② Docker → ③ 云；Dev-Local 不产制品）
./gradlew bootJar
pnpm -r build
docker buildx build --platform linux/amd64,linux/arm64 --push -t agentmesh:$(git rev-parse --short HEAD) .
docker compose -f deploy/portable/compose.linux.yml up -d --wait
helm install agentmesh deploy/portable/charts/agentmesh
kubectl rollout status deploy/agentmesh-orchestrator
cosign sign --yes agentmesh@<digest> && cosign attest --yes --predicate sbom.cdx.json --type cyclonedx agentmesh@<digest>

# 发布
./gradlew setVersion --version=1.0.1
git tag v1.0.1 && git push origin v1.0.1

# 红队测试
cd eval/redteam && agentmesh eval redteam --target <url> --dataset <file>
```

### D. 关键路径（Arch 本机运行基线 + 三部署档）

《开发文档》§1.3 / §1.3.2 的交付硬约束 C1–C7 规定：**Arch 本机 Dev-Local 仅要求「可开发 + 可运行」，非部署、非生产、不产出晋级制品**；在此之外按 **Dep-B（Linux 服务器，零 Docker）→ Dep-C（Docker）→ Dep-D（五家公有云）** 顺序强制支持三种部署目标，并尽量增强跨平台性（C6）。因此：

- 全档脚本统一 `.sh` / POSIX；复杂逻辑收敛到 Python 3.15 / Node 26 脚本，不再维护第二套 Windows 脚本；CI `verify-arch` 全程阻断、排首位
- 文件路径统一使用 `java.nio.file.Path` / `node:path`，禁止硬编码分隔符；`.gitattributes` 全量 `eol=lf`、`.sh` 可执行位；预提交钩子做大小写冲突扫描
- `pnpm` store 与源码同侧文件系统（Arch 原生 ext4 / btrfs），容器构建用 BuildKit cache mount 复用 store
- 进程管理统一 `SIGTERM` + 超时 `SIGKILL` 销毁插件进程树；**Dev-Local 依赖容器按需 `up` / `down`，不 `enable`、不开机自启、不承诺自愈**
- L3 沙箱默认用纯 JVM 的 **Endive 1.0**（解释器 SIMD + WasmGC 主机集成无 flag 生效），**Redline/Cranelift 实验编译器禁用**；避免随包分发原生 `.so`（见《开发文档》§9.5 / §16.7）
- **Spring 官方 GA 能力单一栈（R6–R9）**：授权服务器 / Session Memory API / OTel starter / Spring AI 2.1.x 单一栈 / Spring Modulith 全部为纯 JVM 侧已 GA 正式列车，不引入原生 `.so`、不新增中间件进程、不绑定 OS；Dev-Local `bootRun` / Dep-B systemd / Dep-C/D OCI 镜像四档形态与同源 ABI 断言不变；`agentmesh-policy:spring-official` + `verify-policy` 全程阻断，零预发布组件（《开发文档》§2.1 / §16.8）
- **Dev-Local 形态**：`./gradlew bootRun` + `pnpm dev` 直跑业务进程；PostgreSQL 18（含 pgvector）/ Kafka / MinIO / Redis 由 `deploy/dev/compose.dev.yml` 容器化拉起（默认 4 容器，Qdrant 仅可选性能档）；`init-dev.sh` 初始化 + `probe.sh` 探活（断言 6379 由 Redis 容器提供 + pgvector 版本）
- **Dep-B 零 Docker**：同一批组件的 Linux 原生二进制 + systemd；PG 装 pgvector 扩展、Redis 8 原生接入；验证在 CI `ubuntu-latest`
- 16GB 内存不升级（**标准流程，非可选技巧**）：`MaxRAMPercentage=40` + ZGC + `compose.dev.yml` 的 `mem_limit` + `docker compose stop` 按需停依赖 + 本地模型错峰（《开发文档》§3.2 / 本文 §3.1）
- 开发者本机只跑 Dev-Local；Dep-B/C/D 的真实验证前移 CI `ubuntu-latest` + 按量临时云资源
- 三部署档引用同一 `git-sha`、同一 §16 大版本线；载体差异经 `SharedStatePort` / `AccelerationCachePort` / `VectorStoreAdapter` / `SandboxExecutor` / S3 抽象层与 Profile 收敛；五家云差异落在 `values-{ack,tke,cce,eks,aks}.yaml`（含 pgvector / Redis·Valkey 版本天花板，逐家 smoke，《开发文档》§3.5 / §2.3 门③）；**Dev-Local 不进晋级链**

### E. 阅读顺序建议

1. 新成员：先读《应用场景》了解平台能做什么 → 再读《开发文档》理解架构 → 最后按本文档上手开发
2. 业务人员：只读《应用场景》[第 13 章低代码开发场景](./AgentMesh应用场景.md#13-低代码开发场景)
3. 开发者：以本文档为主，遇到架构问题跳转《开发文档》对应章节
4. 部署实施：按《开发文档》§1.3.2 的三档顺序读 §3.1 → §3.3 → §3.3.1 → §3.4/§3.5（五家云矩阵），每档对照《开发文档》§3.6 验证边界与同源 ABI 断言
