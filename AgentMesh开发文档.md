# AgentMesh 多智能体协同应用开发平台

## 开发文档 v1.0.0

> **文档配套关系**：本文档与《项目开发流程 v1.0.0》《应用场景 v1.0.0》构成完整体系。  
> - 架构与规范 → 本文档  
> - 开发过程与协作 → 《项目开发流程 v1.0.0》（[链接](./AgentMesh开发流程.md)）  
> - 场景与边界 → 《应用场景 v1.0.0》（[链接](./AgentMesh应用场景.md)）

## 目录

1. [项目概述](#1-项目概述)
   - [1.3.1 Arch 本机运行档与交付分层](#131-arch-本机运行档与交付分层) / [1.3.2 三部署档与分阶段强制](#132-三部署档与分阶段强制)
2. [技术架构](#2-技术架构)
   - [2.1 技术栈总览 + AI 编排主辅边界 / 实现路由](#21-技术栈总览)
   - [2.3 跨平台设计原则](#23-跨平台设计原则)
   - [2.4 网关选型：SCG 默认 + APISIX 可选边缘层](#24-网关选型scg-默认--apisix-可选边缘层) / [2.4.1 多租户策略与 GitOps](#241-多租户策略与-gitops)
   - [2.5 版本协同约束](#25-版本协同约束)
3. [部署架构](#3-部署架构)
   - [3.1 开发 / 本机运行环境（Arch Linux）](#31-开发--本机运行环境arch-linux)
   - [3.2 Arch 本机运行（容器化依赖 + JVM 直跑）](#32-arch-本机运行容器化依赖--jvm-直跑)
   - [3.3 Linux 服务器部署（Dep-B）](#33-linux-服务器部署dep-b) / [3.3.1 Docker 部署（Dep-C）](#331-docker-部署dep-c) / [3.4 云服务器部署（Dep-D）与多节点进阶](#34-云服务器部署dep-d与多节点进阶)
   - [3.5 云平台能力矩阵](#35-云平台能力矩阵) / [3.6 跨平台能力矩阵与验证边界](#36-跨平台能力矩阵与验证边界)
4. [模块设计](#4-模块设计)
   - [4.5 前端工程化](#45-前端工程化) / [4.6 Worker 侧 DSL（Kotlin 2.4）](#46-worker-侧-dslkotlin-24) / [4.7 Agent 执行治理](#47-agent-执行治理)
5. [数据层设计](#5-数据层设计)
   - [5.4 Kafka 事件主题清单](#54-kafka-事件主题清单) / [5.5 向量索引、量化与缓存边界](#55-向量索引量化与缓存边界)
6. [安全治理](#6-安全治理)
7. [可观测性](#7-可观测性)
   - [7.5 Langfuse v4 接入约束](#75-langfuse-v4-接入约束) / [7.6 OTLP 配置与 Collector 拓扑](#76-otlp-配置与-collector-拓扑)
   - [7.7 评估闭环与费用归因](#77-评估闭环与费用归因) / [7.8 部署档可观测差异](#78-部署档可观测差异)
8. [AI 工程化](#8-ai-工程化)
9. [插件扩展系统](#9-插件扩展系统)
   - [9.1 三类插件与分级隔离](#91-三类插件与分级隔离) / [9.5 L3 Wasm 运行时选型](#95-l3-wasm-运行时选型) / [9.6 配额传递链](#96-配额传递链)
10. [多租户设计](#10-多租户设计)
11. [高可用与灾备](#11-高可用与灾备)
    - [11.4 Arch 本机运行形态（非部署、非生产）与升档路径](#114-arch-本机运行形态非部署非生产与升档路径)
12. [开发规范](#12-开发规范)
13. [CI/CD 与构建](#13-cicd-与构建)
    - [13.3 Native Image 构建](#133-native-image-构建)
14. [里程碑规划](#14-里程碑规划15-周)
15. [风险与应对](#15-风险与应对) / [15.1 组件等效实现预案](#151-组件等效实现预案)
16. [版本策略与兼容基线](#16-版本策略与兼容基线)
    - [16.1 主运行时与大版本线](#161-主运行时与大版本线) / [16.2 工具链与可观测组件基线（非锁定）](#162-工具链与可观测组件基线非锁定)
    - [16.3 版本协同约束](#163-版本协同约束) / [16.4 Spring Boot 升级策略](#164-spring-boot-升级策略) / [16.5 稳定新特性利用矩阵（阻断门禁）](#165-稳定新特性利用矩阵阻断门禁) / [16.6 版本漂移与渠道治理](#166-版本漂移与渠道治理)
    - [16.7 GA 回退线与组件级 GA 校验](#167-ga-回退线与组件级-ga-校验) / [16.8 统一门禁策略（agentmesh-policy）](#168-统一门禁策略agentmesh-policy) / [16.9 建议落实对照表与落地顺序](#169-建议落实对照表与落地顺序)
17. [附录](#17-附录)
    - [17.3 文档版本矩阵](#173-文档版本矩阵) / [17.4 协议与 SDK 版本对照](#174-协议与-sdk-版本对照)

> 二级小节较多，章内导航以各章标题下的小节标题为准


---

## 1. 项目概述

### 1.1 项目定位

AgentMesh 是面向普通用户、开箱即用的**多智能体协同应用开发平台**。用户通过可视化画布编排 Agent 工作流，以插件化方式扩展 MCP 工具、Skills 与 A2A Agent 能力，无需关心底层分布式系统复杂性。

### 1.2 语言分工

| 用途                            | 语言             | 版本                               |
| ----------------------------- | -------------- | -------------------------------- |
| 后端核心 / 编排服务 / MCP Server      | **Java**       | **25 LTS**（Eclipse Temurin）      |
| 前端（可视化画布 + 管理控制台）             | **TypeScript** | **7.0 正式版**（Go 原生编译器，命令仍为 `tsc`） |
| Worker 侧 DSL / 配置类            | **Kotlin**     | **2.4**（仅 Stable 特性）            |
| AI Eval / RAGAS / 红队测试 / 评估脚本 | **Python**     | **3.15**（2026-10-09 final）       |
| Skill 深沙箱（L3）                 | **Wasm**       | Endive 1.0（原 Chicory，纯 JVM Wasm 运行时） |

> **原则 1**：Python 不进入后端主服务，仅作为评估子系统独立部署，避免 C 扩展兼容问题影响主链路。
>
> **原则 2**：Wasm 是 Skill 的**执行形态之一**，不是默认唯一形态。Skill 默认走 L1/L2 隔离（见 [§9.1](#91-三类插件与分级隔离)），Phase 8 插件市场开放后，第三方 / 社区不可信 Skill 强制走 L3 深沙箱。
>
> **原则 3**：L3 运行时选用 **Endive 1.0**（Bytecode Alliance 托管，原 Chicory）——纯 Java、零原生依赖，已 GA 的稳定能力为**解释器执行 + 解释器 SIMD + WasmGC 主机集成**（`applyWithRefs` / `CallResult` / `WasmStruct.builder()`）；Java 25 的 Panama FFM 为平台 final API，但 **Endive 的 Redline/Cranelift 原生编译器仍处于实验 / 未 GA 阶段，明确禁用**，L3 性能预算按纯 JVM 解释器实测设定，不作「接近原生」承诺。相比需分发原生 `.so` 的 Wasmtime Java 绑定，它更契合「Arch 本机运行 + 三部署档」，规避 glibc / musl 与 `.so` 绑定差异（C6，见 §2.3）。Redline 转正后须经 §16.6 `version-drift` 与 §16.7 组件级 GA 复核，重新过三零门禁方可启用。
>
> **原则 4**：Node.js 26 LTS（2026-10-28 起 Active LTS）仅为**前端构建运行时**（Next.js / Vite / Vitest），与后端 Skill 沙箱（Endive / Wasm）无任何关联；跟随该大版本最新补丁，与后端主版本线互不影响。
>
> **原则 5（三零硬约束）**：全项目不得启用任何 **preview / experimental / incubating / `@Beta` / deprecated / 已移除** 状态的 API、编译器 flag **或组件发布列车**。禁用清单见 §1.4 原则 11 与 §16.5 末尾核对段：除 `StructuredTaskScope`（JEP 505 预览）、JEP 502/507/508、`--enable-preview`、`-X lazy_imports`、`node:ffi`、`--experimental-transform-types`、Vite 实验模式、Spring AOT / GraalVM Native Image、非 GA 发布列车外，**`ChatMemory` / `JdbcChatMemoryRepository` / `MessageChatMemoryAdvisor` / `DEFAULT_CONVERSATION_ID`、`spring.ai.*.chat.options.model`、`toolNames` / 按 Bean 名解析工具、Jackson 2、`middleware.ts` / `experimental.ppr` 等废弃或已移除项一律禁用**（见 §1.4 原则 11、§12.1、§13.3、§16.5）。**本轮新增禁用**：`tsgo` / `@typescript/native-preview`（TS 7 预览期包名）、Endive Redline/Cranelift（实验）、Kotlin 2.4 的 Experimental 特性清单、Next.js 16 的 `experimental.agentUpgrade` / `agentFeedback` / Build Adapters API（alpha）、Valkey 9.2 RC、`ScopedValue.runWhere/callWhere/getWhere`（Java 25 已移除）。**WASI Preview 1 是 WASI 规范名称（`wasip1`，已稳定），不属于预览 API，不违反本约束。** 本约束同时覆盖**组件级**：任何**未 GA 的独立项目 / 模块 / 发布列车**（含 Spring AI Agent / GraphAgent 一类预发布编排组件）不进入技术栈、不进入 §16.5 矩阵、不列入 §14 里程碑采用项；`agentmesh-policy:baseline` 命中 RC / Milestone / SNAPSHOT 或预发布模块坐标即失败。自研 StateGraph 维持不动，不引入任何未 GA 编排组件（替换边界见 §2.1）。

### 1.3 平台部署策略

> **基线口径**：**Arch Linux 为默认开发机**，本机只要求「可开发 + 可运行」——编码、调试、构建、单元 / 集成测试与本地冒烟都在这台机器完成，**不作为部署档、不产出晋级制品、非生产、不要求重启自愈**。在此之外，项目按 **Dep-B → Dep-C → Dep-D** 顺序强制支持 Linux 服务器、Docker、五家公有云三种部署目标。本机运行档与三部署档不是优先级取舍，而是一条必须走完的交付链。

> **交付硬约束（C1–C7；三份文档共享口径）**
>
> **C1 开发基线**：Arch Linux 为默认开发机；编码、调试、构建、单元 / 集成测试、本机运行全部在此完成。不追求 Windows 平台；本机安装 Docker（Arch `extra` 源原生提供）仅用于按需拉起依赖。
> **C2 Dev-Local 本机运行**：`./gradlew bootRun` + `pnpm dev` 直跑业务进程；PostgreSQL 18（含 pgvector）/ Kafka / MinIO / Redis 由 `deploy/dev/compose.dev.yml` 一键拉起（Qdrant 仅作可选性能档 profile），或 systemd **用户单元**临时起、不 `enable`、不 `enable-linger`；**非部署、非生产、不要求常驻服务化、不要求开机自愈、不产出晋级制品**；16GB 单机的 `MaxRAMPercentage=40` + ZGC、依赖容器 `mem_limit`、本地模型错峰为**标准流程**（§3.2）。
> **C3 Dep-B Linux 服务器部署**：Ubuntu LTS 等发行版原生服务 + systemd 单元，**零 Docker**；CI `ubuntu-latest` 原生环境验证。
> **C4 Dep-C Docker 部署**：OCI 多架构镜像 + `compose.linux.yml` 全栈拉起，CI 构建并冒烟；APISIX + etcd 为**可选边缘 profile**。
> **C5 Dep-D 云服务器部署**：阿里云 ACK / 腾讯云 TKE / 华为云 CCE / AWS EKS / Azure AKS 托管 K8s + Helm / Kustomize / ArgoCD + 云托管组件，GA 前完成端到端验证。
> **C6 跨平台性最大化**：代码层零平台依赖（NIO Path、UTF-8、无硬编码路径）；同一 `git-sha` 产出三档制品；LF、大小写、文件权限、路径四类 hygiene 全量纳管；载体差异收敛到 Profile 与四层抽象，不落到业务代码；**三道可断言的门**：同源产物硬断言（SBOM + cosign + ABI/配置 key 集合比对）、hygiene 自动化（预提交 + CI 双执行）、五家云逐家 overlay + 逐家 smoke（§2.3 / §3.6 / §13.2）。
> **C7 开发 / 交付顺序**：`Dev-Local 本机运行（全程前置）→ Dep-B → Dep-C → Dep-D`，逐档解锁、逐档转阻断，前一档验收通过才进入下一档。

| 维度 | 策略 |
|------|------|
| **开发基线** | **Arch Linux 本机**：编码、调试、构建、单元测试、集成测试、本机运行，全部在此完成；不追求 Windows 平台 |
| **本机运行档** | **Dev-Local（非部署档）**：`bootRun` + `pnpm dev` 直跑；重状态依赖由 `deploy/dev/compose.dev.yml` 容器化按需拉起，`down` 即停；**仅开发 / 运行、非生产**（C2） |
| **部署档 ①（强制支持）** | **Dep-B Linux 服务器部署**：原生进程 + systemd 单元，**零 Docker**；CI `ubuntu-latest` 原生环境验证（C3） |
| **部署档 ②（强制支持）** | **Dep-C Docker 部署**：OCI 多架构镜像 + `compose.linux.yml` 全栈拉起，CI 构建并冒烟；APISIX + etcd 可选启用 |
| **部署档 ③（强制支持）** | **Dep-D 云服务器部署**：ACK / TKE / CCE / EKS / AKS + Helm / Kustomize / ArgoCD + 云托管组件替换，GA 前完成端到端验证 |
| **交付顺序** | **本机运行（全程前置）→ Dep-B → Dep-C → Dep-D**，按里程碑逐档解锁，前一档验收通过才进入下一档开发（见 [§14](#14-里程碑规划15-周)） |
| **跨平台保证** | 代码层零平台依赖（NIO Path、UTF-8、无硬编路径）；同一 `git-sha` 产出三档制品；LF、大小写、权限、路径四类 hygiene 全量纳管；载体差异收敛到 Profile + 四层抽象（C6，见 [§2.3](#23-跨平台设计原则)） |
| **构建产物** | 主产物 `orchestrator.jar`（三档同源）+ Dep-B 的 systemd 单元包 + Dep-C/D 的 OCI 镜像（携带同一份 jar）；**GraalVM Native Image 明确禁用**（见 §13.3），不产出 `.exe` / native 二进制；**Dev-Local 不产出晋级制品、不进 `develop → staging → prod` 链** |

> **口径说明**：本机用 Docker 起 PG 18（含 pgvector）/ Kafka / MinIO / Redis 是**运行辅助**，不是部署档；Dep-B 服务器档仍保持零 Docker，两者不冲突。**共享状态全档统一 Redis 8；Dep-D 按 §3.5 逐家 overlay 映射**（AWS/GCP 走 Valkey 9.1、Azure 走 Azure Managed Redis 独立版本线、国内三家走各自云 Redis，云托管引擎版本天花板逐家登记）：R1 重构后 `SharedStatePort` 只有 `RedisCache` 一个实现，`AccelerationCachePort` 仅承载可选查询 / 语义加速（默认 NoOp 穿透），不再维护 Caffeine 实现；会话模型由 **Spring AI 2.1.x 当前 GA 的 Session Memory API（Session API，`SessionAdvisors.session()`）** 承接，自建 `SessionPort` 仅作 PG 持久化适配层（`JdbcSessionRepository` + PostgreSQL dialect，不自造会话模型、不碰自 2.1.0 起废弃的 `ChatMemory` 全家桶），落 PostgreSQL，幂等仍靠 PG 唯一约束。Arch 官方源里 `redis` 已被 Valkey 取代、Kafka / MinIO 无官方包，故本机重状态依赖统一走容器；**默认向量检索落在 PG 的 pgvector 扩展，本机不再常驻 Qdrant 容器**，少一个中间件即少一份跨平台适配面；Docker 在 Arch 由 `extra` 源原生提供，无需 Docker Desktop / WSL2。

### 1.3.1 Arch 本机运行档与交付分层

> **Arch 本机是默认开发 + 运行基线，不是部署档**；其余三档是在它之外**强制支持**的部署目标。本机只负责「跑得起来、能调试」，部署交给服务器 / Docker / 云。

| 档位 | 场景 | 形态 | 强制级别 | 是否部署 / 生产 | 依据章节 |
|:---:|------|------|----------|:---:|----------|
| **Dev-Local** | 开发 / 本机运行 / 本地冒烟 | `bootRun` + `pnpm dev`；依赖由 `compose.dev.yml` 拉起，或 systemd 用户单元临时起（不 `enable`） | 🔵 开发基线 | ❌ / ❌ | [§3.1](#31-开发--本机运行环境arch-linux)、[§3.2](#32-arch-本机运行容器化依赖--jvm-直跑) |
| **Dep-B** | Linux 服务器 | 原生进程 + systemd 单元，**零 Docker** | 🟡 部署目标强制支持 | ✅ / 可 | [§3.3](#33-linux-服务器部署dep-b) |
| **Dep-C** | Docker / OCI | Linux Docker Host + `compose.linux.yml` / 多架构镜像 | 🟡 部署目标强制支持 | ✅ / 可 | [§3.3.1](#331-docker-部署dep-c) |
| **Dep-D** | 五家公有云 / 混合云 | 托管 K8s + Helm / Kustomize / ArgoCD + 云托管组件 | 🟡 部署目标强制支持 | ✅ / 可 | [§3.4](#34-云服务器部署dep-d与多节点进阶)、[§3.5](#35-云平台能力矩阵) |
| 生产升档 | 多实例 HA（强制） | **不在本机档内升**：按 C7 顺序走 Dep-B → Dep-C → Dep-D | 🔴 生产强制 | ✅ | [§11.4](#114-arch-本机运行形态非部署非生产与升档路径) |

**Dev-Local 落地项**：`deploy/dev/compose.dev.yml` 纳入 Git；`init-dev.sh` 校验 JDK / Node / pnpm / Python **主版本 ≥ 兼容下限** + 拉起依赖 + `pnpm install --frozen-lockfile` + `uv sync` + `flywayMigrate`；`probe.sh` 用 `ss -lntp` + `curl /actuator/health` 探活，**断言 6379 由本机 Redis 容器提供**；JVM 用 `MaxRAMPercentage=40` + ZGC，按需 `docker compose stop` 控制内存；L3 沙箱用纯 JVM 的 Endive，避免分发原生 `.so`。**不要求** `enable` 服务、开机自启、崩溃自愈、每日备份 SLO。

> **平台核实要点**：① Arch 是滚动发行版，与「锁精确补丁号」天然冲突，故采用**跟随最新 GA / LTS 大版本**策略（§16）；本机 Temurin 25 LTS 经 AUR `jdk25-temurin` + `archlinux-java status` 安装，随 `paru -Syu` 滚动到 Adoptium 最新补丁，服务器 / 容器 / 云分别走 Adoptium 官方源与官方镜像；② Qdrant / Kafka / MinIO 在 Arch 无官方包，本机用版本化容器镜像拉起；③ 网关采用纯 Java 的 Spring Cloud Gateway 后本机零 etcd 依赖，**APISIX + etcd 仅作为 Dep-C/D 可选边缘 profile**；④ 本机单节点运行档不承诺多节点 HA、不承担生产流量（见 [§11.4](#114-arch-本机运行形态非部署非生产与升档路径)）。

### 1.3.2 三部署档与分阶段强制

**档位编号**：`Dev-Local`（本机运行档，非部署）/ `Dep-B` / `Dep-C` / `Dep-D`（三部署档），与 `Pri-*`（业务优先级）、`Ph*`（里程碑 Phase）、`Sev-*`（缺陷等级）并列，互不混用；编号图例见《应用场景》§2 与《开发流程》§11.1。

```dotenv
# deploy/profile.env —— 本机运行档单列，不进交付档列表
AGENTMESH_DEV_HOST=ArchLinux                # 参考标识，非门禁项
AGENTMESH_DEPLOY_PROFILE=Dep-B,Dep-C,Dep-D  # 三档全部启用，顺序即交付顺序
```

| 阶段 | 档位 | 主要工作 | 验证载体 | 门禁生效点 |
|:---:|:---:|------|----------|-----------|
| 前置 | **Dev-Local** | 本机开发 + 运行；编排服务、画布、MCP、多租户、安全治理 | Arch 本机 + CI `verify-arch`（Arch runner / `archlinux:base-devel` 容器） | 全程阻断 |
| ① | **Dep-B** | Linux 服务器适配：systemd、路径权限、优雅停机、同一 JVM jar 同源校验、Redis 8 原生接入 | CI `ubuntu-latest` 原生 systemd（**无 Docker**）+ 按量云资源 | Phase 4 起阻断 |
| ② | **Dep-C** | 容器化：多阶段 Dockerfile、exec ENTRYPOINT、buildx 多架构、compose.linux.yml、镜像签名（可选 APISIX + etcd profile） | CI Docker Build + `docker compose up --wait` | Phase 6 起阻断 |
| ③ | **Dep-D** | 云：ACK / TKE / CCE / EKS / AKS + Helm / Kustomize / ArgoCD、云托管组件替换、KEDA、External Secrets、GitOps | CI kind/k3d + 按量临时云资源 | Phase 9 / GA 门禁阻断 |

**三条不变式**：

1. **本机运行档不进交付链**：`Dev-Local` 只承担可运行冒烟，不产出晋级制品、不设部署档验收门禁；`DEPLOY_PROFILE` 必须为 `Dep-B,Dep-C,Dep-D` 三档齐全且顺序固定。
2. **主产物不被替换**：`orchestrator.jar` 是三档同源主产物；OCI 镜像携带**同一 `git-sha` 构建的同一份 jar**，靠 SBOM + Ed25519 / cosign 签名核验同源；Dep-B 附 systemd 单元包。**Dev-Local 无主产物、不进 prod 晋级链**（C2 非部署）。
3. **顺序是里程碑，不是每次 PR 的串行等待**：逐档解锁、逐档转阻断；`verify-arch` 全程阻断合并与打 tag，`verify-linux/docker/cloud` 按上表分阶段转阻断，GA 前三档必须全绿。

**单机验证策略**：本机**只承担 Dev-Local 运行**；Dep-B（Linux 原生）、Dep-C（Docker）、Dep-D（云）的验证**全部前移 CI `ubuntu-latest` + 按量临时云资源**；文档不要求开发者本机常驻云集群或第二台物理机，也不要求本机把依赖服务化常驻。

**`agentmesh-policy:baseline` 校验口径（新版）**：`DEPLOY_PROFILE` 三档齐全且顺序固定、三档 manifest 引用制品 `git-sha` 一致（不一致即失败）、**组件为官方 GA / LTS 正式列车（RC / Milestone / SNAPSHOT 命中即失败）**、**主版本 ≥ §16 兼容下限**、**零预览**、**镜像 tag 非 `latest`**、**网关依赖的 Spring Cloud 列车必须为 GA 正式版**；`etcd` / `apisix` 仅允许出现在 Dep-C/D 的可选 profile 中。不再逐项比对精确补丁号、不再校验 `DEV_PROFILE` 硬编码、不再断言「6379 端口无监听」（改为断言 6379 由 Redis 容器提供）。

### 1.4 设计原则

1. **Java 25 LTS 主线（零预览）** — 虚拟线程（final）、ZGC、`ScopedValue`（JEP 506 final）、`CompletableFuture` + `Executors.newVirtualThreadPerTaskExecutor()` 协作式取消；不使用任何预览 / 实验 API
2. **插件即能力** — MCP Server / Skill / A2A Agent 三类插件，按 L1/L2/L3 分级隔离（见 [§9.1](#91-三类插件与分级隔离)）
3. **可视化编排** — React Flow 画布，拖拽式工作流设计
4. **AI 工程化闭环** — LLM Eval 流水线 + 提示词 GitOps 版本化 + 自进化反馈环
5. **安全纵深防御** — ABAC 策略 + 提示词注入检测 + Skill 数字签名 + 沙箱
6. **可观测优先** — OpenTelemetry + Langfuse LLM Trace + SLO 错误预算
7. **Arch 本机开发 + 运行基线** — Arch Linux 承载编码、调试、构建、测试与本机运行，**本机不承载部署、非生产**；在此之外按 `Dev-Local（前置）→ Dep-B → Dep-C → Dep-D` 顺序强制支持服务器 / Docker / 五家云部署；附加档不削弱主路径；**Dev-Local = C2 JVM 直跑 + 容器化依赖、非部署非生产，顺序 = C7**
8. **多租户原生** — 从数据层到插件层均按租户隔离（见[第 10 章](#10-多租户设计)）
9. **跨平台尽量增强** — 代码层零平台依赖、统一 glibc 基线（禁 musl/Alpine）、UTC + `Temporal`（TC39 Stage 4 / ES2026）、配置语义与载体解耦、同一 `git-sha` 的 ABI + 配置 key 集合一致性**硬断言**、四类 hygiene 纳管、五家云逐家 overlay、多平台验证前移 CI；**四层抽象（AgentRuntime / SharedStatePort / VectorStoreAdapter / SandboxExecutor）与 Profile 驱动把载体差异挡在业务代码之外（C6）**；三道门见 §2.3 / §3.6 / §13.2
10. **三档顺序交付** — 前一档验收通过才进入下一档开发，顺序写进 §14 里程碑与《开发流程》§10 验收表
11. **零预览 / 零实验 / 零废弃（三零硬约束）** — 全项目（Java / TypeScript / Kotlin / Python / Node / Spring Boot / Spring AI / Next.js / GraalVM / Vite / pnpm / Endive）不得启用 preview、experimental、incubating、`@Beta`、**deprecated / 已移除** 状态的 API 或 flag，且**不得引入未 GA 的组件 / 模块 / 发布列车**。禁用项：① 预览 / 实验：`--enable-preview`、`--experimental-*`、`--experimental-transform-types`（Node 26 已移除）、`-X lazy_imports`、`node:ffi`、Vite Full Bundle / Bundled Dev Mode、Spring AOT / GraalVM Native Image、`StructuredTaskScope`（JEP 505）、JEP 502/507/508、`tsgo` / `@typescript/native-preview`、Endive Redline/Cranelift、Kotlin 2.4 Experimental 清单、Next 16 `experimental.agentUpgrade` / `agentFeedback` / Build Adapters API（alpha）、非 GA 发布列车；② 废弃 / 已移除：`ChatMemory` / `JdbcChatMemoryRepository` / `MessageChatMemoryAdvisor` / `PromptChatMemoryAdvisor` / `DEFAULT_CONVERSATION_ID`、`spring.ai.*.chat.options.model`、`toolNames` / 按 Bean 名解析工具、Jackson 2、`middleware.ts` / `experimental.ppr`、`ScopedValue.runWhere/callWhere/getWhere`、`ZooKeeper` / `RocksDB`（已清理）。只采用各栈当前 GA / LTS 的 final 稳定特性（已核实清单见 §16.7）；由 **`agentmesh-policy` 的 `no-preview` / `no-deprecated` / `baseline` 规则集**拦截（源码 / 构建配置 / workflow / Dockerfile / `deploy/**`，不扫 `docs/**`；见《开发流程》§4.3 / §6.3 / §16.8）
12. **版本最新且用满稳定特性（阻断门禁）** — 所有组件跟随各项目**当前最新正式版 / LTS 大版本**，由 §16.6 的 `version-drift` CI job + 官方渠道 + 安全下限保证；每个 GA / LTS 的稳定新特性必须在 [§16.5](#165-稳定新特性利用矩阵阻断门禁) 逐项列明「利用方式 + CI 断言 + 验收用例」，经 **`agentmesh-policy:feature-adoption` 阻断验收**——**声明了却在源码 / 配置 / CI 断言里找不到「已启用」证据即失败**；新增组件（Spring Cloud Gateway / pgvector 默认后端 / APISIX 可选边缘层 / Redis 全档 / `SessionPort` / `SharedStatePort` / `compose.dev.yml` / Spring Security 7 内置授权服务器模块 / Spring AI Session API / Spring Boot OTel starter / Spring Modulith / Spring AI 单一栈）同样纳入矩阵。**三零禁令不放宽**：矩阵每一条都必须是 final / 稳定特性，且零预发布组件
13. **单一门禁、多处复用（§16.8）** — 五个历史 `check*` 与三个 `verify-*` job 收敛为**一个 `agentmesh-policy` Gradle 约定插件 + 一份 OPA/Rego 策略包**；旧名仅作规则 ID 别名保留，预提交钩子、PR 门禁、发布前校验调用同一入口，避免规则漂移与门禁数量反噬交付速度
14. **GA 回退线（§16.7）** — 每个激进选型必须登记「当前 GA 目标线 + 前一稳定 LTS/GA 回退线 + 判定依据」；目标大版本未 GA 时默认走回退线，由 `version-drift` 在 GA 后自动开升级 PR。任何组件级 GA 判定失败即阻断，不引入预览列车、不以「文档写了 GA」代替官方 release feed

---

## 2. 技术架构

### 2.1 技术栈总览

> 版本口径见[第 16 章版本策略与兼容基线](#16-版本策略与兼容基线)：**跟随各项目最新正式版 / LTS 大版本，不锁精确补丁号**；下表只列大版本线与官方渠道，可复现性由 lock 文件与发布期镜像 digest 保证。**已核实的当前 GA 列车（2026-12-07 官方 release feed）**：Spring Boot 4.2.0 / Spring Cloud 2026.0.0「Paddington」/ Spring AI 2.1.0 / Spring Security 7.x / Java 25 LTS / Node 26 LTS / TS 7.0 / Next.js 16 / Kotlin 2.4 / Python 3.15 / PostgreSQL 18 + pgvector 0.8.7 / Redis 8.10 / Valkey 9.1 / Endive 1.0；逐项回退线见 [§16.7](#167-ga-回退线与组件级-ga-校验)。

| 分层        | 技术选型（主流现代化）                                                                                                                                                             | Dev-Local（Arch 本机运行）                                                           | Dep-B 服务器             | Dep-C Docker             | Dep-D 云                                |
| --------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------ | --------------------- | ------------------------ | -------------------------------------- |
| JDK       | **Eclipse Temurin 25 LTS（全档统一）**；删 Microsoft Build 分支                                                                                                                   | **AUR `paru -S jdk25-temurin` + `archlinux-java status`，随 `paru -Syu` 跟随最新补丁** | Adoptium 官方 APT/YUM 源 | `eclipse-temurin:25-jdk` | 同官方镜像 / 云厂商 Temurin·Corretto 25 基础镜像   |
| 后端框架      | Spring Boot 4.2.x（当前 GA BOM，随 Boot BOM 同批升级）                                                                                                                            | `./gradlew bootRun`                                                            | 同 jar                 | 同 jar                    | 同 jar                                  |
| Web 框架    | Spring Framework 7（随 Boot BOM）                                                                                                                                          | 内嵌 Tomcat                                                                      | 同                     | 同                        | 同                                      |
| AI 编排     | **Spring AI 2.1.x（唯一 AI 编排栈，当前 GA；Session API 为推荐会话模型）**；R6 收敛后删除 LangChain4j 辅助实现，`AgentRuntime` 仅作隔离边界、单一 `SpringAiRuntime` 实现                                        | 纯 Java                                                                         | 同                     | 同                        | 同                                      |
| 前端语言      | TypeScript 7.0（Go 原生编译器，**命令仍为 `tsc`**；`tsgo` / `@typescript/native-preview` 为预览期包名，禁用）                                                                                 | `pnpm dev`                                                                     | 静态产物                  | 镜像                       | 静态托管                                   |
| 前端运行时     | **Node.js 26 LTS**（仅前端构建运行时）                                                                                                                                            | `pnpm` / `nvm` 跟随最新                                                            | 同                     | `node:26-bookworm-slim`  | 同                                      |
| 前端框架      | Next.js 16 + React 19（**React Compiler 为稳定配置 `reactCompiler: true`，Next 16 默认关闭、须显式启用**；Cache Components 用稳定开关 `cacheComponents: true`）                                 | 浏览器运行                                                                          | 同                     | 同                        | 同                                      |
| 可视化画布     | @xyflow/react (React Flow)                                                                                                                                              | 浏览器运行                                                                          | 同                     | 同                        | 同                                      |
| 状态管理      | Zustand（**仅 UI 状态**）+ TanStack Query（服务端状态 / 缓存 / 重试）                                                                                                                   | 见 §4.5                                                                         | 同                     | 同                        | 同                                      |
| 样式        | Tailwind CSS                                                                                                                                                            | —                                                                              | —                     | —                        | —                                      |
| 关系数据库     | PostgreSQL 18 + **pgvector 0.8.7**                                                                                                                                      | 容器（含扩展）                                                                        | 原生 + systemd          | 镜像                       | 云托管 PG（逐家 overlay 确认扩展版本）              |
| 向量检索      | **pgvector（PostgreSQL 18 扩展，默认主库）**（`VectorStoreAdapter`；Qdrant 性能档 / Milvus 超大规模档可选）                                                                                   | PG 容器内，无独立向量库进程                                                                | PG 原生扩展               | PG 镜像                    | 云托管 PG + pgvector；低于版本天花板时切 Qdrant 性能档 |
| 共享状态 / 缓存 | **全档统一 Redis 8**；Dep-D 按 §3.5 逐家 overlay 映射（Valkey 9.1 / Azure Managed Redis / 国内云 Redis）；`SharedStatePort` 单一 `RedisCache` 实现，`AccelerationCachePort` 可选加速（默认 NoOp 穿透） | 容器                                                                             | systemd 原生            | 镜像                       | 云托管 Redis / Valkey                     |
| 消息队列      | Apache Kafka 4.x（KRaft 模式）                                                                                                                                              | 容器                                                                             | 原生 `.sh`              | 镜像                       | 云 Kafka                                |
| 对象存储      | MinIO（S3 兼容 API，经 S3 抽象层）                                                                                                                                               | 容器                                                                             | 原生二进制                 | 镜像                       | OSS / COS / OBS / S3 / Blob            |
| API 网关    | **Spring Cloud Gateway（Spring Cloud 2026.0.x GA 列车）默认**；**APISIX 3.x + etcd 为 Dep-C/D 可选边缘层**                                                                           | `bootRun`                                                                      | 同 jar                 | SCG 镜像（+可选 APISIX+etcd）  | SCG + 云 Ingress / API 网关               |
| Skill 深沙箱 | Wasm（Endive 1.0 纯 JVM 运行时，Phase 8 起；**Redline/Cranelift 实验编译器禁用**）                                                                                                      | 跨发行版 / 容器一致，无原生 `.so` 依赖                                                       | 同                     | 同                        | 同                                      |
| AI 评估     | Python 3.15 + RAGAS + pytest，uv 管理                                                                                                                                      | `uv sync`                                                                      | ✅                     | 镜像                       | ✅                                      |
| 构建（后端）    | Gradle 9（Kotlin DSL）+ wrapper                                                                                                                                           | `./gradlew`                                                                    | ✅                     | 多阶段                      | ✅                                      |
| 构建（前端）    | Vite 8（Rolldown + Oxc）                                                                                                                                                  | 要求 Node ≥ 20.19 / 22.12                                                        | 同                     | 同                        | 同                                      |
| 包管理器（前端）  | **pnpm 12 大版本线**（standalone script + `packageManager` 记大版本）                                                                                                             | `pnpm install --frozen-lockfile`                                               | 同                     | 同                        | 同                                      |
| Agent 治理  | `AgentBudget` + 模型路由器 + 语义缓存（**可选加速层**）+ 取消传播 / **PG 唯一约束幂等**                                                                                                           | 纯 Java，见 §4.7                                                                  | 同                     | 同                        | 同                                      |
| 可观测       | **Spring Boot 4 `spring-boot-starter-opentelemetry`（GA）统一埋点出口** + OpenTelemetry + Langfuse v4（LLM Trace 后端保留）                                                           | 容器起 Collector                                                                  | 同                     | 同                        | 同                                      |
| 容器编排      | Docker Compose / Kubernetes（**仅 Dep-C / Dep-D**；Dev-Local 容器仅用于起依赖）                                                                                                     | `compose.dev.yml`                                                              | 零 Docker              | compose.linux.yml        | Helm / ArgoCD                          |

> **前端包管理器（pnpm 12 定案）**：双包 monorepo（`web-console` / `flow-canvas`）用 `pnpm-workspace.yaml` + `workspace:*` 管理；`package.json` 声明 `"packageManager": "pnpm@12"`（**记大版本线，不钉补丁号**，实际解析版本以 `pnpm-lock.yaml` 为准），全档用 `install.sh` 的 standalone script 安装，**不用 Corepack、不用全局包管理器安装**。`pnpm-workspace.yaml` 必须显式声明 `allowBuilds`（pnpm 12 `strictDepBuilds` 默认开启）。生产目录经 `pnpm --filter <app> --prod deploy <dir>` 剔除 devDependencies，见《开发流程》§9.4。
>
> **状态分层**：Zustand 只管 `workflowSlice / canvasSlice / runtimeSlice` 三类 UI 状态；列表 / 详情 / 模板等服务端状态交给 TanStack Query，禁止把服务端数据塞进 Zustand。

#### 四层抽象清单（跨平台最大化的代码契约，C6）

| 抽象 | 实现 / 档位 | 作用 |
|------|------------|------|
| `AgentRuntime` | **`SpringAiRuntime`（唯一实现，R6 收敛）** | 业务代码只依赖此接口；禁止 import `dev.langchain4j.*`，单一 Spring AI 栈 |
| **`SharedStatePort`** | **`RedisCache`（全档唯一实现，RESP 客户端；Dep-D 云档按 §3.5 overlay 换连接串，不绑定品牌）** | 共享会话 / 分布式锁 / 跨实例限流 / 语义缓存，业务**不绑定 Redis 品牌、不依赖具体载体** |
| **`AccelerationCachePort`** | `NoOpAcceleration`（默认穿透）/ `RedisAcceleration`（显式启用） | 仅查询 / 语义缓存加速，默认关闭、不承担状态正确性；不再维护 Caffeine 实现（R1） |
| `VectorStoreAdapter` | **pgvector（默认）/ Qdrant（性能档）/ Milvus（超大规模档）** | 向量后端可插拔；默认档复用已在栈内的 PG，少一个中间件 |
| `SandboxExecutor` | L1 进程内 / L2 ModuleLayer / L3 Endive Wasm（纯 JVM） | 插件隔离无平台原生依赖 |

> **会话模型统一由 Spring AI 2.1.x 当前 GA 的 Session Memory API（Session API，`SessionAdvisors.session()` / `SessionRecallTools.SESSION_ID_CONTEXT_KEY`）承接，自建 `SessionPort` 仅作 PG 持久化适配层（`JdbcSessionRepository` + PostgreSQL dialect）+ 租户级作用域绑定**（R2 / R6），不由缓存层承担；`ChatMemory` 及其 advisors / repositories 自 2.1.0 起废弃、3.0.0 移除，一律禁用。幂等靠 PG 唯一约束 `INSERT ... ON CONFLICT`，不靠 Redis SETNX。`AccelerationCachePort` 只承载可选查询 / 语义加速，默认 NoOp 穿透、不承担状态正确性；`SemanticCacheScopeResolver` 强制语义缓存按租户 scope 隔离，防止跨租户串数据。
>
> **职责边界（落实建议）**：Spring Modulith **只用于编排服务内部业务模块边界的结构校验 / 依赖红线 / 模块级集成测试**，插件运行时隔离仍由 JPMS `ModuleLayer` + `SandboxExecutor` 承担，二者互不替代（§4.1 / §9.1 / R9）。Spring AI 保持唯一编排栈，Python 评估子系统独立部署、不进主链路；`SharedStatePort` 单一实现，会话走 Spring AI Session API、自建 `SessionPort` 仅做 PG 持久化适配。以上三条由 `agentmesh-policy:spring-official` 与 `agentmesh-policy:feature-adoption` 静态断言。
>
> **S3 抽象层**：插件包 / 附件 / trace 统一走 MinIO SDK 的 S3 API，云档换 endpoint 即切云厂商对象存储，业务零改动。

#### AI 编排单一栈（R6 收敛，禁止双栈）

> **替换结论**：LangChain4j 辅助栈**收敛到 Spring AI 2.1.x 单一栈**（R6，大型重构，排期 §14）。Spring AI 2.1.x 当前 GA 已覆盖多模型、`RetrievalAugmentationAdvisor`（RAG）、MCP Client/Server、Evaluator API、`SafeGuardAdvisor` / PII Advisor、结构化输出与 Observation 全链路；双栈维护成本与三零门禁扫描面同步下降。`AgentRuntime` 抽象保留为隔离边界，实现收敛为唯一 `SpringAiRuntime`。

| 框架 | 定位 | 允许的使用范围 |
|------|------|---------------|
| **Spring AI 2.1.x（当前 GA）** | **唯一编排栈** | ChatClient + Advisor 链、显式 `ToolCallback` Bean + `ToolCallingAdvisor`、**Session Memory API（Session API）**、`RetrievalAugmentationAdvisor`、MCP 客户端（Streamable HTTP）、Evaluator API、`SafeGuardAdvisor` / PII Advisor、Micrometer / OTel 观测、`PromptTemplate` |
| LangChain4j | **已移除（R6）** | 决策级联 / 置信度路由、本地 Ollama 推理、文档加载器等原辅助用法，全部改由 Spring AI 原生能力承接；源码 / 构建配置 / lock 文件零 `dev.langchain4j.*` 残留 |

```java
/** 统一抽象：业务代码只依赖此接口，不直接 import 任何非 Spring AI 编排框架 */
public interface AgentRuntime {
    CompletionResult complete(Prompt prompt, List<Tool> tools);
    Flux<TokenEvent> stream(Prompt prompt, List<Tool> tools);
}

@Component
@Primary
class SpringAiRuntime implements AgentRuntime { /* 唯一实现，默认注入 */ }
```

**硬性约束**：同一个 Agent 节点内不得出现第二套编排框架；提示词模板统一用 Spring AI `PromptTemplate`；Langfuse Trace 统一走 **Spring AI Observation + Spring Boot 4 `spring-boot-starter-opentelemetry`** 导出，零旁路埋点；`checkSpringOfficialAdoption` 静态扫描命中 `dev.langchain4j.*` import / 依赖坐标即拒绝合并。

#### AI 编排实现路由（单一栈，R6 后）

| 场景 | 实现 | 注入方式 |
|------|------|----------|
| 全部节点：LLM / RAG / 工具调用 / Session 会话 / MCP 客户端 / 观测埋点 / 提示词模板 | `SpringAiRuntime` | `@Primary`，业务代码零配置 |
| 决策类节点（工单分类、是否转人工、置信度级联） | `SpringAiRuntime` + Spring AI Advisor 链 / 结构化输出 / Evaluator API | 同一 ChatClient 实例，按节点配置切 Advisor |
| 本地推理（Ollama / Llama3.java） | `SpringAiRuntime` + Spring AI Ollama provider（当前 GA） | 模型资源由 `application-*.yml` 声明 |
| 文档加载 / 模型 provider | `SpringAiRuntime` + Spring AI 当前 GA 的 RAG / `RetrievalAugmentationAdvisor` | 同一栈，不新增框架 |

> 单一栈后 PR 模板删除「为何不用 Spring AI」一栏；`checkSpringOfficialAdoption` 静态扫描禁止 `dev.langchain4j.*` import 与依赖坐标，禁止同一 `@NodeConfig` 类出现第二套编排框架 import。

> **Spring 官方 GA 能力对齐与替换边界（R6–R9 收敛口径，本轮落实）**：后端栈已高度 Spring 官方化（Boot 4 / Framework 7 / SCG（2026.0.x 列车）/ Spring AI 2 / Spring Security / Spring Data / Micrometer 均为官方），本轮只把**自研治理层与第三方辅助栈**收敛到 Spring 官方已 GA 对应物，不换基础设施、不引入任何预发布组件。五项替换与「不替换」边界如下，逐条登记进 §16.5 矩阵并经 `agentmesh-policy` 阻断验收。
>
> | # | 替换项（全部已 GA） | 收敛动作 | 对应章节 / Phase |
> |:--:|---|---|---|
> | 1 | **Spring Security 7 内置 `spring-security-oauth2-authorization-server` 模块**（OAuth 2.1 授权服务器；DPoP RFC 9449 / Token Exchange RFC 8693 均为 GA 特性） | 不自研 OAuth 逻辑、不引入第三方 IdP 作为协议栈；SCG 过滤器链复用同一 ABAC / 租户上下文 | §6.1 / §17.4 / R7（Phase 1–2 引入，Phase 6 验收） |
> | 2 | **Spring AI 2.1.x Session Memory API（Session API，当前 GA）** | 会话模型由官方 API 承接，自建 `SessionPort` **仅作 PG 持久化适配层 + 租户绑定**；禁用 `ChatMemory` / `JdbcChatMemoryRepository` / `MessageChatMemoryAdvisor` / `DEFAULT_CONVERSATION_ID` | §1.3 / §2.1 / §10.3 / R2（Phase 2–3） |
> | 3 | **Spring Boot 4 `spring-boot-starter-opentelemetry`（GA）** | 替代手工埋点；网关 `spring.reactor.context-propagation=auto` 实现全链路 TraceId；Langfuse v4 仅作 LLM Trace 后端保留 | §7.1 / §7.6 / R8（Phase 1 引入，Phase 9 收口） |
> | 4 | **收敛到 Spring AI 2.1.x 单一栈** | 删除 LangChain4j 辅助实现，`AgentRuntime` 保留但实现单一化；降双栈维护成本与三零扫描面 | §2.1 / §7.5 / §7.7 / R6（Phase 2–3） |
> | 5 | **Spring Modulith（当前 GA）** | 编排服务内部业务模块做结构校验 / 依赖红线 / 模块级集成测试 / 架构 Actuator 端点；**仅补充、不替代**插件运行时 JPMS `ModuleLayer` 沙箱（L1/L2 安全边界不动） | §4.1 / §9.1 / R9（Phase 2 引入，Phase 11 收口） |
>
> **明确不替换（保持现状）**：React Flow / Next.js / Zustand / TanStack Query（Spring 无前端画布 / 状态库对等物）；Endive 纯 JVM Wasm（规避 glibc / `.so` 差异的关键选型，Spring 无对等运行时）；PostgreSQL 18 + pgvector / Kafka 4 / Redis 8 / MinIO（独立基础设施，Spring 只提供 Data 客户端适配，不提供服务端）；SCG（已是 Spring 官方默认）；Flyway / Gradle / pnpm / Vitest（主流标准工具链）；Langfuse v4（LLM 可观测后端，Spring 生态无对等物）。**自研 StateGraph 维持不动**：Spring AI Agent / GraphAgent 一类**未 GA 预发布编排组件**不进入技术栈、不进 §16.5 矩阵、不列入 §14 采用项，`checkVersionBaseline` 命中 RC / Milestone / SNAPSHOT 或预发布模块坐标即失败。
>
> **跨平台增强核对（C6）**：以上 5 项全部落在**纯 JVM / Spring 侧**——不引入原生 `.so`、不新增中间件进程、不绑定 OS；Dev-Local `bootRun`、Dep-B systemd、Dep-C/D OCI 镜像四档形态不变；Modulith 为编译 / 测试期结构校验，OTel starter 与授权服务器模块随 `orchestrator.jar` 同源发布，`spring.reactor.context-propagation=auto` 仅网关配置。同一 `git-sha`、同一 §16 大版本线、同源 ABI + 配置 key 集合断言全部保持。

### 2.2 系统分层架构

```
┌─────────────────────────────────────────────────────────────┐
│                    前端展示层                                 │
│         Next.js + React + TypeScript + React Flow            │
└──────────────────────────┬──────────────────────────────────┘
                           │ HTTPS / SSE / WebSocket
┌──────────────────────────▼──────────────────────────────────┐
│                    API 网关层                                 │
│              Spring Cloud Gateway (OAuth2.1 + 路由)                        │
└──────────────────────────┬──────────────────────────────────┘
                           │
┌──────────────────────────▼──────────────────────────────────┐
│                  编排服务层 (Java)                            │
│  ┌────────────┐ ┌────────────┐ ┌──────────────────────────┐ │
│  │ Supervisor │ │ StateGraph │ │  上下文压缩 (8000 tok)   │ │
│  │  (协调者)  │ │ (状态机)   │ │  优先级队列 + 限流       │ │
│  └────────────┘ └────────────┘ └──────────────────────────┘ │
└───────┬──────────────────┬──────────────────┬───────────────┘
        │                  │                  │
┌───────▼───────┐ ┌────────▼────────┐ ┌──────▼──────────────┐
│  MCP 协议层   │ │  A2A 协议层     │ │  Skill 沙箱层       │
│  (工具调用)   │ │  (Agent 通信)   │ │  (L1/L2/L3 分级)    │
│  Java SDK    │ │  Java SDK      │ │  Endive (纯 JVM)    │
└───────┬───────┘ └────────┬────────┘ └──────┬──────────────┘
        │                  │                  │
┌───────▼──────────────────▼──────────────────▼──────────────┐
│                    数据 & 基础设施层                          │
│  PostgreSQL │ Redis（全档） │ Kafka │ Qdrant │ MinIO │ SCG 网关 │
└─────────────────────────────────────────────────────────────┘
```

> 图中只标组件名，所有版本统一见 [§16 版本策略与兼容基线](#16-版本策略与兼容基线)；架构图不再随版本升级反复改字。

### 2.3 跨平台设计原则

> 目标：**尽量增强跨平台性**——同一份代码、同一份配置语义、同一 `git-sha`，在 Dev-Local 运行与 Dep-B/C/D 三部署档都能跑。以下为强制 hygiene，且全部由 `agentmesh-policy` + CI 自动断言，不靠人自觉。

| 原则 | 规范 |
|------|------|
| 路径处理 | 全量使用 `java.nio.file.Path` / `Paths.get()`，禁止字符串拼接路径分隔符；前端用 `node:path`，禁止手写 `\` |
| 进程管理 | `ProcessBuilder` 启动外部插件；统一 `SIGTERM` + 超时后 `SIGKILL` 销毁进程树 |
| 编码 | 源码统一 UTF-8；Gradle 构建强制 `options.encoding = "UTF-8"`；Python 所有 IO 显式 `encoding="utf-8"` |
| 换行符 | 全档统一 LF：`.gitattributes` 中 `*.sh` / `Dockerfile` / `*.yaml` / `*.yml` / `*.service` / `*.conf` → `text eol=lf`，其余 `text=auto eol=lf`；CRLF 的 `\r` 会被 shell 当成命令的一部分 |
| 大小写 | Linux 文件系统大小写敏感；CI 与预提交钩子强制做大小写冲突扫描 |
| 脚本收敛 | 全档统一 `.sh`；复杂逻辑用 **Python 3.15 或 Node 26 脚本**（内置 path / env / process API）实现，`.sh` 只留薄入口 |
| 语法差异 | 全档统一 POSIX shell：环境变量 `$VAR`、`&&` 可用、家目录用 `$HOME` |
| 文件锁 | 使用 `FileChannel.lock()` 而非平台特定文件锁 |
| 文件权限 | `.sh` 可执行位、密钥文件 `0600` 由预提交钩子与 CI 校验；Dockerfile 内 `chmod` 只作用于 Dep-C/D 容器 Linux 层 |
| pnpm store | 源码与 pnpm store 放在同一文件系统（Arch 原生 ext4 / btrfs），容器构建用 BuildKit cache mount 复用 store |
| 容器路径 | volume 路径用 POSIX 形式；Compose 用 `COMPOSE_PROJECT_NAME` 区分环境，禁止硬编码 `container_name` |
| 密钥 | 任何部署档的密钥都不入 Git、不入镜像层；载体随档切换但语义不变 |
| 验证前移 | 本机**只跑 Dev-Local（JVM 直跑 + 容器化依赖）**；Dep-B / Dep-C / Dep-D 的真实验证全部前移 CI `ubuntu-latest` + 按量云资源（C1 / C7，见 §3.6、§13.2） |
| **统一 glibc 基线** | Temurin 官方镜像 + `distroless:nonroot` + 服务器基础镜像统一走 **glibc**；**禁用 musl / Alpine 变体**（FFM、Node 原生模块 ABI 在 musl 上易漂移）。多架构镜像只出 glibc 系 `amd64` / `arm64` |
| **时间与时区** | 全档统一 UTC；业务时间用 `Temporal`（TC39 Stage 4 / ES2026，Node 26 可用）/ `Instant`，日志与审计时间戳不带宿主本地时区；前端禁裸 `Date`（`no-restricted-globals` 规则） |
| **五家云 overlay** | `deploy/portable/` 下 `values-ack.yaml` / `values-tke.yaml` / `values-cce.yaml` / `values-eks.yaml` / `values-aks.yaml` 五个 overlay，差异只落在 values，不动业务代码（§3.5） |
| Profile 驱动 | 同一配置项三部署档**语义等价、载体不同**：`application-dev.yml`（Dev-Local）/ `application-prod-linux.yml`（Dep-B）/ Compose `environment`（Dep-C）/ ConfigMap + External Secrets（Dep-D）；禁止在业务代码里判断 OS |
| 依赖抽象 | RESP 兼容层（Redis 8 / 云档逐家映射）、S3 兼容层（MinIO / 云对象存储）、向量层（pgvector / Qdrant / Milvus）均经接口 + 连接串切换；全档不引入平台原生库 |
| 制品同源 | `orchestrator.jar` 三档同源（Dep-B 附 systemd 单元包 / Dep-C/D 为携带同一 jar 的 OCI 镜像），统一 `git-sha`、统一 §16 大版本线，靠 SBOM + cosign 签名核验；Dev-Local 不产制品 |

#### 三道可断言的门（C6 从承诺变成事实）

| 门 | 执行位置 | 断言内容 | 失败动作 |
|---|---|---|---|
| **① 同源产物门** | `verify-policy` / `verify-docker` / `verify-cloud` | 同一 `git-sha` 产出三档制品；SBOM + Ed25519/cosign 签名核验 jar 一致；`tools/assert_same_git_sha.sh` 比对 **ABI + 配置 key 集合**；三档 manifest 引用的 `git-sha` 不一致**即失败**（由软告警升为硬阻断） | 阻断合并与打 tag |
| **② hygiene 自动化门** | 预提交钩子 + CI 全量双执行（同一 `agentmesh-policy` 规则集） | LF、大小写冲突、`.sh` 可执行位 / 密钥 `0600`、硬编码路径、glibc 变体（禁 musl/Alpine）、UTC + `Temporal`（禁裸 `Date`）、`:latest` 镜像 tag | 命中即拒绝提交 / 合并 |
| **③ 五家云逐家门** | `verify-cloud` matrix `{ack, tke, cce, eks, aks}` + 按量临时云资源 | 逐家加载 `values-{cloud}.yaml` 跑 smoke；逐家核对云托管组件版本天花板（pgvector / Redis·Valkey / Kafka / 对象存储）、Ingress 注解、凭据源；GA 前五家全绿 | 任一家未绿即阻断 GA |

> 三道门均由 `agentmesh-policy` 提供规则实现（§16.8），CI 只暴露一个 `verify-policy` 入口；开发者本机只需跑 Dev-Local + 预提交钩子，无需常驻云集群或第二台物理机。

### 2.4 网关选型：SCG 默认 + APISIX 可选边缘层

**决策**：**不做整体替换**。统一入口默认采用 **Spring Cloud Gateway（Server WebFlux 变体，GA 正式列车 5.x）**——纯 Java 模块随 `orchestrator.jar` 同源发布；**APISIX 3.x + etcd 作为 Dep-C/D 的可选「边缘入口层」**，启用时与 SCG 分层共存，不取代业务语义网关。

| 维度 | 选型理由 |
|------|----------|
| 与主栈同源 | Spring Boot 4.2.x / Spring Framework 7 / Reactor Netty 全非阻塞；`spring-cloud-dependencies` BOM 统一管理，与 Spring Security、Micrometer、OTel 天然贯通 |
| 本机 / 服务器零新增基建 | SCG 随编排服务由 `bootRun` / systemd 启动，**Dev-Local 与 Dep-B 不引入 etcd**；APISIX 全量配置依赖 etcd v3.4+，仅在大流量 / AI 网关需求出现时于 Dep-C/D 启用 |
| 团队栈对齐 | 后端为 Java 25 + Spring Boot 4 + Spring AI 单一栈，SCG 过滤器即 Java 代码，可直接复用 ABAC、租户上下文、`SharedStatePort`（Redis 限流）等 Spring Bean；换 APISIX 全面替换需引入 Lua/OpenResty 排障能力 |
| 三档一致 | 路由与横切策略由 Profile + Spring Cloud Config 收敛，业务代码零改动；同一 `git-sha`、同一 §16 大版本线（C6） |
| 正式实现 / 零预览 | 只采用 **GA 正式列车**；`spring-cloud-starter-gateway-server-webflux` 随 Spring Cloud 2026.0.x GA 列车；**2026.0.0-RC / SCG 预览列车 / Milestone / SNAPSHOT 一律禁入**，`agentmesh-policy` 命中即失败 |

**分档策略**：

| 档位 | 网关形态 | etcd / APISIX |
|------|----------|:---:|
| **Dev-Local / Dep-B** | 仅 SCG（随编排服务 jar 直跑） | ❌ 不引入，manifest 禁词表保留 `etcd` / `apisix` |
| **Dep-C / Dep-D（默认）** | 仅 SCG | ❌ 不启用 |
| **Dep-C / Dep-D（可选 profile）** | `客户端 → [APISIX 边缘：TLS / WAF / 限流 / 多模型路由 / Token 审计] → [SCG 应用：租户路由 / ABAC / 聚合] → 编排服务` | ✅ 仅此 profile 放开 `deploy/portable/compose.apisix.yml` + etcd |

**启用 APISIX 的触发条件**（命中任一再启用）：公网大流量需毫秒级动态路由 / 灰度 / 熔断；需 **AI 网关**能力（`ai-proxy` / `ai-proxy-multi` 多模型代理、Token 用量日志、语义缓存）统一做模型治理与成本归因；Dep-D 采用云厂商托管网关 / Ingress 时以 CRD 形态对接。边缘能力归 APISIX，租户 / 鉴权 / 编排聚合仍归 SCG Java 代码，**职责不重叠**。

> **移除项改为可选登记**：原「APISIX / Admin API / `ApisixRoute` CRD / Lua 扩展通道 / `ext-plugin` Java runner 一次性删净」的表述取消；改为「默认不启用，仅在 Dep-C/D 可选 profile 中以 `deploy/portable/compose.apisix.yml`、`deploy/apisix/` 模板与 `ApisixRoute` CRD 登记」，并在 §16.5 登记启用后的 AI 网关能力。多租户配额仍由 `tenant_id` + 限流过滤器 + `AgentBudget` 共同承接，能力不降级。

#### 2.4.1 多租户策略与 GitOps

按 `tenant_id` 下发路由与限流策略，配置纳入 Git、跨档语义等价：

```yaml
# deploy/gateway/routes/tenant-template.yaml（CI 渲染后由 Spring Cloud Config 下发）
spring:
  cloud:
    gateway:
      server:
        webflux:
          routes:
            - id: tenant-${tenant_id}-api
              uri: lb://orchestrator
              predicates:
                - Path=/api/**
                - Header=X-Tenant-Id, ${tenant_id}
              filters:
                - name: RequestRateLimiter       # 全档：Redis 限流实现
                  args:
                    key-resolver: "#{@tenantKeyResolver}"
                    redis-rate-limiter.replenishRate: ${tenant_quota}
                    redis-rate-limiter.burstCapacity: ${tenant_burst}
```

| 部署档 | 限流实现 | 配置载体 | 一致性保证 |
|--------|----------|----------|------------|
| **Dev-Local / Dep-B / Dep-C / Dep-D（默认）** | Redis `RequestRateLimiter` 过滤器 | Spring Cloud Config / ConfigMap | 同一 `tenantKeyResolver` 语义与配额上限由 CI 用例对齐 |
| **Dep-C/D 启用 APISIX 边缘 profile 时** | 边缘层做粗粒度限流，SCG 仍做租户级限流 | APISIX 路由 + ConfigMap | 增加「APISIX 边缘 ↔ SCG 应用」配额一致性用例，禁止双重扣减 |

| 步骤 | 动作 |
|------|------|
| 1 | 路由模板与租户参数表纳入 Git（`deploy/gateway/`），变更走 PR |
| 2 | CI 校验 YAML Schema、过滤器顺序、配额上限、route id 唯一性 |
| 3 | Spring Cloud Config 下发 / `RefreshScope` 生效；Dep-D 由 ArgoCD 渲染 ConfigMap，三档语义一致 |

> `tenant_id` 由 OIDC claim 注入 `X-Tenant-Id`，与 [§10.3 租户上下文](#103-租户上下文传递) 的 `ScopedValue` 取值必须一致；CI 增加「网关 claim ↔ 应用上下文」一致性用例，启用可选边缘层时追加「边缘 ↔ 应用」两组用例。

### 2.5 版本协同约束

> 全部组件跟随**当前最新正式版 / LTS 大版本**，不锁精确补丁号；风险点在大版本跃升后的相互兼容，因此以**兼容下限 + 零预览 + lock 文件 + 发布期 digest 固化**约束，而不是钉死补丁号。

| 约束 | 落地方式 |
|------|----------|
| 版本策略 | **跟随最新 GA / LTS 大版本**，由 §16.6 `version-drift` job + 官方渠道 + 安全下限保证；升级走常规 `chore(deps)` PR + CI 回归；不做锁定日补丁号复核，正文不写死补丁号 |
| Spring 生态 | `platform(Boot 当前 GA BOM)` 统一管理 Spring Framework 7 / Spring AI 2.1.x / **Spring Security 7（含授权服务器模块）** / **Spring Modulith** / **`spring-boot-starter-opentelemetry`** / Jackson 3；Gradle `java-platform` + `dependencyLocking` 禁止传递依赖自动升级；**全部当前 GA 正式列车，预发布组件禁入** |
| Jakarta EE | 统一 `jakarta.*` 版本，CI 用 `dependencyInsight` 检查冲突（Spring Boot 4.2.x 对 Jakarta EE 有版本跳跃） |
| Node 运行时 | `package.json` 声明 `"engines": {"node": ">=26 <27"}` 与 `"packageManager": "pnpm@12"`（记大版本线）；`.npmrc` 设 `engine-strict=true`；仓库根放 `.nvmrc` 写 `26` |
| 容器镜像 | 用**大版本 tag**（`eclipse-temurin:25-jdk` / `node:26-bookworm-slim` / `postgres:18`），**禁止 `:latest` 浮动标签**；发布时把解析到的 **digest 写进制品清单**，晋级只重新打标签、不重新构建 |
| Python | 评估子系统独立容器；`uv.lock` + `requirements.lock.txt` 双锁；CI 提前验证 `cp315` wheel |
| 前端包管理器 | pnpm 12 由 `packageManager` 记大版本线，精确解析版本以 `pnpm-lock.yaml` 为准；CI 与 Docker 用 standalone script 安装，禁用 Corepack 与全局包管理器安装；`package-lock.json` 不得入库 |
| CI 一致性 | 「版本基线校验」job 扫描代码 / Dockerfile / workflow：命中 RC / Milestone / SNAPSHOT / preview flag / `:latest` / 低于 §16 兼容下限即失败；**不再逐项比对补丁号** |
| 前端工具链 | Vite 8 / Vitest 5.x 当前 GA / Next.js 16 当前 GA 的 Node 下限均 ≤ 26；**Node 26 LTS 满足全部下限**；TS 7 `tsc` 与 TS 6 bridge 双线（§16.5） |
| **三零特性** | 预览 / 实验 / 废弃 API 与 flag 全量禁用（清单见 §1.4 原则 11）；`checkNoPreview` + **`checkDeprecated`**（`jdeprscan` / ESLint deprecation / `spring-boot-properties-migrator` / 官方 codemod）+ CI grep + 预提交钩子拦截，命中即拒（§1.4 原则 11、§13.1） |
| **稳定特性用满** | §16.5 矩阵经 **`agentmesh-policy`** 阻断验收：声明了特性却未启用、或残留未 GA 预发布组件即失败；三零禁令不放宽（§16.5） |
| **升级耦合** | Spring AI 当前 GA 与 Spring Boot 当前 GA **必须同批升级、不拆 PR**；升级前 `spring-boot-properties-migrator` 清零 error/warning，再 CI 双跑回归（§16.4 / §16.6） |
| **安全下限** | 安全下限引用**官方 advisory 编号**而非写死补丁号（如 Next.js 跨租户缓存泄露公告），由 `version-drift` 校验；与兼容下限分列（§16.6） |
| 网关正式版 | `spring-cloud-dependencies` BOM 锁 GA 列车；`checkNoPreview` 断言网关依赖版本不含 `M` / `RC` / `SNAPSHOT`，出现 2026.0.0-RC / 5.1.x-RC 即失败（§2.4） |
| 档位绑定 | **全档统一 Redis 8**（Dep-D 按 §3.5 逐家 overlay 映射），`SharedStatePort` 单一实现、无分档绑定；`etcd` / `apisix` 仅 Dep-C/D 可选 profile 放开 |

**pnpm 12 迁移四项**（单独开 PR，勿与部署档改动混在一起）：

| 旧写法 / 旧行为 | pnpm 12 处理 |
|------|------|
| `--resolution-only` | 已移除，改用 `pnpm peers check` |
| `--frozen-lockfile false` | 改用 `--no-frozen-lockfile` |
| GitHub / GitLab / Bitbucket Git 依赖 | 统一 canonical HTTPS，老 lockfile 需一次 `pnpm update` re-resolve |
| `pnpm-workspace.yaml` 未知键 | 已 pin 版本时直接 `ERR_PNPM_IGNORED_BUILDS` / `ERR_PNPM_UNRECOGNIZED_WORKSPACE_SETTINGS`；循环依赖图会产生一次性 lockfile 重排，单独提交 |


---

## 3. 部署架构

### 3.1 开发 / 本机运行环境（Arch Linux）

> **Dev-Local（C2）**：本节是默认的 Arch 本机开发与运行环境；**`bootRun` + `pnpm dev` 直跑业务进程，重状态依赖由 `deploy/dev/compose.dev.yml` 容器化按需拉起；非部署、非生产、不要求常驻服务化、不要求开机自愈**。三部署档见 §3.3 / §3.3.1 / §3.4。

**Dev-Local 依赖清单**（`compose.dev.yml`，`down` 即停，不 `enable`）：

| 组件 | 本机形态 | 端口 / 探活 |
|------|-----------------|-------------|
| PostgreSQL 18 | 版本化容器 | 5432 / `pg_isready` |
| Qdrant 1.20.x | 官方容器 | 6333 / `/readyz` |
| Kafka 4.x（KRaft） | 官方容器，无 ZooKeeper | 9092 / broker 就绪探测 |
| MinIO | 官方容器（S3 兼容） | 9000 / `/minio/health/live` |
| Redis 8（或 Valkey 9） | 官方容器 | **6379 / `redis-cli ping`** |
| Spring Cloud Gateway | 随 `orchestrator.jar` 的纯 Java 模块（`bootRun`） | 8080 / `/actuator/health` |
| 编排服务 | `./gradlew bootRun`（三档同源 jar 的同一份代码） | 8080 / `/actuator/health` |
| `SessionPort`（Spring AI Session API） | 会话事件落 PG 表，无独立进程 | — |

> **明确不引入**：Windows 原生服务化与 `*.ps1` 脚本、长路径注册表项、进程树命令、WSL、Windows RESP 兼容层、常驻自启与备份 SLO；`etcd` / `apisix` 仅 Dep-C/D 可选 profile 放开。`init-dev.sh` 与 CI `verify-arch` 断言「**6379 由本机 Redis 容器提供**」「manifest 无 `winsw` / `memurai` / `*.ps1` 字样」。Redis 语义（ACL / Stream / 跨实例限流）在 Dev-Local 即可验证，无需前移 CI。

#### 16GB 单机开发机适配（容器化依赖，不升级内存）

> 目标机型：AMD Ryzen 9 7940HX / RTX 4060 Laptop 8GB / **16GB DDR5 单条** / 1TB PCIe 4.0 SSD / Arch Linux。CPU、GPU、磁盘均为甜点级，**唯一瓶颈是内存**：用 `docker compose stop` 按需停依赖 + JVM 堆比例 + 错峰使用，不使用已移除的 `systemd 用户单元 `MemoryMax=`` / Docker Engine（Arch `extra` 源） Resource Saver。

| 项 | 配置 | 理由 |
|----|------|------|
| JVM 堆 | `JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=40 -XX:+UseZGC -Xms256m"` | 不写死 `-Xmx`；堆外还有 metaspace / 线程栈 / 直接缓冲，写满会 OOM 且无堆栈 |
| 依赖容器配额 | `compose.dev.yml` 对 Qdrant / Kafka / MinIO / PG / Redis 设 `mem_limit`；做前端只留 PG + Redis + 编排服务，`docker compose stop kafka minio qdrant` | 按需启停，不常驻 |
| 用户单元备选 | 调试某中间件本身时用 `~/.config/systemd/user/*.service` 临时起，不 `enable`、不 `enable-linger`，用 `MemoryMax=` 限额 | 登录会话内存在，重启不自启，正好符合「可运行、不部署」 |
| 本地大模型 | 与依赖容器**错峰**：跑 Ollama 7B/8B Q4 前先停大部分容器 | RTX 4060 8GB 显存独立，系统内存压力主要在权重加载与 KV cache |
| 一机多环境 | dev / staging 用独立 PG schema + 端口偏移（8080/8180、5432/5433）+ 独立 MinIO bucket 前缀 + 独立 `application-*.yml` | 同一台机器既开发又演示时的隔离底线 |
| 前置自检 | `java -version` / `node --version` / `pnpm --version` / `archlinux-java status` / `docker compose ps` / `ss -lntp` | 无 BIOS 虚拟化开关、无 systemd 服务清单检查 |

### 3.2 Arch 本机运行（容器化依赖 + JVM 直跑）

> **Dev-Local：本机运行档，非部署、非生产（C2）**。业务进程跑在 JVM / Node，重状态依赖跑在容器；`init-dev.sh` 是唯一初始化入口，`probe.sh` 做探活。主产物 = `orchestrator.jar`（**仅部署档产出**，本机不产出晋级制品）。**16GB 单机调优是本档标准流程，不是可选技巧**（落实建议）。

```bash
# deploy/dev/init-dev.sh（Dev-Local 唯一初始化入口）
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
python --version | grep -Eq '^Python 3\.15' || { echo "Python 3.15 required"; exit 1; }
archlinux-java status | grep -q 'java-25-temurin' || echo "WARN: Temurin 25 not default"

# 2. 校验 DEPLOY_PROFILE 三档齐全且顺序固定
grep -q '^AGENTMESH_DEPLOY_PROFILE=Dep-B,Dep-C,Dep-D$' deploy/profile.env

# 3. 拉起本机依赖（非部署，down 即停）：默认 4 个容器，Qdrant 仅可选性能档
docker compose -f deploy/dev/compose.dev.yml up -d --wait
# 需原生 dense+BM25 混合检索时：docker compose --profile vector-qdrant ... up -d

# 4. 前端 / 评估依赖 + 数据库迁移（含 pgvector 扩展版本下限断言）
pnpm install --frozen-lockfile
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
```

**本机不承诺的能力**（与部署档的边界）：不 `enable` 任何服务、不开机自启、不崩溃自愈、不每日 `pg_dump`、不出具 SLO、不产出签名制品、不进 `develop → staging → prod` 晋级链。需要这些能力时按 C7 升到 Dep-B / Dep-C / Dep-D。

| 要求 | Dev-Local 落地 | 部署档对应 |
|------|----------------|-----------|
| 启动 / 停止 | `docker compose up -d --wait` / `down`；JVM `bootRun` | systemd `enable --now` / `docker compose up` / Helm |
| 探活 | `probe.sh`（`ss -lntp` + `curl /actuator/health` + `redis-cli ping` + pgvector 版本） | healthcheck / readiness probe |
| 优雅停止 | `SIGTERM` + Spring `server.shutdown=graceful` drain | systemd `TimeoutStopSec` / `preStop` / `terminationGracePeriodSeconds` |
| 备份 | 不要求 | K8s CronJob → 对象存储 WORM（§11.2） |
| 16GB 内存 | `MaxRAMPercentage=40` + ZGC + 容器 `mem_limit` + `docker compose stop` + Ollama 错峰（标准步骤 0） | 部署档按资源配额独立设定，不复用本机画像 |

**服务形态清单**：

| 形态 | 组件 | 启动方式 |
|------|------|----------|
| JVM / Node 直跑（业务） | Spring Cloud Gateway、编排服务、前端 | `./gradlew bootRun` / `pnpm dev` |
| 容器（本机依赖，按需） | **PostgreSQL 18（含 pgvector 0.8.7）**、Kafka、MinIO、Redis | `docker compose -f deploy/dev/compose.dev.yml up -d` |
| 可选性能档 profile | Qdrant（仅需原生混合检索 / 千万级以上向量时） | `docker compose --profile vector-qdrant up -d` |
| 用户单元（可选调试） | 单个中间件临时进程 | `systemctl --user start agentmesh-redis`（不 `enable`） |
| 明确不引入 | Windows 原生服务化 / MSI / PowerShell / WSL / 常驻自启 / 开机自愈 / etcd（Dep-C/D 可选 profile 除外）/ 废弃与实验 API（§1.4 原则 11 / §16.7） | `verify-arch` + `agentmesh-policy` 静态断言 |

> **跨平台对齐**：Dep-B 用同一批组件的 Linux 原生二进制 + systemd（零 Docker，PG 装 pgvector 扩展即可），Dep-C/D 换成 OCI 镜像 / 云托管；三部署档引用同一 `git-sha`、同一 §16 大版本线，差异全部收敛到 Profile（C6）。默认向量后端落在 PG 扩展后，四档都不需要独立向量库进程，适配面比 v1.0.0 更小。

### 3.3 Linux 服务器部署（Dep-B）

```bash
# deploy/linux/install.sh
#!/usr/bin/env bash
set -euo pipefail

cat > /etc/systemd/system/agentmesh.service << 'EOF'
[Unit]
Description=AgentMesh Orchestrator (Java 25 LTS + Spring Boot 当前 GA; versions see docs §16)
After=network.target postgresql.service redis.service qdrant.service kafka.service minio.service
Requires=postgresql.service redis.service qdrant.service kafka.service minio.service

[Service]
Type=exec
User=agentmesh
WorkingDirectory=/opt/agentmesh
Environment=JAVA_HOME=/usr/lib/jvm/java-25-openjdk-amd64
ExecStart=${JAVA_HOME}/bin/java \
    -XX:+UseZGC -XX:+ZGenerational \
    -Xms2g -Xmx8g \
    --enable-native-access=java.base \
    -jar /opt/agentmesh/orchestrator.jar \
    --spring.profiles.active=prod-linux
Restart=on-failure
RestartSec=10

[Install]
WantedBy=multi-user.target
EOF

systemctl daemon-reload
systemctl enable --now agentmesh
```

> **Dep-B（阶段①，强制支持）**：本节为 Linux 服务器部署主路径，**零 Docker**（C3）：PostgreSQL / Redis 8 / Qdrant / Kafka / MinIO / 网关 / 编排服务均为 Linux 原生进程 + systemd 单元。Linux 服务器真实验证由 **CI `ubuntu-latest` 原生环境**承担，不需要第二台物理机；本机 Dev-Local 已用容器起依赖，但部署验证仍在 CI。

> `JAVA_HOME` 由环境注入（跟随 Adoptium 官方渠道，路径不固定），systemd 在 `ExecStart` 中展开 `${JAVA_HOME}`；不再硬编码任何发行版 JDK 路径。**全部形态（§3.1 Dev-Local / §3.2 本机运行 / §3.3 systemd / §13.2 CI）均不出现 `--enable-preview`**，与 §1.4 原则 11 的零预览禁令一致；JVM 参数同源可核验；Dep-B 以原生进程 + systemd 运行，零 Docker。

#### 优雅停机（Dep-B/C/D 通用，Dev-Local 由 systemd 单元 对齐）

```yaml
# application-prod.yml
server:
  shutdown: graceful
spring:
  lifecycle:
    timeout-per-shutdown-phase: 30s
management:
  endpoint:
    health:
      probes:
        enabled: true
```

| 项 | 规范 |
|----|------|
| 容器 ENTRYPOINT | **必须 exec 形式** `ENTRYPOINT ["java","-jar","app.jar"]`，让 JVM 是 PID 1 才能收到 `SIGTERM`；shell 形式会让 shell 吞掉信号 |
| K8s 配合 | `terminationGracePeriodSeconds`（如 45s）**必须大于** Spring 超时并计入 `preStop sleep 5`（等 endpoint 摘除传播）；readiness probe 指向 `/actuator/health/readiness` |
| Dev-Local 对照 | `docker compose stop` 发 `SIGTERM`，Spring graceful drain 超时后才终止；两条路径并列，不互相替换 |


### 3.3.1 Docker 部署（Dep-C）

> **阶段②，强制支持**：整套服务以 OCI 镜像跑在 Linux Docker Host 上。注意与 **§3.1 / §3.2 的 Dev-Local（JVM 直跑 + 容器化依赖）**区分——本机容器只是运行辅助、非部署档，本节是独立部署档。全部内容集中在 `deploy/portable/`，不改变 Dev-Local 主路径。

| 项 | 落地 |
|----|------|
| 后端镜像 | 多阶段构建 + Spring Boot 分层 jar + `distroless:nonroot`（uid 65532）；`USER` 非 root；`JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+UseZGC"`，**禁止 `-Xmx` 写死容器内存上限**（堆外内存会导致内核 OOM / exit 137 且无堆栈） |
| 前端镜像 | 先 `COPY package.json pnpm-lock.yaml` 再 `pnpm install --frozen-lockfile`；BuildKit `RUN --mount=type=cache,id=pnpm,target=/pnpm/store` 复用 store；builder 阶段**不设** `NODE_ENV=production`（否则 devDeps 不装）；`pnpm --filter <app> --prod deploy <dir>` 裁剪 devDependencies；`--filter pkg...` 三点号带工作区依赖 |
| ENTRYPOINT | exec 形式（见 §3.3 优雅停机）；`.dockerignore` 排除 `node_modules/ target/ .git/ .env` |
| 多架构 | `docker buildx build --platform linux/amd64,linux/arm64 --push` 产出 OCI Image Index，K8s 按 `kubernetes.io/arch` 自动选变体；`--push` 与 `--load` 互斥且 `--load` 只支持单平台；QEMU 模拟慢 5–10×，优先交叉编译 / 原生 builder；原生模块需确认 arm64 二进制并把 arm64 加进 CI 矩阵 |
| 全栈拉起 | `deploy/portable/compose.linux.yml` + `docker compose up -d --wait` 全栈 healthcheck（含 Redis、Spring Cloud Gateway；启用可选 profile 时才含 APISIX + etcd）；镜像 tag 用 `git-sha`，禁止 `latest` |
| 供应链 | syft 出 CycloneDX SBOM → Trivy 扫 HIGH/CRITICAL → **cosign keyless 签 digest 而非 tag**（tag 可移动、digest 不可）→ `cosign attest` 挂 OCI referrers → 可选 Kyverno admission 拒绝未签名 Pod；Dev-Local 的 Ed25519 jar 签名保持不变，两套签名并列 |

> Dep-C 的**部署验证**由 CI `ubuntu-latest` 承担；本机 Dev-Local 已用 Docker 起依赖，但镜像构建与 compose 冒烟门禁仍在 CI 完成。

### 3.4 云服务器部署（Dep-D）与多节点进阶

> **Dep-D（阶段③，强制支持）**：云服务器 / 托管 K8s 部署，含多节点进阶模式。单机 Compose 适合开发，云上生产需保证高可用，详见[第 11 章](#11-高可用与灾备)。开发者本地无云集群，验证前移到 CI（kind/k3d）+ GA 前按量临时云资源的端到端部署；五家云差异见下表。

关键要点：
- **PostgreSQL**：主从流复制（Patroni 或云托管 RDS）
- **Redis**：Cluster 模式，开启 AOF 持久化
- **Kafka**：3 节点集群，副本因子 ≥ 3
- **Orchestrator**：≥ 2 实例 + Spring Cloud Gateway / Ingress 负载均衡
- **Qdrant**：分布式部署（多分片）

**声明式部署目录**（`deploy/portable/`，全部纳入 Git）：

```
deploy/portable/
├── charts/agentmesh/                 # Helm：orchestrator / web-console / eval
├── kustomize/{base,overlays/{dev,staging,prod}}   # 只覆盖 replicas / resources / 连接串
├── argocd/applicationset.yaml        # 每环境一个 Application
├── gateway/routes/                    # SCG 路由模板（与 §2.4.1 语义一致）
└── cloud/                            # 云托管组件替换表 + Ingress/StorageClass 差异
```

| 规范 | 说明 |
|------|------|
| 环境差异最小化 | prod overlay 若 50 个 patch、dev 只有 2 个，说明抽象错了；Helm 用 `values-{env}.yaml`，镜像 tag 与 Chart 版本显式 pin，禁止 `latest` |
| 同步策略 | dev/staging `automated: prune + selfHeal`；prod 手动或 sync-window；ArgoCD 原生渲染 Helm / Kustomize |
| 密钥 | **External Secrets Operator** 从 Vault / **阿里云 KMS** / 腾讯云凭据管理 / **华为云 DEW** / AWS Secrets Manager / Azure Key Vault 同步为 K8s Secret，密钥不入 Git、不入镜像 |
| 弹性 | KEDA `ScaledObject` 按 Kafka consumer lag 伸缩、支持缩到零；**同一 Deployment 禁止同时手写 HPA 与 KEDA ScaledObject**（两个控制器抢 replica 会反复横跳） |
| Pod 安全 | `runAsNonRoot` / `readOnlyRootFilesystem`（需给 `/tmp` 挂 emptyDir，JVM 要写）/ `allowPrivilegeEscalation:false` / `drop ALL`；补 PDB、liveness / readiness、sync-wave 顺序 |
| 云差异 | 各云 Ingress / StorageClass / LoadBalancer 不同（如 ACK PV 最小 20Gi、需 `alicloud-disk-ssd`，`gateway` Service 用 LoadBalancer 由 SLB 暴露）；SCG 随编排服务镜像发布，无独立 Ingress Controller CRD / etcd 升级流程 |

### 3.5 云平台能力矩阵

| 云能力 | 实现方式 |
|--------|----------|
| 容器编排 | Docker Compose（单机）→ K8s（集群）→ 托管 K8s（ACK / TKE / CCE / EKS / AKS） |
| 配置外置 | Spring Cloud Config / K8s ConfigMap / Azure App Configuration |
| 密钥管理 | 阿里云 KMS / 腾讯云凭据管理 / 华为云 DEW / AWS Secrets Manager / Azure Key Vault / HashiCorp Vault |
| 存储抽象 | MinIO（兼容 S3 API），统一对象存储接口 |
| 服务发现 | DNS + Spring Cloud Gateway 路由（Spring Cloud Config 下发） |
| 弹性伸缩 | KEDA（Kafka 深度 / HTTP QPS / Token 消耗率） |
| 边缘部署 | MCP Server 可部署在用户私有环境，平台通过消息队列桥接 |

**云托管组件等价替换表**（抽象层不变，只换 endpoint；§2 架构、§5 数据层、§10 多租户一律不动）：

| 自建组件 | 云托管等价 | 需注明的差异 |
|----------|-----------|--------------|
| PostgreSQL 18 + pgvector 0.8.7 | 云 RDS / 托管 PG | RLS 与 `SET LOCAL app.current_tenant` 一般可用；**必须逐家确认 pgvector 扩展版本**，低于 0.8.7 时按 overlay 切 Qdrant 性能档或先升级扩展 |
| Redis 8 | 云 Redis / ElastiCache Valkey | ACL 多租户前缀策略是否受托管限制；引擎版本轨逐家不同 |
| Kafka 4 (KRaft) | MSK / Confluent / 云 Kafka | §5.4 Topic 分区数与保留期按托管配额调整 |
| pgvector（默认）/ Qdrant（性能档） | 托管 PG 扩展 / Qdrant Cloud / 自建 on K8s | 切换只改 `vector.store.backend` + 连接串，业务零改动 |
| MinIO | S3 / OBS / COS / Blob | 靠 S3 兼容 API，插件包存储路径不改 |
| Spring Cloud Gateway | Ingress / 云网关（路由语义由 Profile 收敛） | 网关随编排服务同源发布，无独立 CRD / etcd |
| Spring Cloud Config | 云配置中心 / ConfigMap | 路由与限流策略三部署档语义等价（§2.4.1） |

**五家云逐家映射矩阵（Dep-D 强制，C6 可验证项；本轮按真实托管版本天花板重写）**：

| 云 | 托管 K8s | PG + pgvector | 共享状态（逐家，不推荐单一版本） | MQ | 对象存储 | 密钥源 | Ingress / 可选边缘 | 已知差异 |
|---|---|---|---|---|---|---|---|---|
| 阿里云 | ACK | RDS PG / PolarDB + pgvector（overlay 记录扩展版本） | Tair / 云 Redis | 云 Kafka / CKafka | OSS | KMS / 凭据管理 | SLB Ingress；可选 Higress / APISIX | ACK PV 最小 20Gi、`alicloud-disk-ssd` StorageClass |
| 腾讯云 | TKE | TencentDB for PG + pgvector | 腾讯云 Redis | CKafka | COS | 凭据管理 | CLB Ingress；可选 APISIX | CLB 注解与证书挂载方式差异 |
| 华为云 | CCE | GaussDB / RDS PG + pgvector | DCS | DMS / 云 Kafka | OBS | DEW | ELB Ingress；可选 APISIX | OBS endpoint 与 S3 兼容开关需显式校验 |
| AWS | EKS | Aurora / RDS PG（pgvector 0.8.2 档，低于 0.8.7 → overlay 切 Qdrant 性能档或等厂商升级） | **ElastiCache Valkey 9.1**；Redis OSS 引擎冻结在 7.1，不用于新集群 | MSK | S3 | Secrets Manager / KMS | ALB Ingress Controller；可选云 API 网关 | Redis OSS 与 Valkey 版本轨不互通；IAM / IRSA 绑定 |
| Azure | AKS | Azure DB for PG（pgvector 0.8.2 档） | **Azure Managed Redis（Redis Enterprise 独立版本线，无托管 Valkey）** | Event Hubs（Kafka 兼容）/ 云 Kafka | Blob | Key Vault | Application Gateway / AGIC；可选 APIM | Blob 的 S3 兼容需经 MinIO Gateway 或 SDK endpoint 切换 |

`deploy/portable/` 下按云维护五个 overlay：`values-ack.yaml` / `values-tke.yaml` / `values-cce.yaml` / `values-eks.yaml` / `values-aks.yaml`；差异只允许落在 `values-{cloud}.yaml`（StorageClass / Ingress 注解 / endpoint / 凭据源 / **托管组件版本天花板与降级路径**），`charts/agentmesh/` 与业务镜像保持不变。`verify-cloud` 对五家各跑一次 smoke（§13.2），**不一套 Helm 打天下**。

> **云托管版本天花板（必读）**：AWS ElastiCache 的 Redis OSS 冻结在 7.1、新集群引导到 Valkey 9.1；Redis Cloud 走独立的 8.6 轨；Azure Managed Redis 是 Redis Enterprise 独立版本线、无托管 Valkey；开源 Redis 8.10 与 Valkey 9.1 为不同版本轨（Valkey 9.2 仍为 RC，**禁用**）。pgvector 自托管当前 GA 为 0.8.7，AWS RDS/Aurora / Azure 约 0.8.2、GCP Cloud SQL 约 0.8.5，低于安全下限时由 overlay 指定降级路径。因此 **Dep-D 不做「统一推荐 Valkey 9」，而是逐家映射**；Dep-B/C 仍以 Redis 8 为默认；`SharedStatePort` 不绑定具体品牌，二者不混用同一实例（RDB / Stream key 不完全互通）。§15.1 与 §16.7 保留各组件的 GA 回退线。

> **跟随最新版本时的常规复核清单（必读）**：
> - **Spring Cloud Gateway（2026.0.x 列车）**：仅采用 GA 正式列车；每次升级复核 `spring-cloud-dependencies` BOM 与 Boot 当前 GA 兼容性，`2026.0.0-RC` 等预览列车一律不进基线；安全下限引用官方 advisory（含 SCG CVE-2026-59425 / 59426 / 59427 / 59428 一轮修复），由 `version-drift` 校验。
> - **pgvector 0.8.7**：0.8.3 修复 vacuum 期间 HNSW 索引可能损坏、0.8.6/0.8.7 修复 IVFFlat 构建缓冲区溢出，故自托管安全下限 ≥ 0.8.7；迁移显式执行 `ALTER EXTENSION vector UPDATE`。
> - **Qdrant 1.20 起（可选性能档）**：`service.enforce_internal_auth` 默认为 `true`；1.18 起移除 RocksDB 改用 Gridstore，存储目录与备份脚本须同步核对。
> - **PostgreSQL 18**：升级后并行 GIN 索引 / `btree_gist` / `ltree` 相关索引可能需 REINDEX；`pg_upgrade --check` 须重做增量备份基线。
> - **Kafka 4.x**：KRaft-only、无 ZooKeeper；升级前按官方滚动升级顺序逐 broker 执行。

### 3.6 跨平台能力矩阵与验证边界

| 维度 | Dev-Local（非部署） | Dep-B | Dep-C | Dep-D |
|------|---------------|-------|-------|-------|
| 编排服务载体 | `bootRun`（JVM 直跑） | `orchestrator.jar` + systemd | OCI 镜像（同一 jar） | OCI 镜像 + Helm |
| 基础设施 | 容器化依赖按需启停 | Linux 原生进程 + systemd（零 Docker） | `compose.linux.yml` | 托管组件 + K8s |
| 共享状态 | Redis 8 容器 | Redis 8 原生 | Redis 镜像 | 云托管 Redis |
| 配置载体（默认） | `application-dev.yml` + `.env` | 环境变量 + systemd `Environment` | Compose `environment` | ConfigMap + External Secrets |
| 日志 | stdout/stderr（终端 / 容器日志） | journald | stdout/stderr + OTel | stdout/stderr + OTel DaemonSet/Gateway |
| 优雅停机 | `SIGTERM` + graceful | systemd `SIGTERM` + graceful | `docker stop` + graceful | `preStop` + `terminationGracePeriodSeconds` |
| 回滚 | 不要求（非部署） | 换 jar + `systemctl restart` | `docker compose up` 旧 digest | `kubectl rollout undo` / ArgoCD 上一 revision |
| SLO | **不承诺**（非部署、非生产） | 99.9% + 错误预算 | 99.9% | 99.9% + 错误预算 |
| 同源一致性断言 | `bootRun` 基准 | systemd 同 jar | OCI 同 jar | Helm 同 git-sha |
| 验证位置 | Arch runner / `verify-arch`（本机可运行冒烟） | CI `ubuntu-latest` 原生 systemd（no-docker） | CI `ubuntu-latest` + compose | CI kind/k3d + 按量云资源 |

**边界声明**：① 三部署档引用同一 `git-sha`、同一 §16 大版本线与兼容下限；Dev-Local 引用同一份源码但不产出晋级制品。② 配置**语义等价、载体不同**，载体差异经 `SharedStatePort` / `AccelerationCachePort` / `VectorStoreAdapter` / S3 抽象层与 Profile 收敛，本机不强制改用 ConfigMap（C6）。③ 密钥任何档都不入 Git / 镜像层。④ 跨平台真实验证前移 CI：`verify-arch` 覆盖本机运行，Dep-B/C/D 分别由 `ubuntu-latest` / Docker Build / kind·k3d + 按量云资源承接——这是「尽量增强跨平台性」的落地边界。⑤ **Dev-Local 非部署、非生产**，prod 自 Dep-B 起。


---

## 4. 模块设计

### 4.1 项目结构（Monorepo）

```
agentmesh/
├── backend/
│   ├── agent-orchestrator/     # 主编排服务 (Java + Spring Boot，版本见 §16)
│   ├── plugin-runtime/         # 插件运行时 (JPMS + ClassLoader)
│   ├── skill-sandbox/          # L1/L2/L3 分级沙箱执行器（SandboxExecutor）
│   ├── a2a-gateway/            # A2A Agent 通信网关
│   └── common/                 # 公共模块
├── frontend/
│   ├── web-console/            # Next.js 管理控制台 (TypeScript)
│   └── flow-canvas/            # React Flow 画布组件
├── eval/                       # AI 评估子系统 (Python)
│   ├── ragas_eval/
│   ├── redteam/
│   └── prompt_bench/
├── plugins/
│   ├── mcp-servers/            # MCP 工具插件
│   ├── skills/                 # Skill 插件（L1 Java / L3 Wasm）
│   └── a2a-agents/             # A2A Agent 插件
├── deploy/
│   ├── win-native/             # Dev-Local：init-dev.sh / service-*.xml（全组件 systemd 单元）/ probe.sh / chaos.sh
│   ├── linux/                  # Dep-B：install.sh（systemd）/ 原生服务脚本
│   ├── gateway/                # SCG 路由模板（Spring Cloud Config，三档同源）
│   ├── portable/               # Dep-C/D：Dockerfile、compose.linux.yml、charts/、kustomize/、argocd/、cloud/、gateway/routes/（SCG 路由模板，三档同源）
│   ├── profile.env             # DEV_PROFILE / DEPLOY_PROFILE（§1.3.2）
│   ├── observability/          # OTel Collector / Prometheus / Grafana / Loki 精确 tag
│   └── security/               # injection-rules.yaml
└── docs/
```

> **编排服务模块边界治理（Spring Modulith，当前 GA，R9）**：`backend/agent-orchestrator` 内部业务模块用 Spring Modulith 做**结构校验 / 依赖红线 / 模块级集成测试 / 架构 Actuator 端点**，与 CI 架构门禁互补；这是**编译 / 测试期补充**，**不替代**插件运行时的 JPMS `ModuleLayer` + `SandboxExecutor` 分级隔离（§9.1 的 L1/L2 安全边界、L3 Endive Wasm 一律不动），也不新增运行时进程。结构校验用例纳入《开发流程》§10 的 R9 解锁条件。

### 4.2 核心表结构

```sql
-- 工作流定义
CREATE TABLE workflows (
    id          UUID PRIMARY KEY,
    tenant_id   UUID NOT NULL,                -- 多租户隔离键
    name        VARCHAR(255) NOT NULL,
    definition  JSONB NOT NULL,
    version     INTEGER DEFAULT 1,
    created_by  UUID NOT NULL,
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_workflows_tenant ON workflows(tenant_id);
CREATE INDEX idx_workflows_definition_gin ON workflows USING GIN (definition);

-- 提示词版本管理
CREATE TABLE prompt_versions (
    id          UUID PRIMARY KEY,
    workflow_id UUID REFERENCES workflows(id),
    version     INTEGER NOT NULL,
    content     TEXT NOT NULL,
    hash        VARCHAR(64) NOT NULL,          -- SHA-256
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(workflow_id, version)
);

-- Token 成本追踪
CREATE TABLE token_costs (
    id            BIGSERIAL PRIMARY KEY,
    tenant_id     UUID NOT NULL,              -- 多租户隔离键
    workflow_id   UUID,
    agent_id      UUID,
    model         VARCHAR(128),
    input_tokens  INTEGER,
    output_tokens INTEGER,
    cost_usd      DECIMAL(10,6),
    created_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) PARTITION BY RANGE (created_at);

-- 审计日志（按月分区）
CREATE TABLE audit_logs (
    id          BIGSERIAL,
    tenant_id    UUID NOT NULL,               -- 多租户隔离键
    user_id      UUID,
    action       VARCHAR(128),
    resource     VARCHAR(255),
    detail       JSONB,
    created_at   TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id, created_at)
) PARTITION BY RANGE (created_at);
```

### 4.3 工作流执行流程

```
用户提交 → Spring Cloud Gateway 鉴权 → Orchestrator 接收
    → 加载工作流定义 → 实例化 StateGraph
    → Supervisor 分配子任务
    → 上下文管理器检查 token 阈值（8000）
        → 超阈值：触发上下文压缩
        → 未超：直接执行
    → 调用 MCP 工具 / A2A Agent / LLM
    → 收集结果 → 更新状态 → 返回
```

### 4.4 上下文压缩策略

```java
/**
 * 上下文压缩器：在 StateGraph 执行前检查 token 预算。
 * 通过拦截器注入，所有 Agent 节点执行前自动触发。
 */
@Service
public class ContextCompressor {
    private static final int COMPRESSION_THRESHOLD = 8000; // tokens

    /** 估算 token 数（实际实现基于 tokenizer 或近似字符数 / 4） */
    int estimateTokens(WorkflowContext context) { ... }

    /** 压缩策略1：摘要压缩（调用 LLM 生成摘要） */
    CompressedContext summarize(WorkflowContext context) { ... }

    /** 压缩策略2：滑动窗口（保留最近 N 轮） */
    CompressedContext slidingWindow(WorkflowContext context) { ... }

    /** 压缩策略3：关键节点保留（按优先级裁剪） */
    CompressedContext retainKeyNodes(WorkflowContext context) { ... }

    public CompressedContext compressIfNeeded(WorkflowContext context) {
        int estimatedTokens = estimateTokens(context);
        if (estimatedTokens < COMPRESSION_THRESHOLD) {
            return CompressedContext.from(context);
        }
        // 生产环境按场景选择策略，默认摘要压缩
        return summarize(context);
    }
}
```

**集成方式**：通过 `ContextCompressionInterceptor` 注册到 StateGraph 的全局前置拦截器链，对所有 Agent 节点透明生效。

```java
/** StateGraph 全局前置拦截器：节点执行前统一做 token 预算检查 */
@Component
public class ContextCompressionInterceptor implements NodeExecutionInterceptor {
    private final ContextCompressor compressor;
    private final CompressionPolicyRouter policyRouter;

    @Override
    public WorkflowContext beforeNode(Node node, WorkflowContext ctx) {
        CompressedContext out = compressor.compressIfNeeded(ctx);
        return out.materialize();
    }
}

/** 策略路由：按节点类型选择压缩算法，避免全部走 LLM 摘要 */
@Component
public class CompressionPolicyRouter {
    public CompressionPolicy select(Node node, WorkflowContext ctx) {
        if (node.type() == NodeType.SUMMARIZE) return CompressionPolicy.SUMMARIZE;   // 长文档、报告类
        if (node.type() == NodeType.CHAT)    return CompressionPolicy.SLIDING_WINDOW; // 多轮对话保留最近 N 轮
        if (ctx.hasPinnedNodes())            return CompressionPolicy.RETAIN_KEY_NODES;// 有关键节点需保真
        return CompressionPolicy.SUMMARIZE;                                            // 默认兜底
    }
}
```

| 策略 | 适用场景 | 代价 |
|------|----------|------|
| 摘要压缩 | 长文档、报告生成、跨阶段传递 | 需一次 LLM 调用，信息有损 |
| 滑动窗口 | 多轮客服 / 对话 | 丢失早期轮次，几乎零延迟 |
| 关键节点保留 | 含审批结论、金额、法务条款的上下文 | 需维护节点优先级标注 |

> 压缩事件写入 `agentmesh.context.compressions` 指标并打 Langfuse span，便于评估压缩对答案质量的影响。

### 4.5 前端工程化

| 维度 | 规范 |
|------|------|
| 目录 | Next.js 16 App Router：`web-console/app/`（默认 Server Component）、`web-console/components/`（客户端组件显式 `'use client'`）、`flow-canvas/` 为独立包 |
| 状态管理 | **Zustand 只管 UI**：`workflowSlice`（定义 / 版本 / 发布态）、`canvasSlice`（节点 / 边 / 选中）、`runtimeSlice`（执行状态 / trace），禁止跨 slice 直接写；**服务端状态交给 TanStack Query**（列表 / 详情 / 模板查询的缓存、重试、失效），禁止把服务端数据塞进 Zustand |
| 画布节点 | React Flow 自定义节点注册表 `nodeRegistry`：`llm` / `mcp-tool` / `skill` / `condition` / `approval` / `human-input`；与 StateGraph 节点类型一一映射 |
| 服务端边界 | 列表 / 详情 / 模板查询走 Server Component + Server Actions；画布编辑、拖拽、SSE 执行日志走客户端组件 |
| 样式 | Tailwind CSS，主题 token 集中在 `tailwind.config.ts`，禁止组件内硬编码色值 |
| 构建 | **React Compiler 稳定配置 `reactCompiler: true` 显式启用**（Next 16 默认关闭；依赖 Babel，编译耗时基准登记 §16.5）；Vite 8（Rolldown + Oxc）构建组件库，Next.js 16 Turbopack 构建控制台；**TS 7 原生 `tsc --noEmit` 与 TS 6 bridge 双线**（编译器 API 型工具走 `@typescript/typescript6` / `tsc6`，`tsgo` / `@typescript/native-preview` 预览期包名禁用）与构建分离执行；**Vite 8 Module Federation** 共享 React / React Flow 运行时；**不启用**任何实验模式（Full Bundle / Bundled Dev Mode / `experimental.*`） |
| 包管理 | **pnpm 12**：`pnpm-workspace.yaml` + `workspace:*`（`web-console` / `flow-canvas`）；content-addressable store 硬链接省盘提速；`pnpm -r type-check` / `pnpm -r test --coverage` / `pnpm -r build`；**Vitest 5.x 当前 GA** Browser Mode 做组件级 E2E；生产目录 `pnpm --prod deploy` 剔除 devDependencies |
| 复杂度预检 | 发布前执行《应用场景》§13.5 的七维检查，命中阈值写入 `complexityWarning` 并弹出转专业开发提示 |

> 组件版本（Next.js 16 / React 19.3.x / TypeScript 7.0 / Zustand / TanStack Query / Tailwind / @xyflow/react / **Vite 8 / Vitest 5.x / Endive 1.0 / pgvector 0.8.7**）统一见 [§16.1](#161-主运行时与大版本线)。
>
> **Node 26 时间处理规范**：前端 / CLI 脚本新代码禁用 `Date`，统一用默认启用的 `Temporal` API（`fs.Stats.mtimeInstant` 直接返回 `Temporal.Instant`），消除时区 bug；`node:ffi` 仍为实验模块，**禁用**（见《开发流程》§4.4 / §13 附录 A）。
> **前端稳定特性边界（已核实，落实「零实验」）**：① `reactCompiler` 在 Next.js 16 已从 `experimental` 升级为**稳定配置项**，但**默认关闭**，须显式 `reactCompiler: true` 并由 §16.5 断言；② `cacheComponents: true` + `partialPrefetching` 为稳定显式开关，**Next.js 17 才成为框架默认，本项目不依赖未来默认行为**；③ `middleware.ts` → `proxy.ts` 在 Next 16 已是正式变更；④ **禁用** `experimental.agentUpgrade` / `experimental.agentFeedback` / Build Adapters API（alpha）/ `experimental.ppr`；⑤ TS 7.0 不提供稳定 programmatic API（7.1 才计划，未 GA 不采用），框架 checker 与类型化 lint 走 TS 6 桥接，由 `agentmesh-policy:baseline` 断言零预览包名；⑥ `Temporal` 已于 2026-03 进入 TC39 Stage 4 / ES2026，Node 26 可用，禁裸 `Date`。

### 4.6 Worker 侧 DSL（Kotlin 2.4）

Kotlin 2.4 只用于 Worker 配置 DSL 与配置类，不进入编排主链路；`build.gradle.kts` 用 Gradle version catalog 单独声明，与 Gradle 9 自带的 Kotlin DSL 编译器是**两个独立坐标**，不得互相覆盖。

```kotlin
// gradle/libs.versions.toml
// [versions] kotlin = "2.4"  ← 精确补丁见 §16.1
// [plugins]  kotlin-jvm = { id = "org.jetbrains.kotlin.jvm", version.ref = "kotlin" }

// backend/worker-dsl/build.gradle.kts
plugins { alias(libs.plugins.kotlin.jvm) }
kotlin { jvmToolchain(25) }
// 注意：Gradle Kotlin DSL 自身的 Kotlin 版本由 Gradle 9 发行版决定，不在此声明
```

```kotlin
// 工作流配置 DSL：编译期校验，产出 workflows.definition 的 JSONB
workflow("refund") {
    node("classify", LLM) { prompt = "prompts/refund/classify@v3" }
    node("query", MCP)  { tool = "query_order" }
    branch("amount") {
        `when`(expr("amount <= 1000")) then node("auto-refund", MCP)
        otherwise node("approval", HUMAN_APPROVAL)
    }
    edges { classify -> query -> amount }
}
```

> DSL 产物与业务人员画布写出的 JSONB 定义格式一致，可互相转换（见 [§4.2](#42-核心表结构)）。若团队评估后不引入 Kotlin，可改用 Java `record` + JSON Schema，但须在《开发流程》§6 记录架构决策并同步删除 §1.2 的 Kotlin 行与 §16.1 的 Kotlin 基线。

#### Kotlin 2.4 特性分级（落实「只用稳定特性、禁用实验特性」）

| 分级 | 特性 | 本项目 |
|---|---|---|
| **Stable（2.4.0 起无需 opt-in，允许）** | Context parameters（不含 context arguments / callable references）、`@all` meta-target、use-site annotation targets 新默认规则、Explicit backing fields、标准库 Stable UUID API、无符号整数转 `BigInteger`、`isSorted` 类检查、value class 导出到 JS/TS、Maven 自动对齐 Java/JVM target | ✅ 可用，登记进 §16.5 矩阵 |
| **Experimental / Alpha（禁用）** | Explicit context arguments for context parameters、Collection literals、Improved compile-time constants、Improved unused result checks、`@IntroducedAt`、map fallback functions、Swift 包导入、Swift export（Alpha）、Wasm Component Model 支持 | ❌ 一律禁用，`agentmesh-policy:no-preview` 静态扫描 + `version-drift` 复核 |

> TS 7 / Kotlin 2.4 / Next 16 / Endive 1.0 四类「新版本」的特性分级由 [§16.7](#167-ga-回退线与组件级-ga-校验) 统一登记，任何一条 Experimental 出现在源码或配置中即阻断合并。
### 4.7 Agent 执行治理

> 已有上下文压缩（§4.4）与注入检测（§6.3），但生产级 Agent 平台最容易翻车的是**执行预算与失控循环**。本节为强制规范。

```java
/** 单次 Agent 执行的硬预算，节点配置缺失即拒绝合并（《开发流程》§4.4 静态检查） */
public record AgentBudget(
    int maxSteps,                 // 最大工具调用轮次，默认 20
    int maxTokens,                // 单次会话 token 预算，默认 8000
    Duration totalTimeout,        // 默认 5min
    Set<String> allowedTools      // 工具白名单，禁止运行时动态扩权
) {
    public static AgentBudget defaults() {
        return new AgentBudget(20, 8000, Duration.ofMinutes(5), Set.of());
    }
}
```

| 机制 | 落地 |
|------|------|
| 预算检查 | 每个节点执行前校验 `AgentBudget`；超限立即终止并写 `agentmesh.agent.budget.exceeded` 指标 + Langfuse span |
| 模型路由器 | 简单查询 → 轻量模型；复杂推理 → 主力模型；敏感数据 → 本地 vLLM / Ollama（RTX 4060 8GB 跑 7B–9B Q4 量化）；路由决策写进 trace |
| 取消传播 | SSE 断连时由 `AgentCancellation`（`volatile cancelled` 标志 + `Executors.newVirtualThreadPerTaskExecutor()` + `CompletableFuture` / `Future.cancel(true)`）协作式取消子任务；**不使用 `StructuredTaskScope`（JEP 505 仍为预览）**，避免「用户走了还在烧钱」 |
| 幂等重试 | **PG 唯一约束 `INSERT ... ON CONFLICT`** 承接幂等（不依赖 Redis SETNX）；HTTP 层重试必须带 `Idempotency-Key`，否则重复计费；每次重试生成**独立 trace / span**，避免耗时统计失真 |
| 语义缓存 | **可选加速层**：默认 `AccelerationCachePort.NoOp` 穿透；启用时按 `tenant_id + model + prompt_hash` 命中，全档用 `RedisAcceleration`；`SemanticCacheScopeResolver` 强制按租户 scope 隔离；**不承担状态正确性**，与 Qdrant RAG 检索解耦，见 §5.5 |

> 与 §4.4 的关系：上下文压缩管「单次上下文长度」，`AgentBudget` 管「整次执行的步数 / token / 时间 / 工具范围」，两者都要过。

**取消传播的稳定 API 实现（零预览，强制）**：

```java
/** 只用 JDK 25 final 特性：虚拟线程 + CompletableFuture + 协作式取消 */
public final class AgentCancellation {
    private volatile boolean cancelled = false;
    private final ExecutorService virtualPool =
            Executors.newVirtualThreadPerTaskExecutor();   // JDK 25 final，非预览

    public <T> CompletableFuture<T> submit(Supplier<T> task) {
        if (cancelled) return CompletableFuture.cancelledFuture();
        return CompletableFuture.supplyAsync(() -> {
            if (cancelled) throw new CancellationException("agent cancelled");
            return task.get();                             // 虚拟线程内阻塞不 pin 载体线程（JEP 491 final）
        }, virtualPool);
    }

    /** SSE 断连 / 用户取消：置标志 + 对在途虚拟线程发中断 */
    public void cancel() { cancelled = true; virtualPool.shutdownNow(); }
}
```

- 每个 `AgentBudget` 校验点（maxSteps / maxTokens / totalTimeout / allowedTools）都要检查 `cancelled` 标志，实现协作式取消，不依赖 JVM 强制杀线程。
- **禁止在 `@Transactional` 方法内 fork 子任务**：虚拟线程不继承父线程 ThreadLocal，事务上下文会丢；模式为「子任务只读、join 后父线程写」。
- 与 §12.1 的 Supervisor 分派共用同一套 `CompletableFuture` + 虚拟线程池原语，项目内不存在第二套并发编排模型。

---

## 5. 数据层设计

### 5.1 存储选型边界

| 数据特征 | 选型 | 理由 |
|----------|------|------|
| 事务数据、配置、审计 | PostgreSQL 18 | ACID、JSONB、分区表；`uuidv7()` 时间有序主键、异步 I/O（AIO）、skip scan |
| 向量检索（RAG） | Qdrant 1.20 | 高 QPS、payload 预过滤、多租户；原生 BM25 / TurboQuant / Gridstore |
| 热上下文、限流、Session（共享状态） | **Dev-Local：Redis 8；Dep-B/C/D：Redis 8** | 分档承接：全档 Redis 8，缓存 / 会话 / 幂等落 PG；多实例档用 Redis 提供共享会话 / 分布式锁 / 跨实例限流 |
| 事件骨干、异步解耦 | Kafka 4 | 持久化、回放、KRaft-only 无 ZooKeeper、增量协作重平衡 |
| 插件包、附件、trace | MinIO | S3 兼容、跨平台 |
| 审计聚合查询（可选） | ClickHouse | 列式存储、高压缩比 |

> **缓存与向量边界**：向量检索统一由 Qdrant 承担；语义缓存 / 查询缓存为**可选加速层**（默认关闭），不承担状态正确性。Redis 8 的 Vector Set / RediSearch 仅在显式启用该加速层时使用，**默认不启用、不参与 RAG 召回、不建第二套向量库**；会话模型由 Spring AI 2.1.x 当前 GA 的 Session Memory API 承接，`SessionPort` 仅作 PG 持久化适配。

**PG18 / Redis 8（Dep-B/C/D） / Kafka 4.4 新特性利用（性能与能力）**：

| 组件 | 利用方式 | 收益 / 约束 |
|------|----------|-------------|
| PostgreSQL 18 | 新表主键默认 `uuidv7()`（时间有序、B-tree 局部性好，替代 UUIDv4 / 雪花）；启用异步 I/O；认证**禁用 MD5**、优先 OAuth | 索引写放大下降、大表扫描提速；`pg_upgrade` 后按 §3.5 注记 REINDEX 并重建增量备份基线 |
| Redis 8（全档） | ACL `@read` / `@write` 分类审计、Stream 消费组、RESP3；Vector Set / RediSearch 仅在按需启用可选语义缓存时使用（默认关闭） | 共享会话 / 分布式锁 / 跨实例限流原子化，不引第二套向量库；**ACL 破坏性变更需审计**：8.0 起 `@read` 含 `FT.SEARCH`、`@write` 含 `JSON.SET`（见《开发流程》§4.3 / §12） |
| Kafka 4 | KRaft-only 部署、不引入任何 ZooKeeper 配置项；消费者组启用 `CooperativeStickyAssignor` 增量协作重平衡 | 减少 Rebalance 停顿；托管云档按 §3.5 配额调整 §5.4 分区数 |


### 5.2 审计日志分区策略

```sql
-- 每月自动创建分区（pg_partman 扩展自动管理）
SELECT create_parent(
    p_parent_table := 'public.audit_logs',
    p_control      := 'created_at',
    p_type         := 'native',
    p_interval     := 'monthly',
    p_premake      := 3
);
SELECT create_parent(
    p_parent_table := 'public.token_costs',
    p_control      := 'created_at',
    p_type         := 'native',
    p_interval     := 'monthly',
    p_premake      := 3
);

-- 单月分区示例：仅在【未启用 pg_partman】时手工执行（或由 Flyway R__partitions.sql 预建），
-- 与上面的 create_parent 二选一，同时执行会因分区已存在而报错：
-- CREATE TABLE audit_logs_2026_10
--     PARTITION OF audit_logs
--     FOR VALUES FROM ('2026-10-01') TO ('2026-11-01');

-- 冷数据归档至 MinIO（pg_dump + 计划任务），保留期按合规要求（默认 3 年）
```

> 两张分区表（§4.2）都必须被 `create_parent` 覆盖；Flyway repeatable migration 与 pg_partman 二选一，禁止同时生效导致分区冲突。

### 5.3 数据迁移

使用 Flyway 管理 schema 变更，脚本存放于 `backend/common/src/main/resources/db/migration/`：

```bash
# 本地执行迁移（见《开发流程》§3.4）
./gradlew flywayMigrate
```

### 5.4 Kafka 事件主题清单

| Topic | 分区数 | 保留期 | 生产者 | 消费者组 | 关键配置 |
|-------|:---:|--------|--------|----------|----------|
| `agentmesh.workflow.events` | 12 | 7 天 | Orchestrator | `workflow-state`, `audit-writer` | 启用增量协作重平衡（CooperativeStickyAssignor），减少 Rebalance 停顿 |
| `agentmesh.audit.logs` | 6 | 30 天 | 审计切面 | `audit-aggregator` | 至少一次投递，写入前按 `event_id` 幂等 |
| `agentmesh.eval.jobs` | 3 | 3 天 | 提示词 GitOps | `eval-runner`（Python 评估子系统） | 与业务 Topic 隔离，避免评估流量影响主链路 |
| `agentmesh.feedback` | 3 | 14 天 | 用户反馈 API | `knowledge-distiller` | 👍/👎 回流，见 §8.3 |
| `agentmesh.plugin.events` | 3 | 7 天 | 插件市场 | `plugin-loader` | 插件上架 / 下线 / 强制提升隔离档事件 |

> 生产集群副本因子 ≥ 3，单机开发用 1；Topic 命名与分区数纳入 GitOps，变更需 PR + 《开发流程》§6 门禁。

### 5.5 向量索引、量化与缓存边界

> **本轮变更（落实建议）**：默认向量后端由 Qdrant 改为 **pgvector（PostgreSQL 18 扩展，当前 GA 0.8.7）**。理由不是功能强弱，而是**跨平台成本**：PG 18 已在四档栈内，默认档不再多起一个向量库进程 / 容器 / 云托管实例，Dev-Local 少一个容器、Dep-B 只装一个扩展、Dep-C/D 少一份镜像与适配面。Qdrant 保留为**可选性能档**（原生 dense+BM25 一次融合、千万级以上规模），Milvus 保留为超大规模档；`VectorStoreAdapter` 抽象不变，切换只改配置。

| 项 | 策略 |
|----|------|
| 多租户 | 每租户独立 schema / 分区，或共享表 + `tenant_id` 列强制过滤并与 §10.2 RLS 叠加；两种模式都在 §10.2 登记。过滤条件必须与 ANN 查询在同一事务内，避免跨租户召回 |
| 索引 | **HNSW 为默认**（召回优先，`vector_cosine_ops` / `vector_l2_ops`）；内存 / 构建时间敏感时选 **IVFFlat**（构建快、内存省、召回略低）；索引参数在 `CREATE INDEX` 时固化，变更须 `REINDEX CONCURRENTLY` |
| 量化与降维 | `halfvec` 半精度存储 + 表达式索引（索引体积约减半）、`binary_quantize()` 二值量化 + 原向量重排；均为 pgvector 0.7+ 正式特性，无 flag |
| 过滤下推 | 启用 **iterative index scans**（0.8.0+ 正式特性：`hnsw.iterative_scan = relaxed_order` / `strict_order`、`hnsw.max_scan_tuples`），解决「先 ANN 再 WHERE」在强过滤下召回不足；配合部分索引 / 分区控制扫描量 |
| 混合检索 | pgvector 不提供原生 BM25：稠密走 pgvector ANN，稀疏走 PostgreSQL 全文检索（`tsvector` + GIN），用 **RRF 融合**（自研轻量分数融合，登记 §16.5 矩阵，不引入新组件、不属实验特性）；若需原生 dense+BM25 一次融合或千万级以上规模，切 `vector.store.backend=qdrant` 性能档 |
| 版本与安全下限 | 自托管 pgvector **≥ 0.8.7**（0.8.3 修复 vacuum 期间 HNSW 索引损坏；0.8.6/0.8.7 修复 IVFFlat 构建缓冲区溢出）；迁移显式 `CREATE EXTENSION IF NOT EXISTS vector` + `ALTER EXTENSION vector UPDATE`；云托管低于下限时按 §3.5 overlay 切 Qdrant 性能档 |
| 缓存边界 | 语义缓存 / 查询缓存为**可选加速层**（`AccelerationCachePort` 默认 NoOp 穿透），不承担状态正确性；会话模型由 Spring AI 2.1.x Session API 承接、`SessionPort` 仅作 PG 持久化适配；全档 Redis 8（Dep-D 按 §3.5 逐家映射）；Redis 8 ACL 新分类按 §5.1 审计 |

#### 向量存储分级适配器（默认 pgvector，其余按需可插拔）

```java
/** 业务代码只依赖接口；默认实现 PgVectorAdapter */
public interface VectorStoreAdapter {
    List<ScoredHit> search(String collection, float[] vector, Filter filter, int topK);
    void upsert(String collection, String id, float[] vector, Map<String, Object> payload);
    void createCollection(String collection, int dim, QuantizationConfig cfg);
}
```

| 后端 | 定位 | 触发条件 | 基线 |
|------|------|----------|------|
| **pgvector（默认）** | 主向量库，复用 PG 18 | 千万级以内、已有 PG、需少一个中间件 | §16.1（pgvector ≥ 0.8.7） |
| Qdrant | **性能档（可选）** | >千万级向量、需原生 dense+BM25 混合检索 / Scalar·Binary·TurboQuant 量化 | §16.1（可选 profile） |
| Milvus | 超大规模扩展档 | > 1 亿向量、需分布式分片（Dep-C/D 轨道可选） | §16.1（可选档） |

配置开关：`vector.store.backend=pgvector|qdrant|milvus`，默认 **`pgvector`**；切换只换适配器实现，**不改 §2 架构、不改 §10 多租户、不进主链路**。Spring AI 2.1 的 `PgVectorStore` 支持已有表与自定义列名，`VectorStore.upsert(List<EmbeddedDocument>)` / `similaritySearch(float[], SearchRequest)` 可直接复用已有向量（§16.5 登记）。

> **五家云适配（C6）**：pgvector 是**外部扩展**（`CREATE EXTENSION vector`），云托管版本天花板逐家不同（AWS RDS/Aurora、Azure 约 0.8.2；GCP Cloud SQL 约 0.8.5；自托管 0.8.7）。`values-{cloud}.yaml` 必须记录实际扩展版本与降级路径；`verify-cloud` 五家 smoke 各跑一次「扩展版本 + HNSW 召回回归」，低于安全下限即失败或按 overlay 切 Qdrant 性能档。

> **Qdrant 性能档升级必查（仅启用该 profile 时）**：① `service.enforce_internal_auth` 默认 `true`；② 存储引擎自 1.18 起由 RocksDB 改为 Gridstore，卷与备份脚本要核对；③ 原生 BM25 / TurboQuant 上线后删除自研稀疏检索 / 分数融合逻辑；④ `verify-docker` 增加一次「升级冒烟」（签名 + 检索召回回归）。

#### 语义缓存（可选加速层）

> 语义缓存 / 查询缓存**默认关闭**（`AccelerationCachePort.NoOp` 穿透），不是正确性依赖；启用须在 PR 登记「为何启用 + 命中率收益」，并经 §16.5 `agentmesh-policy:feature-adoption` 阻断验收。

| 项 | 规范 |
|----|------|
| 默认状态 | `NoOpAcceleration` 穿透（共享状态仍走 `SharedStatePort.RedisCache`）；不启用可选加速层时 `agentmesh.routing.cache.hit` 恒为 0 |
| 命中条件（启用时） | 查询 embedding 与缓存近邻相似度 > 0.95 |
| 缓存 key | `tenant_id + model + prompt_hash`（防跨租户 / 跨模型污染） |
| 载体（启用时） | 全档 `RedisAcceleration`（Vector Set / RediSearch 按需）；默认 NoOp 穿透，不维护 Caffeine 实现 |
| 失效 | 提示词版本变更、知识库更新时按 `prompt_hash` 前缀失效 |
| 观测 | 命中率写 `agentmesh.routing.cache.hit`，与 §7.4 指标对齐；自进化反馈环（§8.3）仅在启用时更新缓存 |
---

## 6. 安全治理

### 6.1 安全架构

| 层次 | 措施 |
|------|------|
| 传输 | TLS 1.3 + OAuth 2.1 + OIDC |
| 认证 | **Spring Security 7（随 Boot 4 / Framework 7 当前 GA）** + JWT + MFA；OAuth 2.1 授权服务器由其内置 `spring-security-oauth2-authorization-server` 模块承载（R7） |
| 授权 | ABAC 策略（OPA / Spring Security @PreAuthorize） |
| 插件安全 | 按来源与档位选择 L1（JPMS）/ L2（Worker JVM）/ L3（Wasm + WASI），见 §9.1；签名 + 资源配额对所有档位生效 |
| 插件签名 | Skill 数字签名（Ed25519），安装时验签 |
| AI 威胁防御 | 提示词注入检测（输入过滤 + 输出审查） |
| 数据保护 | PII 自动识别 + 数据血缘图谱 + 保留策略 |
| 审计 | 全操作审计日志（按月分区，不可篡改） |

> **授权服务器实现口径（R7，零预发布）**：OAuth 2.1 / OIDC 的授权服务器**不自研、不引入第三方 IdP 作为协议栈**，统一采用 Spring Security 7 内置 `spring-security-oauth2-authorization-server` 模块（GA 正式列车）；DPoP（RFC 9449）、Token Exchange（RFC 8693）在该 GA 线内为稳定特性，跨组织协同 / A2A 信任模型（《应用场景》§10）直接复用同一套 token 与 claim 注入 `X-Tenant-Id`（§2.4.1）。SCG 过滤器链与 ABAC 共用 Spring Security 7 的 `SecurityFilterChain`，不叠加第二套鉴权实现。

### 6.2 ABAC 策略示例

```java
@PreAuthorize("@abacEvaluator.hasPermission(authentication, #workflow, 'execute')")
public ExecutionResult executeWorkflow(UUID workflowId, ExecutionRequest request) {
    // ...
}
```

### 6.3 提示词注入检测

```java
/** 第一层：规则 + 向量召回，同步、低延迟、不阻塞主链路 */
public interface InjectionDetectionService {
    DetectionResult scan(String input);          // 目标 P99 < 5ms
}

/** 第二层：ML 语义分类器，独立推理服务，用于疑似样本复核 */
public interface InjectionMlClassifier {
    double injectionProbability(String input);   // 目标 P99 < 50ms，异步调用
}

@Component
public class LayeredPromptInjectionDetector implements InjectionDetectionService {
    private static final Set<String> INJECTION_PATTERNS = Set.of(
        "ignore previous instructions",
        "disregard above",
        "system prompt override"
    );
    private final InjectionMlClassifier classifier;  // 本地轻量分类器（如 DeBERTa-small）或商业安全 API
    private final MeterRegistry meters;

    /** L1 疑似判定：Unicode 规范化 + 越权词 + 分隔符异常 + 编码混淆；规则集见 injection-rules.yaml */
    private boolean looksSuspicious(String input) {
        String n = java.text.Normalizer.normalize(input, java.text.Normalizer.Form.NFKC).toLowerCase();
        if (n.contains("system prompt") || n.contains("developer mode") || n.contains("越权")) return true;
        long markers = n.lines()
            .filter(l -> l.contains("###") || l.contains("<|") || l.contains("[INST]"))
            .count();
        if (markers >= 3) return true;                 // 角色标记 / 指令边界异常密集
        return n.matches("(?s).*(?:[A-Za-z0-9+/]{40,}={0,2}|(?:0x[0-9a-f]{2}\\s?){8,}).*");
    }

    @Override
    public DetectionResult scan(String userInput) {
        // L1：确定性规则，命中即拦截
        String lower = userInput.toLowerCase();
        for (String pattern : INJECTION_PATTERNS) {
            if (lower.contains(pattern)) {
                meters.counter("agentmesh.injection.blocked", "layer", "l1").increment();
                return DetectionResult.blocked("Potential injection: " + pattern);
            }
        }
        // L1 疑似（越权词、编码混淆、分隔符异常）→ L2 异步复核，不阻塞当前请求
        if (looksSuspicious(userInput)) {
            classifier.injectionProbability(userInput);
            // 概率 > 0.85 时写入告警队列并提升该会话的审计等级
        }
        return DetectionResult.allowed();
    }
}
```

**分层与性能要求**：

| 层 | 手段 | 延迟目标 | 处置 |
|----|------|----------|------|
| L1 | 关键词 / 正则 / 编码规范化 + 向量召回 | < 5ms | 确定性命中即拦截 |
| L2 | 本地轻量 ML 分类器（异步） | < 50ms | 高分则拦截并告警；不阻塞主链路 |
| L3 | 人工审核 | — | 争议样本回流红队测试集 |

> 规则词表与阈值集中在 `deploy/security/injection-rules.yaml`，纳入 Git 管理，变更需 PR + 红队回归；代码中的 `INJECTION_PATTERNS` 仅为示例，生产从规则文件加载。
>
> 该服务同时是《开发流程》[§12.2 红队测试门禁](./AgentMesh开发流程.md#122-红队测试执行) 的被测对象；拦截率 ≥ 95% 方可发布。OWASP Top 10 LLM 的注入 / 越权用例作为基线攻击集。

---

## 7. 可观测性

### 7.1 可观测性栈

| 能力 | 技术 | 说明 |
|------|------|------|
| 埋点出口 | **Spring Boot 4 `spring-boot-starter-opentelemetry`（GA）** | 编排服务 / 网关统一官方 starter 导出，替代手工埋点；网关 `spring.reactor.context-propagation=auto` 全链路 TraceId（R8） |
| 分布式链路 | OpenTelemetry | W3C Trace Context，OTLP 导出 |
| LLM Trace | **Langfuse v4** | GENERATION / TOOL / RETRIEVER span |
| 指标 | Micrometer + Prometheus | JVM / HTTP / 自定义业务指标 |
| 日志 | Logback JSON → Loki | 结构化日志 |
| 告警 | Grafana + SLO 错误预算 | 基于 SLO 的燃尽告警 |
| 混沌工程 | Chaos Mesh | 生产渐进式混沌（0.1% 流量起步） |

### 7.2 Langfuse 集成

> **埋点出口统一走 Spring Boot 4 `spring-boot-starter-opentelemetry`（GA，R8）**：业务代码不再手工构建 `OpenTelemetrySdk` / `OtlpGrpcSpanExporter`；Spring AI 2.1.x 的 Observation 自动产出 GENERATION / TOOL / RETRIEVER span，由官方 starter 经 §7.6 的 `management.otlp.*` 导出到 Collector，再分发到 Langfuse v4（observations-first，§7.5）。网关侧开启 `spring.reactor.context-propagation=auto` 实现全链路 TraceId 传播。Langfuse 仅作 LLM Trace 后端保留——Spring 生态无对等物，不替换。

```java
/** 零手工 OTel 装配：只依赖 Spring AI ChatClient + Advisor，Observation 由官方 starter 自动接管 */
@Bean
ChatClient chatClient(ChatClient.Builder builder, ToolCallbackProvider tools) {
    return builder
        .defaultToolCallbacks(tools)      // 显式 ToolCallback（R3）
        .build();
}
```

> 端点、step、observation 开关与 Collector 拓扑见 [§7.6](#76-otlp-配置与-collector-拓扑)；`spring.ai` observation 与 §7.4 `agentmesh.*` 指标通过 `trace_id` 关联。

### 7.3 SLO 定义

| 服务 / 指标 | SLO | 错误预算（月） | 适用部署档 |
|------|-----|---------------|-----------|
| 编排服务 API | 99.9% 可用 | 43.2 分钟 | Dep-B / Dep-C / Dep-D（多节点档） |
| 工作流执行 | P99 < 200ms | — | 全档（不含 LLM 推理时间） |
| 插件加载 | 99.5% 成功 | — | 全档 |
| 本机运行档 SLO | **不承诺**（非部署、非生产） | — | **Dev-Local** |

> Dev-Local 非部署、非生产，不承诺任何 SLO；99.9% 自 Dep-B/C/D 起（见 §11.4）。

### 7.4 AgentMesh 业务指标

> 在 JVM / HTTP 通用指标之外，注册以下自定义指标（Micrometer → Prometheus → Grafana），与 Langfuse 的 GENERATION / TOOL / RETRIEVER span 通过 `trace_id` 关联。

| 指标 | 类型 | 用途 |
|------|------|------|
| `agentmesh.agent.invocations` | Counter | Agent 调用次数，按 tenant / agent_type 打标 |
| `agentmesh.tool.executions` | Counter + Timer | 工具执行次数与耗时，识别慢 MCP |
| `agentmesh.llm.tokens` | Counter | input/output token 消耗，对齐 `token_costs` 表 |
| `agentmesh.routing.cache.hit` | Gauge | 可选语义缓存命中率（默认关闭时恒为 0） |
| `agentmesh.sandbox.violations` | Counter | 沙箱越权尝试次数，触发安全告警 |
| `agentmesh.context.compressions` | Counter | 上下文压缩触发次数，关联答案质量评估 |
| `agentmesh.injection.blocked` | Counter | 注入拦截次数，按 layer（l1/l2）打标 |
| `agentmesh.agent.token.cost` | Counter | Token 费用，按 tenant / agent / model 三维度拆分，对齐 `token_costs` 表 |
| `agentmesh.agent.budget.exceeded` | Counter | Agent 预算超限次数（§4.7） |

### 7.5 Langfuse v4 接入约束

> Langfuse v4 采用 **observations-first** 数据模型。Langfuse Cloud 的 v4 切换日为 **2026-11-16**；自建部署由自己控制节奏，但 SDK 与摄取路径必须一次性对齐。

| 项 | 约束 |
|----|------|
| 数据模型 | 以 observation 为核心；trace 级 evaluator 迁到 observation target，legacy dataset evaluator 迁到 experiment target |
| Python SDK | ≥ **4.7.0**（低于此版本摄取最多延迟 15 分钟） |
| JS / TS SDK | ≥ **5.4.0** |
| 自定义摄取 | 迁到 v4 的 OTLP/HTTP path，禁止继续使用 legacy ingestion |
| Helm 自建 | chart **v1 → v2**（内置 ClickHouse 需同步升级），否则无法升 v4；v3 安全补丁至 2027-01 |
| Span 映射 | `GENERATION` → LLM 节点、`TOOL` → MCP / Skill 调用、`RETRIEVER` → Qdrant 检索；统一由 Spring AI Observation 产生，经 **Spring Boot 4 OTel starter** 导出，单一 AI 栈零旁路埋点（R6 / R8） |
| 关联 | observation 上写 `trace_id` / `tenant_id`，与 §7.4 的 `agentmesh.*` 指标通过 `trace_id` 关联 |
| 迁移顺序 | 升 SDK → 切 OTLP 摄取 → 迁 evaluator / export → 最后升 chart；legacy / dual-write 模式允许分步灰度 |

> 版本与 SDK 门槛同步登记在 [§16.2](#162-工具链与可观测组件基线（非锁定）)；切换当日（2026-11-16）需在预发环境跑一次全链路 Trace 校验。

### 7.6 OTLP 配置与 Collector 拓扑

Spring Boot 4.2.x 的 OTLP 导出统一走 **`spring-boot-starter-opentelemetry`（当前 GA，R8）**，属性在 `management.otlp.*`（跨 minor 升级时按 §16.4 复核属性名）；网关侧 `spring.reactor.context-propagation=auto` 打开 Reactor 上下文传播，保证 SCG → 编排服务 → MCP 调用的 TraceId 全链路贯通：

```yaml
# application-prod.yml（端点按环境由 ConfigMap / Vault 注入，禁止硬编码）
spring:
  reactor:
    context-propagation: auto        # 网关 → 编排 → MCP 全链路 TraceId（R8）
management:
  otlp:
    tracing:
      endpoint: http://otel-collector:4318/v1/traces
      transport: http
    metrics:
      export:
        url: http://otel-collector:4318/v1/metrics
        step: 30s
  observations:
    enable:
      spring.ai: true        # ChatClient / Advisor 自动产出 observation
```

```
Spring AI Observation / Micrometer
        └─ spring-boot-starter-opentelemetry（Boot 4 GA，R8）──OTLP/HTTP──▶ OTel Collector
                                                 ├──▶ Langfuse v4（observations）
                                                 ├──▶ Prometheus（指标）
                                                 └──▶ Loki（结构化日志，经日志桥）
```

> Collector / Prometheus / Grafana / Loki 的精确镜像 tag 见 [§16.2](#162-工具链与可观测组件基线（非锁定）)；链路与指标通过 `trace_id` 关联，SLO 定义见 §7.3。

### 7.7 评估闭环与费用归因

```
Langfuse v4 observations → 按 tenant / 工作流抽样 → RAGAS 评估
    → 对比基线（faithfulness / answer_relevancy / context_precision）
    → 劣化告警 → 自动回流到 eval 数据集 → 提示词 GitOps 触发新一轮评估
```

| 项 | 规范 |
|----|------|
| 抽样 | 生产 trace 按 `tenant_id` 分层抽样，避免头部租户淹没长尾 |
| 费用归因 | Session 维度聚合 Token 费用，按 tenant / agent / model 拆分，写入 `token_costs` 与 `agentmesh.agent.token.cost` |
| 重试 trace | 每次重试生成独立 span，避免耗时与费用统计失真（配合 §4.7 幂等 `Idempotency-Key`） |
| 劣化告警 | 指标跌破基线阈值自动创建 Sev-1 Issue 并附 Langfuse trace 链接，接入《开发流程》§12 门禁 |
| 压缩影响 | `agentmesh.context.compressions` 与答案质量指标关联，评估压缩策略对 faithfulness 的影响（§4.4） |
| 单一栈归因 | 按 Spring AI Observation 的 invocationId 聚合一次调用全事件，挂到 Langfuse span 做「慢在检索 / 模型 / 工具 / 网络」归因；**不再存在第二套框架埋点**，观测统一走 Spring AI Observation + Spring Boot 4 OTel starter（R6 / R8，§2.1 / §7.6） |

### 7.8 部署档可观测差异

> 三部署档统一 stdout / OTel 路径；Dev-Local 走终端 stdout，不建独立日志体系（非部署）。

| 项 | Dev-Local（本机运行，非部署） | Dep-B / Dep-C / Dep-D（三部署档） |
|----|---------------------------|-----------------------------------|
| 日志 | 终端 stdout/stderr | **输出 stdout/stderr**，由 journald / 容器运行时 / OTel Collector 采集 |
| OTel | 本机 Collector | DaemonSet（节点级）+ Gateway（聚合）双模式 |
| Langfuse | 本地 OTLP endpoint | 走 Ingress；v4 SDK 门槛与 observations-first 模型不变（§7.5） |
| 备份 | 不要求 | K8s CronJob / systemd 定时任务 → 对象存储 WORM |
| 故障演练 | 不要求（非部署） | Chaos Mesh 多节点 + 云厂商故障注入 |

---

## 8. AI 工程化

### 8.1 LLM Eval 流水线

```
提示词版本 → 测试数据集 → 批量推理 → RAGAS 评估
    → 指标对比（faithfulness, answer_relevancy, context_precision）
    → 合格 → 自动发布到生产提示词版本
    → 不合格 → 标记需人工审核
```

### 8.2 提示词 GitOps

- 提示词模板存储在 Git 仓库（`prompts/` 目录）
- 变更通过 PR 审核 → CI 自动运行 eval → 合并后自动发布
- 运行时通过 `prompt_versions` 表按版本加载

### 8.3 Agent 自进化反馈环

```
用户反馈（👍/👎/修正）→ 反馈队列 → 定期触发
    → Few-shot 示例自动更新
    → 成功案例自动提取为 RAG 知识库文档
    → 向量化存入 Qdrant
```

> **语义缓存自动更新**：高频问题（可选语义缓存相似度 > 0.95 命中时）的成功答案直接写入会话级语义缓存，命中后不再触发 LLM 推理；缓存 key 带 `tenant_id + model + prompt_hash`，提示词 / 知识库变更时按前缀失效。与 §4.7 `AgentBudget`、§5.5 缓存边界、§7.7 费用归因形成「降本 → 可观测」闭环。

### 8.4 Python 3.15 评估子系统

```python
# eval/ragas_eval/evaluate.py
"""Python 3.15 评估脚本 — 显式 encoding 规范"""

import json
from ragas import evaluate
from ragas.metrics import faithfulness, answer_relevancy

# ✅ 所有文件 IO 显式 encoding
def load_testset(path: str) -> list[dict]:
    with open(path, encoding="utf-8") as f:
        return json.load(f)

def run_evaluation(testset_path: str, output_path: str):
    testset = load_testset(testset_path)
    result = evaluate(dataset=testset, metrics=[faithfulness, answer_relevancy])

    with open(output_path, "w", encoding="utf-8") as f:
        json.dump(result.to_dict(), f, ensure_ascii=False, indent=2)

if __name__ == "__main__":
    run_evaluation(
        "eval/datasets/test_v2.json",
        "eval/results/eval_v2_result.json"
    )
```

**Python 3.15 适配要点**：

| 变更 | 说明 | 规范 |
|------|------|------|
| 默认 UTF-8 | `open()` / subprocess text 默认 UTF-8 | 所有 IO 仍显式写 `encoding="utf-8"` |
| lazy import | 软关键字，不全局开启 | 仅 CLI 工具顶层用 `lazy import xxx` |
| JIT | 实验性，opt-in | 评估脚本不依赖，需 benchmark 才加 `PYTHON_JIT=1` |
| C 扩展 | numpy/pandas 需 cp315 wheel | CI 提前验证，锁版本 |

---

## 9. 插件扩展系统

### 9.1 三类插件与分级隔离

| 类型 | 用途 | 隔离档 | 生命周期 |
|------|------|--------|----------|
| MCP Server | 工具调用（搜索、计算、API） | L1 / L2 | 平台管理启停 |
| Skill | 自定义逻辑（代码执行） | L1 / L2（默认）、**L3（第三方不可信）** | 按需加载执行 |
| A2A Agent | 外部 Agent 通信 | L2 进程隔离 + 网络策略 | 注册发现 |

#### 9.1.1 为什么必须分级

JDK 24 起 JEP 486 **永久禁用了 SecurityManager**，且该 JEP 明确声明「**不提供替代方案，特别是沙箱 Java 代码的能力**」。因此 JPMS ModuleLayer + ClassLoader 只能做包封装与 Metaspace 回收，**拦不住 `FileInputStream` / `Runtime.exec` / 反射**。对不可信代码必须依靠进程边界或能力模型隔离。

| 隔离档 | 适用对象 | 机制 | 强度 |
|--------|----------|------|------|
| **L1 浅沙箱** | 平台自带 / 内部可信 Skill、MCP Server | JPMS ModuleLayer + 自定义 ClassLoader + 字节码校验 + 资源配额 | 包级封装，不防恶意代码 |
| **L2 进程沙箱** | 部门级插件、A2A 外部 Agent | 独立 Worker JVM + 受限 systemd 服务账号 / Linux 低权用户 + Job Object / cgroup 限额 + 网络白名单 | OS 进程边界 |
| **L3 深沙箱** | 第三方 ISV / 社区不可信 Skill | **Wasm + WASI 能力模型**（Endive 纯 JVM 运行时），显式授予 host function | 线性内存 + 对象能力，默认无文件系统 / 网络 |

#### 9.1.2 统一执行抽象

```java
/** 业务代码只依赖此接口，不感知背后是 JVM、进程还是 Wasm */
public interface SandboxExecutor {
    SandboxResult execute(PluginPackage pkg, SandboxInput input, ResourceQuota quota);
}

@Component
class JvmSandboxExecutor     implements SandboxExecutor { /* L1：ModuleLayer，Phase 1-5 默认 */ }
@Component
class ProcessSandboxExecutor implements SandboxExecutor { /* L2：Worker JVM，Phase 3 起 */ }
@Component
class WasmSandboxExecutor    implements SandboxExecutor { /* L3：Endive，Phase 8 起 */ }
```

**运行时选择策略**：`plugin.json` 中声明 `sandboxLevel: L1|L2|L3` 与 `publisher: internal|verified|community`；平台对 `community` 来源强制提升到 L3，忽略其自声明档位。

#### 9.1.3 落地节奏

| 阶段 | 默认隔离 | 说明 |
|------|----------|------|
| Phase 1-5（MVP） | L1 / L2 | Wasm 不强依赖，避免早期被运行时生态绑住 |
| Phase 8（插件市场开放） | 第三方强制 L3 | Wasm 成为不可信代码的默认档 |
| Phase 8+ | L3 可切换引擎 | 通过 WebAssembly4J 统一 API 在 Endive / Wasmtime / GraalWasm 间切换，接口不变 |

> **Wasm 不删除**：它从「Skill 的默认隔离」调整为「高级隔离档」，既保留能力模型带来的最强隔离，又不让 MVP 阶段强依赖尚未完全稳定的 Java 绑定生态。

### 9.2 插件加载架构

```java
// JPMS 模块层隔离（进阶方案）
public class PluginModuleLoader {
    public PluginModule load(Path pluginJar, String pluginId) {
        ModuleFinder finder = ModuleFinder.of(pluginJar);
        Configuration config = ModuleLayer.boot().configuration()
            .resolve(finder, ModuleFinder.ofSystem(), Set.of(pluginId));

        ModuleLayer layer = ModuleLayer.boot().defineModules(
            config, name -> new PluginClassLoader(name, pluginJar));

        ServiceLoader<McpPlugin> loader =
            ServiceLoader.load(layer, McpPlugin.class);
        McpPlugin plugin = loader.findFirst()
            .orElseThrow(() -> new PluginLoadException("No plugin entry found"));

        return new PluginModule(pluginId, layer, plugin);
    }
}
```

### 9.3 插件市场

- 插件包存储于 MinIO
- 安装时校验 Ed25519 数字签名
- 兼容性矩阵：声明 `minPlatformVersion`
- 自动化扫描：OWASP Dependency-Check + SpotBugs

### 9.4 资源配额

```java
public class PluginResourceManager {
    private final Map<String, Semaphore> quotas = new ConcurrentHashMap<>();

    public <T> T executeWithQuota(String pluginId, Supplier<T> task) {
        Semaphore sem = quotas.computeIfAbsent(
            pluginId, id -> new Semaphore(getQuota(id)));
        if (!sem.tryAcquire(1, 5, TimeUnit.SECONDS)) {
            throw new PluginOverloadedException(pluginId);
        }
        try {
            return task.get();
        } finally {
            sem.release();
        }
    }
}
```

### 9.5 L3 Wasm 运行时选型

| 候选 | 版本 | 判定 |
|------|------|------|
| **Endive（原 Chicory，Bytecode Alliance 托管）** | **1.0 GA** | **默认**。纯 Java、零原生依赖、跨发行版 / 容器行为一致，无需分发原生库；坐标 `run.endive`，包名 `run.endive.*` |
| Wasmtime Java 绑定 | 跟随最新正式版（§16.2） | **不采用**：需随平台分发原生 `.so`，破坏 glibc/musl 一致性（C6）；仅保留为历史对照 |
| GraalWasm / WAMR | 跟随最新正式版（§16.2） | 通过 WebAssembly4J 统一 API 作为可选 provider，不进入主链路 |

> **Endive 1.0 已利用的稳定特性（GA，无 flag）**：解释器执行、解释器 SIMD、WasmGC 主机集成（`applyWithRefs` / `CallResult` / `WasmStruct.builder()` / `WasmArray.builder()`，GC 对象由 JVM 堆统一管理）、尾调用优化、`wasip1` capability 注入；L3 隔离用例增加一条「解释器 SIMD + WasmGC host 边界」冒烟，验收点登记于 [§16.5](#165-稳定新特性利用矩阵阻断门禁)。
>
> **明确禁用的实验特性（本轮修正）**：**Redline / Cranelift 原生编译器**在 Endive 1.0 中仍为「in the works / experimental」，**未进主线、未 GA**，其「接近 Rust/Wasmtime 级性能」不得写入性能承诺；Java 25 的 Panama FFM 是平台 final API，但不等于 Endive 的原生编译路径已 GA。L3 性能预算按**纯 JVM 解释器实测**设定，配额与超时见 §9.4 / §9.6。Redline 转正后须经 §16.6 `version-drift` + §16.7 组件级 GA 复核、重新过三零门禁，方可评估启用。
>
> **回退线（§16.7）**：若 Endive 任一必需能力未 GA，则回退到 Chicory 稳定线（`com.dylibso.chicory`），并按官方迁移指南改回包名；当前 1.0 已 GA，回退线仅作预案，不进依赖。

**WASI 能力声明**：L3 Skill 在 `plugin.json` 中声明所需 capability（如 `clock`、`random`、`http:allowlist`），平台按最小权限注入 host function；未声明的能力在实例化时不可见。Wasm 模块安装时同样校验 Ed25519 签名（见 [§9.3](#93-插件市场)）。**WASI Preview 1 是规范名称（`wasip1`，已稳定），不属于预览 API**。
### 9.6 配额传递链

`plugin.json` → `PluginResourceManager`（§9.4）→ `SandboxExecutor`（§9.1.2）三段必须串起来，避免「信号量配额」与「`ResourceQuota` 参数」各自生效、互不感知：

```java
/** 装饰器：把 plugin.json 声明的配额解析后注入具体 SandboxExecutor */
@Component
public class QuotaAwareSandboxExecutor implements SandboxExecutor {
    private final Map<SandboxLevel, SandboxExecutor> delegates;
    private final PluginResourceManager quotas;

    @Override
    public SandboxResult execute(PluginPackage pkg, SandboxInput input, ResourceQuota ignored) {
        ResourceQuota quota = quotas.resolve(pkg.pluginId());   // CPU / 内存 / 并发 / 超时
        return quotas.executeWithQuota(pkg.pluginId(),
            () -> delegates.get(pkg.sandboxLevel()).execute(pkg, input, quota));
    }
}
```

传递链：`plugin.json`（`sandboxLevel` + `resources`）→ `PluginResourceManager.resolve()` 生成 `ResourceQuota` → `QuotaAwareSandboxExecutor` 获取信号量并透传 → `JvmSandboxExecutor` / `ProcessSandboxExecutor` / `WasmSandboxExecutor` 在各自边界内执行（L1 校验字节码、L2 用 cgroup、L3 注入 WASI capability）。

> 《开发流程》§8.5 的「资源配额测试」针对这一整条链验证，而非只测其中一段；CI 用例需覆盖「配额耗尽 → `PluginOverloadedException` → 连接 / 进程正确回收」。

---

## 10. 多租户设计

> 企业级平台必须支持多租户隔离。AgentMesh 采用**混合隔离**策略，兼顾成本与安全性。

### 10.1 隔离维度

| 层级 | 隔离方式 | 说明 |
|------|----------|------|
| 数据层 | PostgreSQL 按 `tenant_id` 分区 + Row Level Security | 低成本、易维护，共享数据库 |
| 缓存 / 共享状态层 | 全档 Redis Key 前缀 `tenant:{id}:*` + ACL 分类 + PG RLS | 逻辑隔离，配合 ACL 限制跨租户访问 |
| 向量库 | Qdrant 按 collection 命名空间隔离 | 每租户独立 collection 或 payload filter |
| 插件层 | 插件实例按租户授权 | 同一插件可被多租户共享，权限由 ABAC 控制 |
| 计算层 | 共享 Orchestrator 实例 + 线程级限流 | 无租户专属实例，靠配额隔离 |

### 10.2 RLS 示例

```sql
-- 为 audit_logs 启用行级安全
ALTER TABLE audit_logs ENABLE ROW LEVEL SECURITY;

CREATE POLICY tenant_isolation ON audit_logs
    USING (tenant_id = current_setting('app.current_tenant', true)::UUID);
```

### 10.3 租户上下文传递

通过 `ScopedValue`（JDK 25 已由 JEP 506 **最终化**）在虚拟线程间传递租户 ID，配合 Hibernate `StatementInspector` 自动注入 `tenant_id` 查询条件。

```java
/** 租户上下文工具类：统一收口 ScopedValue 的读写 */
public final class TenantContext {
    private TenantContext() {}
    public static final ScopedValue<UUID> TENANT_ID = ScopedValue.newInstance();

    public static UUID current() {
        return TENANT_ID.orElseThrow(() -> new IllegalStateException("tenant context missing"));
    }
    public static <T> T runAs(UUID tenantId, Callable<T> task) throws Exception {
        return ScopedValue.where(TENANT_ID, tenantId).call(task);
    }
}

/** 网关过滤器：请求入口绑定 ScopedValue；作用域内的虚拟线程子任务自动继承 */
@Component
public class TenantBindingFilter implements Filter {
    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain) throws Exception {
        UUID tenantId = resolveFromJwt((HttpServletRequest) req);
        ScopedValue.where(TenantContext.TENANT_ID, tenantId).call(chain::doFilter);
    }
}
```

**关键：把 `ScopedValue` 落到数据库会话**——只设 `ScopedValue` 而不写 `app.current_tenant`，§10.2 的 RLS 会拿到 NULL，导致**全部查询被拒**：

```java
/** 从连接池 borrow 时写入 session 级 GUC；连接归还时 RESET，防止连接复用串租户 */
@Component
public class TenantAwareDataSource implements DataSource {
    private final HikariDataSource delegate;

    @Override
    public Connection getConnection() throws SQLException {
        Connection c = delegate.getConnection();
        try (var st = c.createStatement()) {
            st.execute("SET app.current_tenant = '" + TenantContext.current() + "'");
        }
        return new ResetOnCloseConnection(c);   // close() 时执行 RESET app.current_tenant
    }
    // 其余 DataSource 方法委托 delegate
}
```

**Spring AI 当前 GA 多租户防串租户强制项（R2 重构后）**：会话模型统一由 **Spring AI 2.1.x 当前 GA 的 Session Memory API（Session API）** 承接，自建 `SessionPort` **仅作 PG 持久化适配层**（不自造会话模型），每个会话事件必须显式绑定租户级 `tenant_id + workflow_id + session_id`，禁止跨租户复用；语义缓存经 `SemanticCacheScopeResolver` 按租户 scope 隔离（缓存只在同 scope 请求间共享）。已废弃的 `ChatMemory` / `JdbcChatMemoryRepository` / `MessageChatMemoryAdvisor` / `DEFAULT_CONVERSATION_ID` 一律禁用（§1.4 原则 11）。该约束由《开发流程》§4.3 预提交钩子与 §6.3 门禁静态检查，缺失即拒绝合并。

| 层 | 实现 | 职责 |
|----|------|------|
| 应用入口 | `TenantBindingFilter`（上） | `ScopedValue` 绑定租户，虚拟线程 / 子任务自动继承 |
| 连接 borrow | `TenantAwareDataSource` | `SET app.current_tenant`，归还时 `RESET` |
| 查询兜底 | Hibernate `StatementInspector` | 对漏写 `tenant_id` 的 SQL 自动注入条件 |
| 数据库兜底 | §10.2 RLS（`current_setting(..., true)`） | 最后一道阻断 |

> 三层优先级：`StatementInspector`（开发期兜底）→ 连接级 GUC（运行时传值）→ RLS（数据库最终阻断），三者必须同时存在。集成测试需覆盖「两个租户交替请求 + 连接复用」场景，断言无跨租户数据返回；用例登记在《开发流程》§7.3。
>
> **云档注记**：托管 PostgreSQL（RDS / 云 PG）上 RLS 与 `SET LOCAL app.current_tenant` 一般可用，但须确认实例参数组与连接池（如 PgBouncer transaction pooling 下 session 级 GUC 会失效，需改用 `SET LOCAL` + 事务级绑定）；`verify-cloud` job 必须包含该用例。


---

## 11. 高可用与灾备

### 11.1 组件高可用方案

| 组件 | 高可用方案 | 灾备 RPO / RTO |
|------|-----------|---------------|
| PostgreSQL | Patroni 主从 + 异步/同步流复制 | RPO < 5min / RTO < 10min |
| Redis | Cluster 模式 + AOF | RPO < 1min / RTO < 5min |
| Kafka | 3 节点 + 副本因子 3 | RPO = 0 / RTO < 5min |
| Orchestrator | ≥ 2 实例 + Spring Cloud Gateway / Ingress 负载均衡 | 无状态，秒级恢复 |
| Qdrant | 分布式多分片 | RPO < 5min / RTO < 10min |
| MinIO | 纠删码模式（EC 6+3，**仅适用于分布式 ≥ 9 节点**；单机 / 小规模 本机运行形态用单盘 + 定期备份，见 §3.1） | RPO < 15min / RTO < 30min |

### 11.2 备份策略

| 数据 | 频率 | 保留期 | 存储 |
|------|------|--------|------|
| PostgreSQL | 每日全量 + 持续 WAL 归档 | 30 天 | MinIO |
| Redis | 每日 RDB + AOF | 7 天 | 本地 + MinIO |
| 审计日志 | 不可变归档 | 3 年（合规要求） | MinIO（WORM） |
| 插件包 | 永久 | — | MinIO |

### 11.3 故障演练

每季度执行一次故障注入演练，按部署形态分两条路径：

| 部署档 | 工具 | 用例 |
|--------|------|------|
| **Dev-Local（Arch 本机，运行档）** | bash 演练脚本 `deploy/dev/chaos.sh` | `kill $(cat /tmp/agentmesh-bootRun.pid)` 停编排服务（非部署、不承诺自愈）、`docker compose stop` 停依赖容器、`SIGTERM + 超时 SIGKILL` 验证插件进程树无残留、磁盘写满（验证告警与降级）、容器 `mem_limit` 打满（验证 `MaxRAMPercentage` 与按需 `docker compose stop`） |
| Dep-B / Dep-C / Dep-D | Chaos Mesh（0.1% 流量起步）+ 云厂商故障注入 | 数据库主节点宕机（自动 failover）、Kafka 单节点失联（副本重建）、Orchestrator 实例 OOM（网关 / Ingress 摘除）、可用区故障 |

> **本轮修正**：删除已废弃的 NLB 流量切换用例，本机 Dev-Local 非部署、不演练流量切换。各档演练报告都归档到审计证据包；Dev-Local 路径的冒烟用例随 `verify-arch` 每次 PR 执行。

### 11.4 Arch 本机运行形态（非部署、非生产）与升档路径

§11.1 的 Patroni / Redis Cluster / Chaos Mesh 属于多节点语境；**Dev-Local 是单台 Arch 本机运行档，仅开发 / 运行、非部署、非生产（C2），不承诺 99.9% 多节点 HA、不承担生产流量**。本机档按下表落地：

| 组件 | 本机运行档措施 | 故障检测 / 恢复 |
|------|-----------------|-----------------|
| Orchestrator | `./gradlew bootRun` / IDE 断点调试；`server.shutdown=graceful` drain | `/actuator/health` 自检；崩了手动重跑，不要求自愈 |
| 依赖容器 | `compose.dev.yml` 按需 `up -d --wait` / `down`；`mem_limit` 限额（或 systemd 用户单元 `MemoryMax=`、不 `enable`） | `docker compose ps` + `probe.sh` |
| 电源与会话 | 无开机自启要求；重启后按需重新 `init-dev.sh` | 无 SLO、无每日备份要求 |
| 状态与备份 | 状态外置到 PostgreSQL / MinIO 容器，主机无状态；**备份由部署档承接** | §11.2 频率仅适用于 Dep-B/C/D |
| 配置一致性 | `compose.dev.yml` / `application-dev.yml` / `deploy/.env` 全部纳入 Git，禁止本机手改 | `agentmesh-policy` 校验下限与零预览 |

**升档路径**：需要 99.9% / 多实例 / 跨可用区或**任何生产流量**时，按 C7 顺序升到 Dep-B（Linux 原生 + systemd + Redis 8）、Dep-C（Docker）或 Dep-D（云 K8s + 托管组件），由 §11.1 的多节点方案承接；升档映射为「本机容器依赖 → 服务器 systemd 原生 / 容器镜像 / 云托管组件、按需启停 → `enable --now` 常驻、终端日志 → OTel / journald」。本机运行档始终保留为默认开发 + 运行基线，不因升档而废弃。

> SLO 按 §7.3 分档：本机运行档**不承诺 SLO**；99.9% 自 Dep-B 起。


---

## 12. 开发规范

> 本节定义**规范本身**；规范的执行与检查见《开发流程》§4。

### 12.1 Java 25 编码规范

> **JEP 状态对齐（JDK 25 LTS，零预览）**：虚拟线程（JEP 444）、`synchronized` 无 pinning（JEP 491）、`ScopedValue`（JEP 506，JDK 25 最终化）、ZGC 分代均为 **final 稳定特性**；`StructuredTaskScope`（JEP 505 第五预览）、Stable Values（JEP 502 预览）、原始类型模式（JEP 507 预览）、Vector API（JEP 508 孵化器）全部**禁用**。编译 / 测试 / 运行参数中不得出现 `--enable-preview`（§1.4 原则 11）。

```java
@Service
public class AgentTaskService {
    // ✅ 虚拟线程：I/O 密集型（MCP 调用、DB 查询、HTTP）一任务一线程
    private final ExecutorService virtualExecutor =
        Executors.newVirtualThreadPerTaskExecutor();       // JDK 25 final，非预览

    public CompletableFuture<TaskResult> submitTask(Task task) {
        return CompletableFuture.supplyAsync(() -> executeTask(task), virtualExecutor);
    }
}

// ✅ ScopedValue（JDK 25 已 final）替代 ThreadLocal 传递 trace / tenant 上下文
static final ScopedValue<TraceContext> TRACE_CONTEXT = ScopedValue.newInstance();

public void handleRequest(Request req) {
    ScopedValue.where(TRACE_CONTEXT, new TraceContext(req.traceId()))
        .run(() -> process(req));
}

// ✅ Supervisor 分派子 Agent：用 final API 实现「任一失败即取消其余」
Response dispatch(Request req) {
    ExecutorService pool = Executors.newVirtualThreadPerTaskExecutor();
    try (pool) {
        CompletableFuture<User>  user  = CompletableFuture.supplyAsync(() -> findUser(req.userId()), pool);
        CompletableFuture<Order> order = CompletableFuture.supplyAsync(() -> fetchOrder(req.orderId()), pool);
        CompletableFuture.allOf(user, order).orTimeout(5, TimeUnit.SECONDS)
            .exceptionally(e -> { user.cancel(true); order.cancel(true); return null; });
        return new Response(user.join(), order.join());
    }
}
```

**禁止清单（按 JDK 25 LTS 实际行为修订）**：

| 项 | 规范 | 说明 |
|----|------|------|
| ❌ **任何预览 / 实验 / incubating API 或 flag** | 全局禁令，命中即拒绝合并 | `--enable-preview`、`--experimental-*`、JEP 505 / 502 / 507 / 508、`@Beta` 一律禁用；扫描见《开发流程》§4.3 / §6.3 |
| ❌ 长时间 CPU 密集计算放进虚拟线程 | 改投固定大小平台线程池 | 虚拟线程在纯计算期间不会 unmount，占住载体线程 |
| ❌ `ThreadLocal` 传递大对象 / 跨请求上下文 | 用 `ScopedValue` | 虚拟线程数量极大时 ThreadLocal 的内存与清理成本高 |
| ❌ 池化虚拟线程 | 一任务一线程，用完即弃 | 虚拟线程设计上不需要池 |
| ❌ 在 `@Transactional` 方法内 fork 子任务 | 子任务只读、join 后父线程写 | 虚拟线程不继承 ThreadLocal，事务上下文会丢 |
| ⚠️ `synchronized` | **不再禁止**，但 I/O 密集路径优先 `ReentrantLock` / 无锁结构 | JEP 491 已消除 pinning；仍建议减少监视器竞争以获得更可预测的调度 |
| ✅ `record` / `sealed class` | 工作流定义、状态机节点、工具结果统一用不可变载体 | — |

> 项目内并发编排统一为「虚拟线程池 + `CompletableFuture` + 协作式取消」（§4.7 `AgentCancellation`、本节 `dispatch`）；**不存在第二套并发模型，也不等待任何预览 API 定稿后迁移**。

### 12.2 TypeScript 7 编码规范

```typescript
@NodeConfig({
  category: 'ai-agent',
  inputs: ['context', 'prompt'],
  outputs: ['result']
})
export class PlannerNode extends BaseNode {
  async execute(input: NodeInput): Promise<NodeOutput> {
    using tracer = new SpanTracker('planner.execute');
    tracer.addEvent('task_received', { size: input.tasks.length });

    if (input.context?.type === 'compressed') {
      return this.handleCompressed(input.context);
    }
    return this.handleFull(input.context);
  }
}
```

> **TS 7 说明**：TypeScript 7 是编译器与语言服务的 **Go 原生移植**（全量构建约 8–12× 提速、内存更低），并非语言语法的大改版。因其**编译器 API 尚未以旧形态提供**，依赖该 API 的 `vue-tsc` / 类型化 lint 规则暂走 **TS 6 bridge 双线**：`tsc --noEmit` 负责类型检查提速， lint / 框架工具留在 6.x，7.1 API 就绪后合并（在 §16.5 登记，不算「没用满」）。规范重点：启用 `strict` + `noUncheckedIndexedAccess`、用 `using` 管理资源、利用类型收窄；类型检查与 Vite 8 构建分离执行。

### 12.3 Python 3.15 编码规范

```python
# 所有文本 IO 显式 encoding
with open("config.json", encoding="utf-8") as f:
    config = json.load(f)

# subprocess 显式 encoding
result = subprocess.run(
    ["python", "eval.py"],
    capture_output=True,
    text=True,
    encoding="utf-8"
)

# 零预览 / 零实验 flag：统一使用标准 import（PEP 810 lazy import 需 -X 开关，本项目不启用）
import ragas
import datasets
```

> **Python 3.15 版本要点**：PEP 686 默认 UTF-8（仍要求显式写 `encoding`）、PEP 814 `frozendict`、PEP 799 `profiling` / Tachyon 采样分析器。**PEP 810 `lazy import` 依赖 `-X lazy_imports` 实验开关，本项目不启用**（零预览禁令），全部使用标准 import；如未来转正再评估。评估子系统独立容器化，用 `uv.lock` 锁定 `cp315` wheel。

---

## 13. CI/CD 与构建

### 13.1 Gradle 构建

```kotlin
java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
        vendor = JvmVendorSpec.ADOPTIUM
    }
}

// 零预览硬约束：编译 / 测试 / 运行参数一律不注入任何预览 flag（由 checkNoPreview 统一校验）
tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

/** 统一门禁：agentmesh-policy 约定插件（build-logic/ + policy/*.rego），五条规则集一次跑完（§16.8） */
tasks.register<Exec>("agentmeshPolicy") {
    dependsOn("classes", "jdeprscanAll")
    commandLine("python", "tools/agentmesh_policy.py",
        "--rules", "baseline,no-preview,no-deprecated,feature-adoption,spring-official",
        "--scan", "backend", "frontend", "deploy", ".github/workflows", "Dockerfile",
        "--baseline", "policy/version-baseline.yml", "--fail-on-missing-evidence")
}
// 旧名 checkVersionBaseline / checkNoPreview / checkDeprecated / checkFeatureAdoption /
// checkSpringOfficialAdoption 仅作规则 ID 别名，不再注册独立 task 或独立 CI job（§16.8）

/** 扫描 JDK 25 废弃 API（由 agentmeshPolicy 的 no-deprecated 规则复用） */
tasks.register<Exec>("jdeprscanAll") {
    dependsOn("classes")
    commandLine("jdeprscan", "--release", "25",
        "--class-path", sourceSets["main"].runtimeClasspath.asPath,
        "io.agentmesh")
}

// 跨平台 Docker 构建：镜像标签锁 git-sha，禁止 :latest 浮动标签
val gitSha = providers.exec { commandLine("git", "rev-parse", "--short", "HEAD") }
    .standardOutput.asText.get().trim()
tasks.register("buildDockerImage") {
    dependsOn("bootJar")
    doLast {
        val dockerContext = file("src/main/docker")
        copy {
            from(tasks.getByName("bootJar").outputs.files.singleFile)
            into(dockerContext)
        }
        exec {
            workingDir = dockerContext
            // 全档 Linux，统一 sh -c，不再按 OS 分支
            commandLine = listOf("sh", "-c", "docker build -t agentmesh:$gitSha .")
        }
    }
}
```

> **门禁收敛（§16.8）**：`agentmeshPolicy` / `jdeprscanAll` 定义在 `build-logic/` 约定插件（`backend/build.gradle.kts` 只 `apply` 插件），规则集为 `baseline`（组件级 GA / 回退线 / 兼容下限 / 官方 advisory 安全下限 / 非 `latest` / 三档 `git-sha` 同源**硬断言**）、`no-preview`（含 `tsgo`、Endive Redline、Kotlin Experimental、Next `experimental.*`）、`no-deprecated`（`jdeprscan` + ESLint deprecation + `spring-boot-properties-migrator` + 官方 codemod）、`feature-adoption`（§16.5 矩阵声明未启用即失败）、`spring-official`（R6–R9 五项 GA 替换 + 零预发布组件坐标）。扫描范围：源码 / 构建配置 / workflow / Dockerfile / `deploy/**`，不扫 `docs/**`。《开发流程》§4.3 预提交钩子、§6.2 PR 门禁、§9 发布前校验调用同一入口；**全部构建、启动、CI 配置不得出现 `--enable-preview`**，§3.1 本机容器 / §3.2 本机运行 / §3.3 systemd / §13.2 CI 与本节同源。

### 13.2 CI 矩阵

```yaml
# CI 门禁按 §1.3.2 三档顺序分阶段转阻断；verify-arch 全程阻断；**门禁已收敛为 verify-policy 单一入口 + version-drift 常驻**（§16.8）
jobs:
  verify-arch:                       # 前置：Dev-Local 本机运行，全程阻断 job 之一
    runs-on: archlinux
    steps:
      - uses: actions/setup-java@v4
        with: { java-version: '25', distribution: 'temurin' }
      - uses: actions/setup-node@v4
        with: { node-version: '26' }
      - run: sh <(curl -sSfL https://get.pnpm.io/install.sh)      # pnpm 12 standalone
      - run: pnpm install --frozen-lockfile
      - run: ./gradlew build integrationTest --no-daemon
      - run: pnpm -r type-check
      - run: pnpm -r test --coverage
      - run: pnpm -r build
      - run: bash deploy/dev/init-dev.sh                  # 容器依赖拉起 + bootRun 冒烟 + probe.sh 探活
      - run: ./gradlew agentmeshPolicy --no-daemon
      # agentmeshPolicy 校验：DEPLOY_PROFILE 三档齐全、组件级 GA / 回退线、兼容下限、三零、特性用满、非 :latest、三档 git-sha 同源（硬断言）

  verify-linux:                         # ① Dep-B：Phase 4 起阻断
    runs-on: ubuntu-latest
    steps:
      - uses: actions/setup-java@v4
        with: { java-version: '25', distribution: 'temurin' }
      - run: ./gradlew build --no-daemon
      - run: ./gradlew agentmeshPolicy --no-daemon               # 同一规则集在 Linux 侧同样生效
      - run: bash deploy/linux/install.sh --dry-run             # systemd 单元渲染 + 优雅停机校验
      - run: ./gradlew integrationTest --no-daemon

  verify-docker:                        # ② Dep-C：Phase 6 起阻断
    runs-on: ubuntu-latest
    steps:
      - uses: docker/setup-qemu-action@v3
      - uses: docker/setup-buildx-action@v3
      - run: docker buildx build --platform linux/amd64,linux/arm64 --push -t ghcr.io/agentmesh/orchestrator:${{ github.sha }} .
      - run: docker buildx imagetools inspect ghcr.io/agentmesh/orchestrator:${{ github.sha }}
      - run: docker compose -f deploy/portable/compose.linux.yml up -d --wait
      - run: docker compose -f deploy/portable/compose.linux.yml ps
      - run: syft ghcr.io/agentmesh/orchestrator@${{ steps.build.outputs.digest }} -o cyclonedx-json > sbom.cdx.json
      - run: trivy image --exit-code 1 --severity HIGH,CRITICAL ghcr.io/agentmesh/orchestrator@${{ steps.build.outputs.digest }}
      - run: cosign sign --yes ghcr.io/agentmesh/orchestrator@${{ steps.build.outputs.digest }}
      - run: cosign attest --yes --predicate sbom.cdx.json --type cyclonedx ghcr.io/agentmesh/orchestrator@${{ steps.build.outputs.digest }}
      - run: sh <(curl -sSfL https://get.pnpm.io/install.sh)      # 前端 CI 用 install.sh
      - run: pnpm install --frozen-lockfile && pnpm -r type-check && pnpm -r build

  verify-cloud:                         # ③ Dep-D：Phase 9 / GA 门禁阻断
    runs-on: ubuntu-latest
    steps:
      - run: kind create cluster                                  # 或 k3d
      - run: helm install agentmesh deploy/portable/charts/agentmesh -f deploy/portable/charts/agentmesh/values-prod.yaml
      - run: kubectl rollout status deploy/agentmesh-orchestrator --timeout=180s
      - run: kubectl apply -k deploy/portable/kustomize/overlays/prod
      - run: cosign verify --certificate-oidc-issuer https://token.actions.githubusercontent.com ghcr.io/agentmesh/orchestrator@${{ steps.build.outputs.digest }}
      - run: kubectl apply -f deploy/portable/argocd/applicationset.yaml && argocd app diff agentmesh-prod
      # 五家云逐家 smoke：ACK / TKE / CCE / EKS / AKS + values-{cloud}.yaml overlay（§3.5）
      # External Secrets（含阿里云 KMS / 华为云 DEW）/ KEDA ScaledObject / 同源 ABI 断言生效检查；GA 前在按量临时云资源跑端到端

  eval-tests:

    strategy:
      matrix:
        os: [archlinux, ubuntu-latest]
        python: [3.15]
    runs-on: ${{ matrix.os }}
    steps:
      - uses: astral-sh/setup-uv@v5
      - run: uv python install 3.15
      - run: uv pip install -r eval/requirements.lock.txt
      - run: pytest eval/tests -q --cov=eval --cov-report=xml
```

> **门禁语义（§16.8 收敛后）**：`verify-arch` + **`verify-policy`** + **`version-drift`** **全程阻断**合并与打 tag；`verify-linux` / `verify-docker` / `verify-cloud` 按阶段转阻断，GA 前三部署档 + 五家云逐家 smoke 必须全绿。三档 manifest 引用的制品 `git-sha` 一致性由软告警**升级为硬阻断**，同源 ABI + 配置 key 集合一致性由 `tools/assert_same_git_sha.sh` 硬校验（§3.6）。Linux / Docker / 云验证全部前移到 `ubuntu-latest` + 按量临时云资源；本机只跑 Dev-Local。**所有 job 都调用同一个 `agentmesh-policy` 规则集**：JDK 主线 25 LTS、Node 主线 26 LTS，预览 / 实验 flag 与未 GA 组件零容忍。


**统一门禁 job（§16.8；替代原 verify-features / verify-deprecations / verify-spring-official 三个独立 job）**：

```yaml
  verify-policy:                        # 全程阻断：单一入口，五条规则集一次跑完
    runs-on: ubuntu-latest
    steps:
      - run: ./gradlew agentmeshPolicy --no-daemon
      # 规则集：baseline（GA 列车 / 下限 / 非 latest / 三档 git-sha 同源）
      #       + no-preview（零预览 / 零实验，含 tsgo、Redline、Kotlin Experimental、Next experimental.*）
      #       + no-deprecated（jdeprscan / ESLint deprecation / spring-boot-properties-migrator / 官方 codemod）
      #       + feature-adoption（§16.5 矩阵：声明未启用即失败）
      #       + spring-official（R6–R9 五项 GA 替换 + 零预发布组件坐标）
      - run: bash tools/assert_same_git_sha.sh    # 同源 ABI + 配置 key 集合硬断言
      - run: bash tools/assert_no_deprecated.sh   # §1.4 原则 11 禁用清单逐项 grep
      - run: bash tools/assert_features.sh       # 虚拟线程 / Session API / ToolCallback / Jackson 3 /
                                                  # pgvector HNSW+iterative scan / proxy.ts / tsc 双线 /
                                                  # uuidv7() / Temporal / 授权服务器模块 / OTel starter /
                                                  # Spring AI 单一栈 / Modulith

  version-drift:                         # 每周 + 每次 PR：官方渠道 GA / LTS 漂移检测（§16.6 / §16.7）
    runs-on: ubuntu-latest
    steps:
      - run: bash tools/version_drift.sh --feed official --fail-on-minor-behind --check-ga-fallback
      # 只信官方 release feed / endoflife 数据；第三方滞后快照不进基线
      # 低于官方 advisory 安全下限、目标大版本未 GA、或落后一个 GA minor → 自动开 chore(deps) PR 并阻断

  verify-cloud:                          # 五家云逐家 smoke（按量临时资源，GA 前跑，见 §3.5 / §2.3 门③）
    strategy:
      matrix: { cloud: [ack, tke, cce, eks, aks] }
    steps:
      - run: helm install agentmesh deploy/portable/charts/agentmesh -f deploy/portable/values-${{ matrix.cloud }}.yaml
      - run: kubectl rollout status deploy/agentmesh-orchestrator
      - run: bash tools/assert_cloud_overlay.sh ${{ matrix.cloud }}   # 逐家核对 pgvector / Redis·Valkey 版本天花板
      - run: bash tools/assert_same_git_sha.sh    # 同源 ABI + 配置 key 集合一致性（硬断言）
```

> `verify-arch` 全程阻断；`verify-linux` / `verify-docker` / `verify-cloud` 按 §1.3.2 阶段转阻断；`verify-policy` / `version-drift` **全程阻断**。五家云 smoke 覆盖 §3.5 逐家矩阵与 `values-{cloud}.yaml` overlay，GA 前必须全绿。CI「文档链接校验」job 的锚点清单随 §16.7–16.9 新增小节同批更新，清单统一维护在 `policy/anchors.json`。

### 13.3 Native Image 构建


> **明确禁用（不交付）** — 本节标题保留仅为锚点兼容；正文取代原「jar + native-image 双格式」承诺。

| 项 | 决策 |
|----|------|
| 状态 | **GraalVM Native Image / Spring Boot AOT 不作为交付形态**；仓库不引入 `graalvmNative` 插件、不产出 `orchestrator.exe` 或 Linux native 二进制 |
| 禁用原因 | ① Spring Boot 4.2.x 的 AOT / Native Image 组合仍非 GA，且原生构建曾依赖 `--enable-preview`，与 §1.4 原则 11「禁止一切预览 / 实验特性」直接冲突；② AOT 在**构建期冻结 active profile**，native 镜像不能靠运行时 `SPRING_PROFILES_ACTIVE` 切档，三档部署需按档构建多份二进制，与「同一 `git-sha`、同一份 jar」的交付契约矛盾；③ 插件反射密集，reachability metadata 维护成本高 |
| 主产物（收敛后） | `orchestrator.jar`（三部署档同源）+ Dep-B 的 systemd 单元 + Dep-C/D 的 OCI 镜像（`distroless:nonroot` + JVM 基础镜像）；统一用 JVM 镜像，不做平台绑定二进制；Dev-Local 不产制品 |
| 性能替代 | 用 Java 25 LTS **虚拟线程 + ZGC + `spring.threads.virtual.enabled=true`** 换取吞吐与低停顿；容器镜像分层 jar + BuildKit 缓存加快冷启动，足以覆盖 K8s 弹性伸缩需求（§3.1 / §2.1 / §16.5） |
| 未来评估条件 | **不设未来评估、不等待任何预览 / 实验特性转正**；项目不因某组件 GA 化而自动重新启用 Native Image / AOT。如确需变更，须另行修订三份文档并经 Tech Lead 评审，且仍须满足三零硬约束与「三档同源制品」契约（§1.3 / §1.4 / 《开发流程》§9.4） |
| 门禁 | `checkNoPreview` / CI 扫描命中 `graalvmNative`、`nativeCompile`、`--enable-preview`、`RuntimeHintsRegistrar` 即拒绝合并（docs 中的禁用说明除外） |

> 影响评估：Dev-Local 用 `bootRun`、Dep-B 用 systemd 跑 jar、Dep-C/D 一直用 JVM 基础镜像，禁用 native-image **无功能损失、无架构倒退**。


---

## 14. 里程碑规划（15 周）

| Phase | 周次 | 内容 | 对应场景（详见《应用场景》） |
|-------|------|------|---------------------------|
| 1: 基础框架 | W1-2 | Spring Boot + Java 骨架、PostgreSQL 18 + pgvector 集成 + **R1 `SharedStatePort` 单一实现**（全档 Redis 8，`AccelerationCachePort` 可选）+ **R2 / R6 启动** + **R7 授权服务器模块 / R8 OTel starter 引入** | — |
| 2: 编排引擎 | W3-4 | StateGraph + Supervisor + 虚拟线程并发 + **R2 Session API / R6 单一 AI 栈收敛完成** + **R3 显式 `ToolCallback` 启动** | 智能业务场景基础能力 |
| 3: MCP 协议 | W5-6 | MCP Java SDK + 插件 L1 隔离（版本见 §16）+ **R3 MCP Streamable HTTP 全量** | 客服、工单、线索清洗等工具调用场景 |
| 4: A2A 通信 | W7 | A2A Java SDK + 熔断 / 重试（版本见 §16） | 跨组织协同场景 |
| 5: 可视化 | W8-9 | Next.js 画布 + React Flow + TypeScript + **R4 前半（`proxy.ts` / Cache Components / Biome·Oxlint 规则等价）** | 低代码开发场景 |
| 6: 安全治理 | W10 | ABAC + 注入检测 + 审计分区 + **R7 DPoP / Token Exchange 验收** | 合规风控场景 |
| 7: AI 工程化 | W11 | LLM Eval + 提示词版本化 + Python 评估子系统 | AI 工程化场景 |
| 8: 插件市场 | W12 | 签名 + 市场 UI + 资源配额 + **沙箱分级 L1/L2/L3（Wasm 落地，Endive 纯 JVM 解释器）** | 插件生态场景 |
| 9: 可观测性 | W13 | OTel + Langfuse + SLO + **R8 OTel starter 收口** | — |
| 10: 部署优化 | W14 | 三部署档交付收口：Dep-B Linux 服务器 → Dep-C Docker → Dep-D 云/K8s；GitOps、签名、跨档回滚；**R4 后半（TS 7 `tsc` / TS 6 bridge 切换，须先过 §16.7 回退线验收）** | 多租户与高可用 |
| 11: 发布 | W15 | 文档、性能测试、混沌工程验证、三部署档门禁全绿 + **R5 / R9 收口 + §16.5 矩阵全项断言** | — |

**三部署档开发顺序（强制，与 §1.3.2 一致）**：

| 顺序 | 部署档 | 里程碑 | 解锁条件（写入《开发流程》§10 验收表） |
|:---:|:---:|--------|--------------------------------------|
| 前置 | **Dev-Local Arch 本机（运行档，非部署）** | Phase 1–3（W1–6） | `verify-arch` / `verify-policy` 全绿；`bootRun` + `pnpm dev` + `compose.dev.yml` 依赖可运行冒烟、**16GB 标准流程无 OOM**、不产制品、无签名回滚门禁 |
| ① | **Dep-B Linux 服务器** | Phase 4–5（W7–9） | 前置运行冒烟通过；`verify-linux` 转阻断；CI `ubuntu-latest` 原生 systemd（零 Docker）+ 优雅停机 + PG 18/pgvector 扩展 + Redis 8 接入 + 同源 ABI 断言通过 |
| ② | **Dep-C Docker** | Phase 6–8（W10–12） | ① 验收通过；`verify-docker` 转阻断；多架构镜像、compose 全栈、cosign 签名与 SBOM 通过 |
| ③ | **Dep-D 云服务器** | Phase 9–11（W13–15） | ② 验收通过；`verify-cloud` 转 GA 门禁阻断；Helm/ArgoCD/External Secrets/KEDA + **五家云（ACK/TKE/CCE/EKS/AKS）逐家 smoke + 版本天花板核对** |

> 顺序是**里程碑解锁关系**，不要求每个 PR 串行等待三档；前一档验收通过才进入下一档开发。

**大型重构排期（R1–R9；接受破坏性改动，按「收益 / 风险」重排，逐项写进《开发流程》§10 解锁条件）**：

| 档 | 重构 | 收益 / 风险 | 排期 | 解锁条件（流程 §10） |
|:---:|---|---|---|---|
| **先做**（高收益 / 低风险） | **R1** 拆 `SharedStatePort` 单一 `RedisCache` + `AccelerationCachePort`（NoOp 默认），删 Caffeine 分档 | 消除双实现，测试面立减 | **Phase 1 前完成** | 全档单一实现断言全绿；无 Caffeine 残留；共享状态用例一次覆盖三档 |
| **先做** | **R2** 会话迁 Spring AI 2.1.x Session API（`SessionAdvisors.session()` + `JdbcSessionRepository` PG dialect），删 `ChatMemory` 全家桶 | 废弃特性 3.0 移除，越早越省 | **Phase 1–2** | `no-deprecated` 规则零命中；会话租户绑定 + 事件溯源用例全绿 |
| **先做** | **R6** AI 编排收敛到 Spring AI 2.1.x 单一栈，删 LangChain4j | 双栈维护成本与三零扫描面同步下降 | **Phase 1–2** | 源码 / 构建配置 / lock 文件零 `dev.langchain4j.*`；决策 / 本地推理 / RAG 三类用例单一栈回归 |
| **再做**（高收益 / 中风险） | **R7** OAuth 2.1 → Spring Security 7 内置授权服务器模块（DPoP / Token Exchange） | 减少自研量 | Phase 1–2 引入，**Phase 6 验收** | 授权码 / DPoP / Token Exchange 用例全绿；零第三方 IdP 协议栈残留 |
| **再做** | **R8** 埋点 → `spring-boot-starter-opentelemetry` + `spring.reactor.context-propagation=auto` | 全链路 TraceId | Phase 1 引入，**Phase 9 收口** | SCG → 编排 → MCP TraceId 贯通；span 覆盖率 100% |
| **再做** | **R3** 显式 `ToolCallback` Bean + `ToolCallingAdvisor`，MCP 全量 Streamable HTTP | 已移除 API 静默失效 | **Phase 2–3** | 工具注册静态检查通过；MCP 集成用例全绿 |
| **再做** | **R4** `middleware.ts` → `proxy.ts`、Cache Components 稳定开关、Biome/Oxlint 规则等价、**TS 7 `tsc` / TS 6 bridge 双线** | 废弃文件名 + 编译器 API 边界 | **Phase 5 + Phase 10**（编译器切换须先过 §16.7 GA 回退线验收） | `no-deprecated` 零命中；零实验 flag；双线类型检查一致性基准登记 §16.5 |
| **最后**（需先有回退线） | **R5** OpenAPI 3.1 → 生成 TS 客户端 + JSpecify 空安全 | 消除手写 DTO 漂移（可选） | **Phase 10–11** | 生成物与手写 DTO 零差异；前后端契约用例全绿 |
| **最后** | **R9** Spring Modulith 业务模块结构校验（**不替代** JPMS `ModuleLayer` 沙箱） | 增量治理 | **Phase 11 收口** | `ApplicationModules.verify()` 全绿；L1/L2/L3 沙箱用例零回归 |

> **落地顺序（只做三件事时的优先级，§16.9）**：① 先建 `version-drift` + `agentmesh-policy` 统一门禁（把「最新稳定 / 零预览」变成 CI 事实）；② 再砍中间件（pgvector 替代默认 Qdrant、SCG 保持默认）；③ 先落 R1 / R2 / R6 三项低风险重构。R5 / R9 与 TS 7 编译器切换放到回退线验收之后，避免「声明了却没在源码启用」或踩未 GA 特性。全部 R1–R9 均为**已 GA 正式列车**，不含任何预览 / 实验 / 废弃 / 未 GA 预发布组件；每项在《开发流程》§10 验收表与 §16.5 矩阵有对应解锁行与 CI 断言。

---

## 15. 风险与应对

| 风险 | 影响 | 应对 |
|------|------|------|
| JDK 25 新特性稳定性 | 虚拟线程/ScopedValue 行为变化 | CI 多版本验证；关键路径加集成测试 |
| 滚动发行版依赖漂移 | Arch `pacman -Syu` 后个别工具链大版本跳变 | 只要求主版本 ≥ §16 兼容下限；容器 / 服务器用官方渠道独立跟随，CI `verify-arch` 每次校验下限 |
| 依赖容器内存 | 多容器并发占用 | `compose.dev.yml` 的 `mem_limit` + `docker compose stop` 按需停依赖 + `MaxRAMPercentage=40` + 本地模型错峰（§3.1） |
| 进程树销毁差异 | MCP 插件残留 | 统一 `SIGTERM` + 超时 `SIGKILL` |
| Python 3.15 C 扩展 | numpy 等无 cp315 wheel | CI 提前验证，锁兼容版本 |
| Spring Boot 跨 minor 升级 | 跟随最新 GA，属性名 / BOM 组合可能变更 | 升级前跑 `spring-boot-properties-migrator` 清零 error/warning，再 CI 双跑回归（§16.4） |
| 云厂商锁定 | 迁移困难 | Spring Cloud 抽象层，所有云服务可替换 |
| 多租户数据泄漏 | 租户间数据越权 | RLS + `tenant_id` 强制注入 + 渗透测试 |
| 预览 / 实验 / 废弃特性回潮 | 误用 `--enable-preview`、JEP 505 / 502 / 507 / 508、`node:ffi`、Vite 实验模式、Spring AOT、`ChatMemory` 全家桶、`middleware.ts` 等 | §1.4 原则 11 三零禁令；`checkNoPreview` + `checkDeprecated` + 预提交钩子 + CI grep 拦截，命中即拒；并发统一用 `CompletableFuture` + 虚拟线程池（§4.7 / §12.1） |
| Node 26 原生模块 ABI | 老原生插件编译目标不匹配 | CI 用 Node 26 LTS 跑全依赖树；镜像用 `node:26-bookworm-slim`，发布期固化 digest |
| Wasm 运行时绑定 | 原生 `.so` 分发增加跨发行版部署复杂度 | L3 默认用纯 JVM 的 Endive；Wasmtime Java 仅作可选档 |
| **Dev-Local 非生产边界** | 本机档被用于对外演示 / UAT / 生产流量会违反 C2 约束 | 文档与 CI 明确 Dev-Local 仅开发 / 演示；对外与生产流量走 Dep-B/C/D（§1.3.1 / §11.4） |
| **本机 Redis 语义验证** | 全档 Redis 8，ACL / Stream / 跨实例限流语义需覆盖 | Dev-Local 由 `compose.dev.yml` 起 Redis 容器即可验证；`verify-arch` 断言 6379 由本机 Redis 容器提供；CI 追加同源 ABI 用例 |
| **16GB 内存单机** | 依赖容器 + IDE + 本地模型同时拉满会 OOM | `MaxRAMPercentage=40`、`docker compose stop` 按需停依赖、本地模型错峰（§3.1） |
| pnpm 12 构建脚本审批 | `strictDepBuilds` 默认开启，未审批依赖直接 `ERR_PNPM_IGNORED_BUILDS` 让 `init-dev.sh` 挂 | `pnpm-workspace.yaml` 显式 `allowBuilds`；`minimumReleaseAge` 纳入供应链策略（§2.5） |
| Native Image（已禁用） | 依赖 Spring AOT / GraalVM 非 GA 组合，与零预览禁令、三部署档同源制品契约冲突 | §13.3 明确禁用；主产物为 jar；三部署档统一 JVM 镜像；性能由虚拟线程 + ZGC + 分层 jar 承接 |
| 云部署成本与账号 | 常驻云集群产生费用 | 验证前移 CI kind/k3d；GA 前用按量临时云资源，不要求开发者本地有云账号（§3.4） |
| 稳定特性声明未启用 | §16.5 矩阵写了特性但源码 / 配置没落地 | `agentmesh-policy:feature-adoption` 阻断验收，声明未启用即失败（§16.5） |
| 版本滞后于官方 GA / LTS | 只写「跟随最新」措辞、无检测机制 | `version-drift` job 每周拉官方 feed，落后一个 GA minor 或低于 advisory 安全下限即开 `chore(deps)` PR 并阻断（§16.6） |
| 云托管引擎版本天花板 | 云 Redis / Valkey 与上游不同轨，误以为版本一致 | §3.5 逐家矩阵写明上限；Dep-D 按 overlay 映射；`SharedStatePort` 不绑定品牌 |
| TS 7 编译器 API 边界 | TS 7.0 不提供稳定 programmatic API（编译器 API 型工具需 TS 6 bridge） | TS 7 原生 `tsc` + TS 6 bridge 双线登记进 §16.5（7.1 稳定 API 未 GA 不采用）；不算「没用满」 |
| musl / Alpine ABI 漂移 | Endive FFM、Node 原生模块在 musl 上行为不一致 | §2.3 统一 glibc 基线，禁用 Alpine 变体；多架构只出 glibc 系 |


### 15.1 组件等效实现预案

> 为前沿组件准备「等效实现」，避免单点阻塞；**不降低任何组件版本、不引入预览特性**。启用任一等效路径需 Tech Lead 评审并登记到本表与 §16.2。

| 组件 | 默认 / 等效实现 | 切换成本 / 触发条件 |
|------|----------------|---------------------|
| **Redis 8（全档默认；Dep-D 按 §3.5 逐家 overlay 映射）** | **Valkey 9.x**（BSD-3，RESP 兼容） | 经 `SharedStatePort` 换连接串即可；AWS ElastiCache 的 Redis OSS 冻结在 7.1、新集群引导 Valkey 9.1，故云档优先 Valkey 9；二者不混用同一实例（RDB / Stream key 不完全互通，§3.5） |
| Endive（L3 默认 Wasm 运行时） | 经 WebAssembly4J 统一 API 切到 Wasmtime / GraalWasm | `SandboxExecutor` 接口不变，仅换 provider |
| **APISIX 3.x + etcd（Dep-C/D 可选边缘层）** | 默认仅 SCG；公网大流量 / AI 网关需求时启用 | `deploy/portable/compose.apisix.yml` 独立 profile，SCG 退居应用内网关，职责不重叠（§2.4） |
| **Spring Cloud Gateway（2026.0.x GA 列车） GA 列车** | 云网关 / Ingress（Dep-D） | 路由与限流语义由 §2.4.1 一致性用例保证；不引入任何过渡代理 |
| MinIO | 云厂商 S3（AWS S3 / Azure Blob / 腾讯云 COS），经 S3 兼容接口 | 改 endpoint / 凭据，不动业务代码 |
| Qdrant | pgvector（**仅应急路径，不进 §16 基线**）/ Milvus（> 1 亿向量，Dep-C/D 可选） | `VectorStoreAdapter` 换实现，接口不变（§5.5） |
| Kafka | Redis Streams（仅单机 / MVP 应急） | Topic 模型需映射 |
| Langfuse Cloud v4 | 自建 v4（Helm chart v2 + ClickHouse）+ OTel Collector | 数据模型不变，仅换 endpoint |
| **Spring 官方 GA 组件（授权服务器 / Session Memory API / OTel starter / Modulith / 单一 AI 栈）** | **不设等效替换**，全部收敛到官方单一实现 | 自研 StateGraph 维持不动；未 GA 预发布组件一律禁入，不进等效预案 |

> **等效 / 可选预案**：APISIX + etcd 作为 Dep-C/D 可选边缘层保留；Windows RESP 兼容层、Caffeine 实现、`ChatMemory` 全家桶均不采用（后两者为 R1/R2 清理对象）；**LangChain4j 辅助栈、自研 OAuth 逻辑、手工 OTel 装配、未 GA 编排组件均不设等效预案**（R6–R8 清理对象，§2.1 替换边界）；Dev-Local 用 Arch `extra` 源的 Docker 起依赖（非部署）；Dep-B 保持零 Docker，Dep-C/D 容器底座按 §3.3.1 独立维护。

---

## 16. 版本策略与兼容基线

> **策略声明**：项目**不锁定精确补丁号**，跟随各项目当前最新正式版 / LTS 大版本，由 §16.6 的 `version-drift` CI job + 官方渠道 + 安全下限保证。本章不是「精确版本号表」，而是**大版本线 + 兼容下限 + 安全下限（引用官方 advisory 编号）+ 官方渠道 + 三零约束 + 稳定特性利用门禁**的策略表。**可复现性**由 lock 文件（`gradle.lockfile` / `pnpm-lock.yaml` / `uv.lock` / `requirements.lock.txt`）与**发布期镜像 digest 固化**保证；§16.5 的 `checkFeatureAdoption` 保证稳定特性「用满」，§1.4 原则 11 的 `checkNoPreview` + `checkDeprecated` 保证零预览 / 零实验 / 零废弃。其余章节不重复硬编码版本。

### 16.1 主运行时与大版本线

| 组件 | 大版本线 | 兼容下限 / 约束 | 官方渠道（按档位） |
|------|----------|-----------------|-------------------|
| JDK | **Eclipse Temurin 25 LTS**（全档统一，删 Microsoft Build 分支） | Java 25 final 特性：虚拟线程（无 synchronized pinning）、`ScopedValue`（JEP 506 final）、FFM API final、Stream Gatherers、Class-File API final、分代 ZGC；`StructuredTaskScope`（JEP 505）与 `runWhere/callWhere/getWhere`（已移除）禁用 | Dev-Local：AUR `jdk25-temurin` + `archlinux-java`；Dep-B：Adoptium 官方 APT/YUM 源或官方 tarball；Dep-C/D：`eclipse-temurin:25-jdk` / 云厂商 Temurin·Corretto 25 基础镜像 |
| Spring Boot | 4.2.x（当前 GA，2026-11-19） | 随 BOM 管理；`spring.threads.virtual.enabled=true` 显式开启；**`spring-boot-starter-opentelemetry`（GA）统一埋点出口，`spring.reactor.context-propagation=auto`** | Maven Central / 当前 GA BOM |
| Spring Framework | 7.x | 随 Boot BOM | 同上 |
| Spring Cloud / SCG | **2026.0.x（Paddington，2026-11-20 GA）/ SCG 随列车** | **仅 GA**；RC / Milestone / SNAPSHOT 禁入；安全下限引用官方 advisory（含 SCG CVE-2026-59425~59428 一轮修复） | `spring-cloud-dependencies` BOM |
| Spring AI | 2.1.x（2026-11-20 GA，与 Boot 当前 GA 同批升级，**唯一 AI 编排栈**） | **Session Memory API（Session API）为推荐会话模型**：`SessionAdvisors.session()` / `SessionRecallTools` / `JdbcSessionRepository` PG dialect；`ChatMemory` 全家桶自 2.1.0 起废弃、3.0.0 移除；`ToolCallConfirmationPolicy` / `requiresConfirmation`、`spring.ai.tools.limits.*`、`VectorStore.upsert()` / `similaritySearch(float[], SearchRequest)`、`GuardrailRefusal` 均为 GA；零 LangChain4j | 当前 GA BOM |
| Spring Security | 7.x（随 Boot 4 / Framework 7 当前 GA） | 内置 `spring-security-oauth2-authorization-server` 模块承载 OAuth 2.1；DPoP / Token Exchange 为 GA 特性；零第三方 IdP 协议栈 | 当前 GA BOM |
| Spring Modulith | 当前 GA | 编排服务模块结构校验 / 依赖红线 / 模块级集成测试；不替代 JPMS `ModuleLayer` 沙箱 | 当前 GA BOM |
| MCP Java SDK / A2A Java SDK | 2.x / 1.x 当前 GA 大版本线（精确解析见 lock） | 协议版本对照见 §17.4 | 各项目 Releases |
| Kotlin（Worker DSL） | 2.4.0（2026-07-14 GA）起 | 与 Gradle 自带 Kotlin DSL 为两个独立坐标；**仅 Stable 特性**（§4.6 分级表），Experimental 清单禁用 | Gradle version catalog |
| PostgreSQL | 18 | `uuidv7()` / 异步 I/O；认证禁 MD5 | 容器 / 发行版源 / 云 RDS |
| Redis / Valkey | **Redis 8（全档默认；开源当前 GA 8.10）/ Dep-D 按 §3.5 逐家 overlay 映射**（Valkey 9.1 / Azure Managed Redis / 国内云 Redis） | RESP3、ACL 分类、Stream；Valkey 9.2 RC 禁用；二者不混用同一实例（§3.5 版本天花板） | 容器 / 原生 / 云托管 |
| Kafka | 4.x（KRaft-only） | 无 ZooKeeper；`CooperativeStickyAssignor` | 容器 / 原生 `.sh` / 云 Kafka |
| pgvector（默认向量后端） | **0.8.7（2026-10-01 GA）** | HNSW / IVFFlat、`halfvec`、binary quantization、iterative index scans；自托管安全下限 ≥ 0.8.7；云托管天花板逐家登记（§3.5） | PG 扩展包 / 云托管 PG |
| Qdrant（可选性能档） | 1.20 起 | 原生 BM25 / TurboQuant / Gridstore；`enforce_internal_auth`；仅 `--profile vector-qdrant` 或云性能档启用 | 容器 / 官方二进制 / Qdrant Cloud |
| Next.js / React | 16 / 19 当前 GA | **React Compiler 稳定但默认关闭，须 `reactCompiler: true` 显式启用**；`cacheComponents` 为稳定显式开关（Next 17 才成默认）；`experimental.agentUpgrade` / `agentFeedback` / Build Adapters alpha 禁用；跨租户缓存泄露安全下限引用官方 advisory 编号 | `pnpm-lock.yaml` |
| TypeScript | **7.0（2026-07-08 GA）** | Go 原生编译器，**命令仍为 `tsc`**；`tsgo` / `@typescript/native-preview` 为预览期包名，禁用；7.0 无稳定 programmatic API，编译器 API 型工具走 TS 6 bridge（`@typescript/typescript6` / `tsc6`）；`strict` + `noUncheckedIndexedAccess` | `pnpm-lock.yaml` |
| Node.js | **26 LTS**（2026-10-28 起 Active LTS） | `>=26 <27`；`Temporal`（TC39 Stage 4 / ES2026）替代 `Date`；`node:ffi` 禁用 | `nvm` / `node:26-bookworm-slim` |
| Vite / Vitest | 8 / 5.x（当前 GA） | 不启用实验 flag | `pnpm-lock.yaml` |
| Python | 3.15（2026-10-09 final） | 标准 import，不启用 PEP 810 / `-X lazy_imports` | `uv.lock`（`cp315` wheel） |
| Wasm 运行时 | Endive 1.0（纯 JVM，GA） | 零原生 `.so`；解释器 + SIMD + WasmGC 主机集成；**Redline/Cranelift 实验编译器禁用**；回退线为 Chicory 稳定线（预案） | Maven Central（`run.endive`） |
| Gradle | 9 | `toolchain` 声明 JDK 25；`dependencyLocking` | wrapper |
| pnpm | 12 | `packageManager` 记大版本线，精确解析以 lock 为准 | standalone `install.sh` |
| OS（Dev-Local） | **Arch Linux（滚动）** | 本机仅开发 + 运行，非部署 | `pacman` / AUR / `yay` |
| OS（Dep-B） | Ubuntu LTS 等服务器发行版 | 原生 systemd，零 Docker | 发行版官方源 |
| Dep-C / Dep-D | Docker Engine / 托管 K8s | 多架构 OCI；ACK / TKE / CCE / EKS / AKS | 云厂商 |

> **跟随最新的落地口径（机制见 §16.6 / §16.7）**：`yay -Syu` / `pacman -Syu` 把本机 Temurin 滚到 Adoptium 最新 25 LTS 补丁；服务器走 Adoptium 官方仓库；容器与云用大版本 tag 并在**发布时记录 digest**；`version-drift` job 每周比对官方 feed，落后一个 GA minor、目标大版本未 GA、或低于安全下限即自动开 `chore(deps)` PR 并阻断。**组件级 GA 判定以官方 release feed 为准，文档写死的版本号不作为依据**。升级走常规 CI 回归，**不做锁定日补丁号复核**。安全下限引用**官方 advisory 编号**；`Langfuse Python SDK ≥4.7 / JS·TS SDK ≥5.4` 一类协议门槛保留。

### 16.2 工具链与可观测组件基线（非锁定）

| 分组 | 组件 | 基线与约束 |
|------|------|----------------------|
| 可观测 | **Langfuse v4** | observations-first；自建需 Helm chart **v2**（含 ClickHouse 升级）；自定义摄取迁 v4 OTLP/HTTP path |
| 可观测 SDK | Langfuse **Python SDK ≥ 4.7 / JS·TS SDK ≥ 5.4** | 低于门槛摄取最多延迟 15 分钟（**兼容下限，保留**） |
| 可观测 | OpenTelemetry Collector / Prometheus / Grafana / Loki | 大版本 tag，由 `deploy/observability/.env` 固定；发布期固化 digest |
| 前端 | Zustand / TanStack Query / React Compiler / Tailwind CSS / @xyflow/react / Vitest 5.x / Playwright | `pnpm-lock.yaml` 锁定解析结果 |
| 构建 | JaCoCo（支持 Java 25）/ Codecov / SpotBugs / Spotless / google-java-format / ruff / pyright | Gradle / pnpm / uv lock 文件锁定 |
| 测试 | Testcontainers / JUnit 5 / pytest / pytest-cov / Flyway / pg_partman | lock 文件 + 大版本镜像 tag |
| 评估 | RAGAS / pytest / **uv** / OWASP Top 10 LLM 攻击集 | `uv.lock` + `requirements.lock.txt` 双锁；CI 预检 `cp315` wheel |
| 安全 | OPA / Vault / OWASP Dependency-Check / pnpm audit / pip-audit / git-secrets / cosign / syft / Trivy / Kyverno | 跟随最新 GA，扫描结果纳入《开发流程》§6 门禁 |
| 运维 | Patroni / KEDA / Chaos Mesh / K8s / Helm / ArgoCD / External Secrets Operator | 大版本 tag；Dep-B 用 systemd；Dep-D 用 Helm/GitOps；**etcd / APISIX 仅 Dep-C/D 可选 profile** |
| 工具链 | uv / Git ≥ 2.40 / **pnpm 12** / Docker Buildx（Dep-C/D） | 记大版本线；本机 Docker 由 Arch `extra` 源提供；`agentmesh-policy` 校验下限而非补丁号 |
| 沙箱运行时 | **Endive 1.0**（纯 JVM Wasm，L3 默认） | 解释器 SIMD / WasmGC 主机集成无 flag 生效；**Redline/Cranelift 实验禁用**；`SandboxExecutor` 接口不变（§9.5） |
| 网关 | **Spring Cloud Gateway（2026.0.x GA 列车）** + APISIX 3.x 可选边缘 | BOM 锁 GA 列车 + 官方 advisory 安全下限，`agentmesh-policy:baseline` 断言无 `M` / `RC` / `SNAPSHOT` |
| 共享状态抽象 | **`SharedStatePort` = Spring Data Redis（全档唯一实现，Dep-D 按 §3.5 overlay 换连接串）/ `AccelerationCachePort`（NoOp 默认 / Redis 可选）/ `SessionPort`（Session API 承接模型 + PG 仅作持久化）** | 接口与实现分离；精确解析版本由 `gradle.lockfile` 锁定 |
| Spring 官方 GA 能力（R6–R9） | `spring-security-oauth2-authorization-server` / Spring AI Session Memory API / `spring-boot-starter-opentelemetry` / Spring Modulith / Spring AI 单一栈 | 全部**当前 GA 正式列车**；不写死补丁号，`gradle.lockfile` + 发布期 digest 固化；`checkSpringOfficialAdoption` 逐条断言启用证据，命中 `dev.langchain4j.*` / 预发布模块坐标 / 手工 OTel 装配即失败 |
| 合规 | **`agentmesh-policy`（统一入口：baseline / no-preview / no-deprecated / feature-adoption / spring-official 五条规则集）** | 扫描 `backend` / `frontend` / `deploy` / `.github/workflows` / `Dockerfile`：预览 / 实验 / 废弃 API 与未 GA 组件命中即拒；§16.5 矩阵声明的特性未启用亦拒；不扫 `docs/**`（§16.8） |

> 未写出精确数字的组件，一律以对应 lock 文件与大版本镜像 tag 为准。`package-lock.json` 不得入库；npm 系命令全量替换为 pnpm 12 等价命令。**CI `verify-policy` 检查：非 GA 列车、组件级 GA 回退线、低于兼容下限 / 官方 advisory 安全下限、`:latest` 浮动标签、预览 / 实验 / 废弃 flag、`git-sha` 同源（硬断言）、§16.5 特性启用证据**；发现 `latest` 即失败，但允许 `25` / `26` / `18` 这类大版本 tag。

### 16.3 版本协同约束

> 详见 [§2.5](#25-版本协同约束)。核心：**跟随最新 GA / LTS，用兼容下限 + lock 文件 + digest 固化保证可复现，不钉补丁号**。

1. Spring 生态（Boot 4.2 / Framework 7 / Spring AI 2.1 / Spring Security 7 / Spring Cloud 2026.0.x / Spring Data / Spring Modulith / `spring-boot-starter-opentelemetry`）由当前 GA Boot BOM 统一管理，`dependencyLocking` 开启，禁止传递依赖跨 minor 漂移；**全部为已 GA 正式列车，预发布组件 / 非 GA 列车禁入**
2. Node 侧 `engines >=26 <27` + `packageManager: pnpm@12`（大版本线）+ `.npmrc engine-strict=true`；精确解析版本以 `pnpm-lock.yaml` 为准
3. Python 评估链路 `uv.lock` 锁死，CI 预检 `cp315` wheel
4. 容器镜像用大版本 tag，发布时把 digest 写进制品清单；**晋级只重新打标签，不重新构建**
5. `agentmesh-policy` 五条规则集保持阻断（§16.8）；三零硬约束与「用满稳定特性」门禁均不放宽；组件级 GA 判定见 §16.7
6. 升级走常规 `chore(deps)` PR + CI 回归；由 §16.6 `version-drift` 保证跟随最新 GA / LTS，不做锁定日补丁号复核、不写死补丁号；Spring AI 与 Spring Boot 当前 GA 同批升级；目标大版本未 GA 时走 §16.7 回退线
7. **网关必为 GA 正式实现**：`spring-cloud-dependencies` BOM 锁正式列车，出现 RC / Milestone / SNAPSHOT 即失败（§2.4）
8. **三档制品同一 `git-sha` 同源**；Dev-Local 不产出晋级制品
9. **全档统一 Redis 8**（Dep-D 按 §3.5 逐家 overlay 映射，不做单一「推荐 Valkey 9」），`SharedStatePort` 单一实现、无分档绑定；**默认向量后端 pgvector（PG 18 扩展）**，Qdrant 为可选性能档；`etcd` / `apisix` 仅 Dep-C/D 可选 profile 放开

### 16.4 Spring Boot 升级策略

| 阶段 | 动作 |
|------|------|
| 当前 | 跟随 **4.2.x 当前 GA**；RC / Milestone / SNAPSHOT **一律不进基线、不进任何分支或沙箱模块**，零预发布组件（§1.4 原则 11 / §16.7） |
| 升级时 | `spring-boot-properties-migrator` 的 error/warning 会拦启动，须先清零；复核 `management.otlp.*` 属性与基础镜像变更 |
| 升级方式 | 先小版本补丁 → 再跨 minor；**Spring AI 当前 GA 与 Boot 当前 GA 必须同批升级、不拆 PR**；CI 双跑回归（**当前基线 JAR + 升级候选 JAR**；native 已禁用，见 §13.3）；按《开发流程》§6 门禁执行 |
| Spring Cloud 列车 | 仅随 **2026.0.x GA 正式列车**升级；升级前复核 `spring-cloud-dependencies` BOM 与 Boot 当前 GA 兼容性，并核对该列车修复的 SCG 安全公告；RC / Milestone 一律不进基线（§2.4 / §3.5） |

### 16.5 稳定新特性利用矩阵（阻断门禁）

> **硬约束**：本节是**阻断门禁**，不是登记建议。所有条目均为当前 GA / LTS 正式版的 **final / 稳定**特性，逐项经 `agentmesh-policy:feature-adoption` 校验「已启用」：**矩阵中声明却在源码 / 配置 / CI 断言里找不到「已启用」证据的，按缺失即失败处理**。`no-preview` + `no-deprecated` + `baseline` 规则同步生效，本节不放宽三零禁令。TS 7 编译器 API 未就绪等客观限制须在矩阵内登记「双线方案」，不算未用满；**未 GA 特性（Endive Redline、Kotlin Experimental、Next `experimental.*`、TS 7 预览包名）一律不得进本矩阵**（§16.7）。

| 特性（版本线） | 稳定特性与利用方式 | 落地章节 | CI 断言（`feature-adoption`） | 验收用例 |
|---|---|---|---|---|
| Java 25 LTS | 虚拟线程（JEP 444 final，JEP 491 起 `synchronized` 不再 pin carrier）用于 I/O 密集路径；`ScopedValue`（JEP 506 final）替代 `ThreadLocal` 传租户上下文 / TraceId；**FFM API final / Stream Gatherers / Class-File API final**；分代 ZGC；`CompletableFuture` + `newVirtualThreadPerTaskExecutor()` 协作式取消 | §3.1 / §4.7 / §10.3 / §12.1 | `spring.threads.virtual.enabled=true` 启动日志断言；`ThreadLocal` 静态扫描；`jdeprscan --release 25` 零命中；`runWhere/callWhere/getWhere` 已移除项零命中 | 虚拟线程并发 ≥500/s；租户上下文透传用例 |
| Spring AI 2.1.x（随 Boot 4.2.x） | **Session API 事件溯源**：`SessionAdvisors.session(sessionId)` + `SessionRecallTools.SESSION_ID_CONTEXT_KEY` + `JdbcSessionRepository`（PostgreSQL dialect），`SessionPort` 仅为 PG 适配；**`ToolCallConfirmationPolicy` / `@Tool(requiresConfirmation=true)`**、`spring.ai.tools.limits.*`（每工具 40 / 每轮 150 默认）；**`VectorStore.upsert()` / `similaritySearch(float[], SearchRequest)`** 复用已有向量；`GuardrailRefusal`；显式 `ToolCallback` Bean + `ToolCallingAdvisor`；MCP Streamable HTTP | §2.1 / §4.4 / §5.5 / §9 / §10.3 | Session API 调用点断言；`ChatMemory` 全家桶零命中；工具注册静态检查；Session 租户绑定；`spring.ai.tools.limits.*` 配置断言 | 跨租户会话渗透用例；工具确认 / 限流用例；MCP 工具调用全链路 |
| Spring Boot 4.2.x / Spring Cloud 2026.0.x | **Jackson 3 `JsonMapper`**（禁 Jackson 2 旧包）；JSpecify 空安全全栈标注；模块化分层 jar；`management.otlp.*` 统一导出；`spring.reactor.context-propagation=auto`；**SCG GA 列车 + 官方 advisory 安全下限** | §2.4 / §3.3.1 / §7.6 / §16.1 | 禁 `com.fasterxml.jackson` 旧包；JSpecify 注解覆盖率；BOM 无 RC/Milestone/SNAPSHOT；SCG CVE 修复版本下限 | 序列化回归；OTLP trace 上报用例 |
| Node.js 26 LTS | `Temporal`（TC39 Stage 4 / ES2026）替代 `Date`、`fs.Stats.mtimeInstant`；type stripping 仅可擦除语法（禁 enum / 参数属性 / 运行时 namespace 直接 `node` 跑）；`--experimental-transform-types` / `node:ffi` 禁用 | §4.5 / 流程 §4.4 | `no-restricted-globals: Date`；可擦除语法静态扫描 | 时区无关的时间断言；Node 直跑 TS 冒烟 |
| TypeScript 7.0（Go 原生编译器） | **命令为 `tsc`**（`tsgo` / `@typescript/native-preview` 为预览期包名，禁用）；`--checkers` / `--builders` / `--singleThreaded` 并行度控制；**TS 6 bridge 双线**：编译器 API 型工具走 `@typescript/typescript6` / `tsc6`，7.1 稳定 API 未 GA 不采用；`strict` + `noUncheckedIndexedAccess` | §4.5 / §12.2 / §13.2 | 零预览包名断言；双线版本登记；`tsc --noEmit` 与独立 lint 两条钩子；双线诊断一致性比对 | 类型检查耗时基准；双线结果一致性 |
| Next.js 16 / React 19 当前 GA | **`proxy.ts`**（`middleware.ts` 已移除）；**`cacheComponents: true` + `partialPrefetching` + `use cache`** 为稳定显式开关（不依赖 Next 17 默认）；**React Compiler 稳定配置 `reactCompiler: true` 显式启用**（Next 16 默认关闭，依赖 Babel，编译耗时纳入基准）；Turbopack 稳定构建；`experimental.agentUpgrade` / `agentFeedback` / Build Adapters alpha 禁用 | §4.5 / §14.2 | `middleware.ts` 命中即失败；零 `experimental.*` flag；`reactCompiler` / `cacheComponents` 配置断言 | 跨租户缓存隔离用例；构建耗时 / 产物体积基准 |
| Kotlin 2.4.0 | 仅用 Stable 列表：Context parameters、`@all`、use-site targets 新默认、Explicit backing fields、Stable UUID API、无符号转 `BigInteger`、value class 导出 JS/TS；**Experimental 清单见 §4.6，禁用** | §4.6 | Experimental 特性名 / opt-in 注解静态扫描零命中 | Worker DSL 编译期校验用例 |
| Vite 8 / pnpm 12 当前 GA | Rolldown 统一 bundler、Module Federation 共享 React / React Flow；pnpm 12 `allowBuilds` 审批、`--prod deploy` 裁剪 | §2.1 / §4.5 / §13.1 | CI 记录构建 / 安装耗时基准；lock 文件一致性 | 双包不重复打包；生产目录无 devDependencies |
| PostgreSQL 18 + **pgvector 0.8.7（默认向量后端）** | `uuidv7()` 主键、异步 I/O、skip scan、OAuth 认证（禁 MD5）；**HNSW / IVFFlat 索引、`halfvec` 半精度、`binary_quantize()` + 原向量重排、`hnsw.iterative_scan` 迭代扫描**（解决过滤下召回不足）；PG 全文检索 + RRF 混合检索 | §5.1 / §5.5 / §3.5 | `CREATE EXTENSION vector` 迁移断言；`>=0.8.7` 版本下限；HNSW + iterative scan 配置断言；`pg_upgrade --check` | 主键局部性 / HNSW 召回回归 / 混合检索相关性用例 |
| Redis 8 / 云档逐家映射 | RESP3、ACL `@read` / `@write` 分类审计、Stream 消费组；`RedisAcceleration` 按需启用（默认 NoOp 穿透，不建第二套向量库）；Dep-D 按 §3.5 overlay 映射 Valkey 9.1 / Azure Managed Redis | §5.1 / §5.5 / §4.7 / §3.5 | ACL 静态审计；`SharedStatePort` 单一实现断言；云档 overlay 版本天花板核对 | 分布式锁 / 跨实例限流 / 语义缓存 scope 用例 |
| Qdrant 1.20（**可选性能档**） | 原生 BM25 on 全文 payload 索引、TurboQuant `turbo8/16`、`inline_storage`；仅 `vector-qdrant` profile 启用 | §5.5 / §3.5 | profile 启用登记 + 升级冒烟（签名 + 召回回归） | 混合检索相关性用例；内部 API mTLS 校验 |
| Kafka 4.x / Python 3.15 | KRaft-only（无 ZooKeeper）、增量协作重平衡；Python PEP 686 默认 UTF-8、PEP 814 `frozendict`、PEP 799 Tachyon 采样；**PEP 810 lazy import 实验开关禁用** | §5.1 / §5.4 / §12.3 | 无 ZooKeeper 依赖断言；`-X lazy_imports` 命中即失败；`uv.lock` 锁 `cp315` wheel | Rebalance 停顿基准；评估脚本编码 / 性能分析用例 |
| Spring Cloud Gateway（GA 列车）/ S3 抽象 | SCG 全非阻塞路由 + Resilience4j + Spring Security OIDC（三档同源）；APISIX `ai-proxy` 仅 Dep-C/D 可选边缘；MinIO SDK 统一 S3 API | §2.4 / §5.1 / §3.6 | GA 列车断言；边缘层配额一致性用例 | 网关 claim ↔ `ScopedValue` 上下文一致性；云档换 endpoint 零改动 |
| Gradle 9 / **Endive 1.0** | Java 25 toolchain + `dependencyLocking`；Endive 解释器 SIMD + WasmGC 主机集成（`applyWithRefs` / `CallResult` / `WasmStruct.builder()`），纯 JVM 零 `.so`；**Redline/Cranelift 实验禁用** | §13.1 / §9.5 | 零 Redline 开关 / 坐标断言；L3 SIMD + WasmGC 冒烟 | 跨发行版 / 容器行为一致；L3 性能按解释器实测预算 |
| `compose.dev.yml` + `init-dev.sh` + `probe.sh` | 默认 4 容器（PG 含 pgvector / Kafka / MinIO / Redis）、依赖按需启停、**16GB 标准流程**（`MaxRAMPercentage=40` + ZGC + `mem_limit` + Ollama 错峰）、`ss -lntp` + `curl /actuator/health` + 6379 由 Redis 提供 | §3.1 / §3.2 | `verify-arch` 冒烟；同源 ABI + 配置 key 集合断言；内存画像断言 | 本机一条命令可运行；16GB 内存不 OOM |
| Spring Security 7 授权服务器模块（当前 GA） | `spring-security-oauth2-authorization-server` 内置模块承载 OAuth 2.1 / OIDC；DPoP（RFC 9449）/ Token Exchange（RFC 8693）稳定特性；SCG 过滤器链与 ABAC 共用 `SecurityFilterChain` | §6.1 / §17.4 / R7 | 模块坐标 GA 断言；零自研 OAuth / 第三方 IdP 残留 | 授权码 + DPoP + Token Exchange 全链路；`X-Tenant-Id` claim ↔ `ScopedValue` 一致性 |
| Spring Boot 4 OTel starter（当前 GA） | 统一埋点出口替代手工 `OpenTelemetrySdk` 装配；`spring.reactor.context-propagation=auto` 全链路 TraceId；Langfuse v4 仅作后端保留 | §7.1 / §7.6 / R8 | starter 坐标断言；零手工 `OtlpGrpcSpanExporter` 残留 | SCG → 编排 → MCP TraceId 贯通；span 覆盖率 100% |
| Spring AI 2.1.x 单一栈（R6）/ Spring Modulith（R9） | 删除 LangChain4j 辅助实现；决策级联 / 本地 Ollama / 文档加载由 Advisor 链 + 结构化输出 + Evaluator API / Ollama provider / `RetrievalAugmentationAdvisor` 承接；Modulith 仅做业务模块结构校验，**不替代** JPMS `ModuleLayer` 沙箱 | §2.1 / §9.1 / R6 / R9 | 零 `dev.langchain4j.*`；`ApplicationModules.verify()` 全绿；沙箱隔离用例零回归 | 三类原辅助用例单一栈回归；模块依赖红线用例 |

**Spring 官方 GA 能力替换对照表（§16.5 矩阵交叉索引）**

| # | 替换项 | 影响模块 | 目标 Phase | 三零校验点（阻断） |
|:--:|---|---|---|---|
| 1 | Spring Security 7 内置授权服务器模块 | `a2a-gateway` / SCG 过滤器链 / ABAC | R7：Phase 1–2 引入，Phase 6 验收 | GA 正式列车；DPoP / Token Exchange 为稳定特性 |
| 2 | Spring AI Session Memory API + `SessionPort` 适配 | 编排服务会话层 / PG 迁移 | R2：Phase 1–2 | `ChatMemory` 全家桶零命中（自 2.1.0 废弃） |
| 3 | Spring Boot 4 OTel starter | 编排服务 / 网关 / Collector 拓扑 | R8：Phase 1 引入，Phase 9 收口 | 无实验 exporter；Langfuse v4 后端保留 |
| 4 | 收敛到 Spring AI 2.1.x 单一栈 | `AgentRuntime` / 决策 / 本地推理 / RAG / 观测 | R6：Phase 1–2 | 零 `dev.langchain4j.*`；零废弃工具配置项；零预发布编排组件 |
| 5 | Spring Modulith（增量） | `agent-orchestrator` 业务模块 | R9：**Phase 11 收口** | 不触碰 JPMS `ModuleLayer` / Endive 安全边界 |
| — | **明确不替换 / 不采用** | 前端栈 / Endive Wasm / PG·pgvector·Kafka·Redis·MinIO / SCG / Flyway·Gradle / Langfuse / 自研 StateGraph | — | Spring AI Agent / GraphAgent 等未 GA 预发布组件不进技术栈、不进矩阵、不进里程碑 |

> 每条替换项均由 `agentmesh-policy` 的 `feature-adoption` + `spring-official` 规则双重阻断：声明了却找不到启用证据，或残留非 GA 组件坐标，即失败。

> **三零核对（本轮收紧）**：上表不含任何 preview / experimental / incubating / **deprecated / 已移除** 特性。`StructuredTaskScope`（JEP 505）、JEP 502/507/508、`--enable-preview`、`--experimental-transform-types`、`-X lazy_imports`、`node:ffi`、`experimental.ppr`、Spring AOT / Native Image **全部禁用**；**新增禁用**：`tsgo` / `@typescript/native-preview`、Endive Redline/Cranelift、Kotlin 2.4 Experimental 清单、Next 16 `experimental.agentUpgrade` / `agentFeedback` / Build Adapters alpha、Valkey 9.2 RC、`ScopedValue.runWhere/callWhere/getWhere`。废弃 / 已移除项：`ChatMemory` / `JdbcChatMemoryRepository` / `MessageChatMemoryAdvisor` / `PromptChatMemoryAdvisor` / `DEFAULT_CONVERSATION_ID`、`spring.ai.*.chat.options.model`、`toolNames` / 按 Bean 名解析工具、Jackson 2、`middleware.ts`、ZooKeeper / RocksDB（已清理）一律禁用。`WASI Preview 1` 仅为规范名称（`wasip1` 已稳定），不属于预览 API。**Spring Cloud 2026.0.0-RC 等非 GA 列车一律禁入**；自研 StateGraph 维持不动。

### 16.6 版本漂移与渠道治理

> **定位**：最新 LTS / 正式版的保证机制（§16 的策略执行层，三份文档一致口径）。

> 「跟随最新」不是文档里的一句口号，而是 CI 机制。文档只写**大版本线 + 兼容下限 + 安全下限（引用官方 advisory 编号）+ 官方渠道 + GA 回退线**，不写补丁号；精确值只存在于 lock 文件与发布期制品 digest 清单。**组件级 GA 判定只信官方 release feed，不信文档里写死的版本号**（§16.7）。

| 机制 | 落地 | 门禁 |
|---|---|---|
| `version-drift`（CI job，每周 + 每次 PR） | 拉取各项目**官方 release feed / endoflife 数据**比对 §16.1 大版本线；落后一个 GA minor、目标大版本未 GA、或低于官方 advisory 安全下限，自动开 `chore(deps)` PR | 全程阻断；第三方滞后快照不作为信源（例：Node 26 于 2026-10-28 转 LTS，第三方 radar 曾误标 Current） |
| 官方渠道 | 本机 AUR `jdk25-temurin` + `yay -Syu`；服务器 Adoptium 官方 APT/YUM 源；容器 / 云 `eclipse-temurin:25-jdk` 等官方大版本镜像；其余组件各项目 Releases / 官方镜像 | 非官方渠道不得进基线 |
| 安全下限 | 引用**官方安全公告编号**（而非写死补丁号），与兼容下限分列；本轮已核实下限示例：pgvector ≥ 0.8.7、SCG 2026.0.0 含 CVE-2026-59425~59428 修复、Langfuse Python SDK ≥ 4.7 / JS·TS SDK ≥ 5.4 | `version-drift` 校验；只写 `node:26` 大版本 tag 会漏安全补丁，故下限独立、显式 |
| 升级耦合 | **Spring AI 当前 GA 与 Spring Boot 当前 GA 必须同批升级、不拆 PR**；`spring-boot-properties-migrator` 清零 error/warning 后 CI 双跑回归（§16.4） | 拆 PR 即拒；门禁见《开发流程》§6 |
| 门禁组合 | **`agentmesh-policy` 单一入口**（五条规则集，§16.8）+ `version-drift` | `verify-policy` / `version-drift` 全程阻断（§13.2） |
| 发布期固化 | 晋级只重新打标签、不重新构建；解析到的镜像 digest 写进制品清单，SBOM + cosign 核验同源 | 与开发期「跟随最新」互不矛盾 |

> **三份文档一致口径**：正文不写精确补丁号；升级走 `chore(deps)` PR；零预览 / 零实验 / 零废弃 / 零预发布组件；稳定特性逐项经 §16.5 阻断验收；组件级 GA 判定以 §16.7 为准。

### 16.7 GA 回退线与组件级 GA 校验

> **落实建议**：把「只信官方 release feed」和「对每个激进选型设降级预案」变成可断言的表，而不是口号。**默认档只使用当前已确认 GA/LTS 的组件**；目标大版本未 GA 时走前一稳定 LTS/GA 回退线，由 `version-drift` 在 GA 后自动升级。

| 组件 | 当前 GA / LTS 目标线（2026-12-07 官方核实） | GA 回退线 | 判定依据 / 门禁要点 |
|---|---|---|---|
| JDK | Eclipse Temurin **25 LTS** | 21 LTS | 虚拟线程 / `ScopedValue` / FFM 均 final；`StructuredTaskScope` 仍预览，禁用 |
| Spring Boot / Framework | **4.2.0 / 7.0（2026-11-19 GA）** | 4.1.x | 随 BOM 同批升级；RC / Milestone / SNAPSHOT 禁入 |
| Spring Cloud / SCG | **2026.0.0「Paddington」（2026-11-20 GA，基于 Boot 4.2.0）** | 2025.1.x GA 列车 | 仅 GA 列车；安全下限含 SCG CVE-2026-59425~59428 修复 |
| Spring AI | **2.1.0（2026-11-20 GA）** | 2.0.x GA | Session API 为推荐；`ChatMemory` 自 2.1.0 废弃、3.0.0 移除；Agent / GraphAgent 预发布模块禁入 |
| Spring Security | **7.x GA**（授权服务器模块并入，DPoP / Token Exchange GA） | 6.5.x | 不引入第三方 IdP 协议栈 |
| TypeScript | **7.0（2026-07-08 GA，Go 原生编译器，命令 `tsc`）** | **TS 6.x bridge**（`@typescript/typescript6` / `tsc6`） | 7.0 无稳定 programmatic API；`tsgo` / `@typescript/native-preview` 为预览期包名，禁用；7.1 稳定 API 未 GA 不采用 |
| Node.js | **26 LTS（2026-10-28 起 Active LTS）** | 24 LTS | `>=26 <27`；`Temporal` Stage 4 / ES2026 |
| Next.js / React | **16 / 19 当前 GA** | 15 / 18 GA | React Compiler 稳定但**默认关闭**；`experimental.*` 与 Build Adapters alpha 禁用 |
| Kotlin | **2.4.0（2026-07-14 GA）** | 2.3.x | 仅 Stable 清单（§4.6）；Experimental 清单禁用 |
| Python | **3.15.0（2026-10-09 final）** | 3.14 | `-X lazy_imports` 禁用；`uv.lock` 锁 `cp315` wheel |
| PostgreSQL + pgvector | **PG 18 + pgvector 0.8.7（2026-10-01 GA）** | pgvector 0.8.3+（仅应急） | 0.8.3 修 HNSW vacuum 损坏、0.8.6/0.8.7 修 IVFFlat 构建溢出；云托管天花板逐家 overlay（§3.5） |
| Redis / Valkey | **Redis 8.10 / Valkey 9.1 GA** | Redis 8.2 LTS | **Valkey 9.2 RC 禁用**；云档按厂商版本轨逐家映射，不统一推荐 |
| Endive | **1.0 GA（Bytecode Alliance，纯 JVM）** | Chicory 稳定线（仅预案） | **Redline/Cranelift 实验未 GA，禁用**；性能按解释器实测 |
| Qdrant（可选性能档） | 1.20 起 GA | 不启用（回落到 pgvector 默认档） | 仅 `--profile vector-qdrant` 或云性能档 |
| Temporal | **TC39 Stage 4 / ES2026（2026-03）** | `Intl` + `Instant` 手动封装 | Node 26 可用；前端禁裸 `Date` |

**三条硬规则（由 `agentmesh-policy:baseline` 阻断）**：

1. **组件级 GA**：依赖坐标、镜像 tag、发布列车出现 `RC` / `Milestone` / `SNAPSHOT` / `alpha` / `beta` / `preview` / `canary` 或预览期包名即失败；「文档写了 GA」不构成依据，以官方 release feed 为准。
2. **特性级 Stable**：Kotlin Experimental、Java preview、Next `experimental.*`、Endive Redline、TS 预览包名等逐项静态扫描（§4.6 / §9.5 / §12.2 / §16.5），命中即失败。
3. **声明即需证据**：§16.5 矩阵中每一条特性都必须在源码 / 配置 / CI 断言里找到启用证据；「声明了却没启用」与「启用了未 GA 特性」同等失败。

### 16.8 统一门禁策略（agentmesh-policy）

> **落实建议**：v1.0.0 的 `checkNoPreview` / `checkDeprecated` / `checkFeatureAdoption` / `checkSpringOfficialAdoption` / `checkVersionBaseline` 与 `verify-features` / `verify-deprecations` / `verify-spring-official` 共 8 个入口，维护成本会反噬交付速度。本轮收敛为**一个 Gradle 约定插件 + 一份 OPA/Rego 策略包**。

| 规则 ID | 检查内容 | 数据源 | 失败条件 | 旧名（仅作别名） |
|---|---|---|---|---|
| `baseline` | 组件级 GA / 回退线、兼容下限、官方 advisory 安全下限、非 `:latest`、三档 `git-sha` 同源（硬断言）、`DEPLOY_PROFILE` 三档齐全 | 官方 release feed / lock / `deploy/**` | 未 GA 坐标、低于下限、同源不一致 | `checkVersionBaseline` |
| `no-preview` | 零预览 / 零实验：Java preview flag、TS 预览包名、Endive Redline、Kotlin Experimental、Next `experimental.*`、Vite 实验模式、Native Image | 源码 / 构建配置 / workflow / Dockerfile | 任一命中 | `checkNoPreview` |
| `no-deprecated` | 零废弃 / 零已移除：`jdeprscan --release 25`、ESLint deprecation、`spring-boot-properties-migrator`、官方 codemod、§1.4 禁用清单 grep | 源码 / lock / 配置 | 任一命中 | `checkDeprecated` |
| `feature-adoption` | §16.5 矩阵逐条「利用方式 + CI 断言 + 验收用例」 | 源码 / 配置 / CI 断言 | 声明未启用 | `checkFeatureAdoption` |
| `spring-official` | R6–R9 五项 GA 替换启用证据、零 `dev.langchain4j.*`、零自研 OAuth / 手工 OTel、零预发布模块坐标 | `backend/**` / BOM | 声明未启用或残留非 GA 组件 | `checkSpringOfficialAdoption` |

**执行点（同一规则集、三处复用）**：

| 位置 | 入口 | 阻断范围 |
|---|---|---|
| 本机预提交钩子 | `./gradlew policyCheck`（`.githooks/`） | 提交前；与 CI 规则同源，避免本地过了 CI 挂 |
| PR / 合并 | `verify-policy` job（`./gradlew agentmeshPolicy`） | 全程阻断合并与打 tag |
| 发布前 | `version-drift` + `verify-arch` / `verify-linux` / `verify-docker` / `verify-cloud` 中的 `policyCheck` 步骤 | GA 前三部署档全绿 |

> 旧名保留为**规则 ID 别名**（文档与历史脚本可继续引用），但**不再注册独立 Gradle task 或独立 CI job**；`policy/anchors.json` 统一维护 CI「文档链接校验」的锚点清单（含本轮新增 §16.7–16.9）。新增规则只需改 `build-logic/` 与 `policy/` 各一处，不再改 N 个 workflow。

### 16.9 建议落实对照表与落地顺序

| 评审建议 | 落实位置 | 可验证证据 |
|---|---|---|
| 版本假设纠偏：只信官方 release feed，不信文档写死版本号 | §16.6 / §16.7 / §1.4 原则 14 | `version-drift --feed official --check-ga-fallback`；GA 回退线矩阵 |
| 对超前版本推广降级预案 | §16.7（每个激进选型一行回退线） | `baseline` 规则逐项断言 |
| 「充分发挥稳定特性」= 声明即需启用证据 | §16.5 / §1.4 原则 12 | `feature-adoption` 阻断门禁 |
| Modulith 只管模块边界、ModuleLayer 管沙箱 | §2.1 / §9.1 / R9 | 源码静态断言 |
| Spring AI 单一栈、Python 评估不进主链路 | §2.1 / §1.2 | 零 `dev.langchain4j.*` |
| `SharedStatePort` 单实现、删 Caffeine 分档 | §2.1 / §1.3 / R1 | 单一实现断言 |
| 会话走 Session API、`SessionPort` 仅 PG 适配 | §1.3 / §2.1 / R2 | `ChatMemory` 零命中 |
| **默认向量后端改 pgvector**（PG 已在栈内，降运维规模） | §2.1 / §5.5 / §3.2 / §3.5 / §16.1 | `compose.dev.yml` 少一个容器；`vector.store.backend=pgvector` |
| SCG 默认、APISIX 仅可选 profile | §2.4 / §16.1 | GA 列车断言 |
| React Compiler / Cache Components 只在正式稳定时开启 | §4.5 / §12.2 / §16.5 | 显式配置断言 + 零 `experimental.*` |
| Endive 纯 JVM Wasm（Redline 实验禁用） | §1.2 原则 3 / §9.5 / §16.7 | 零 Redline 坐标 / 开关 |
| 跨平台三道可断言的门 | §2.3 / §3.6 / §13.2 | SBOM+cosign+ABI/key 硬断言、hygiene 自动化、五家 smoke |
| 验证前移 CI，本机不常驻云集群 | §1.3.2 / §2.3 / §3.2 | `verify-*` 均 runs-on CI |
| 大型重构按收益/风险排序，绑里程碑 + CI 阻断 | §14 / 《开发流程》§10 | R1/R2/R6 先落，R5/R9 最后 |
| 「内容修订不改号」改为版本号区分 | 三份文档 v2.0.0 / §17.3 / 《开发流程》§9.1 | 文档版本矩阵 |
| 门禁数量收敛为统一 policy | §16.8 / §13.2 / 《开发流程》§4.3 / §6.3 | 单一 `agentmeshPolicy` 入口 |
| 16GB 单机调优写进 Dev-Local 标准流程 | §3.2 / 《开发流程》§3.1 | `init-dev.sh` 步骤 0 + 内存画像断言 |

> **只做三件事时的落地顺序**：① 建 `version-drift` + `agentmesh-policy` 统一门禁（把「最新稳定 / 零预览」变成 CI 事实）；② 砍中间件（pgvector 替代默认 Qdrant、SCG 保持默认）；③ 先落 R1 / R2 / R6 三项低风险重构。三件事之外的高风险项（OpenAPI 生成 TS 客户端、TS 7 编译器切换）一律等 §16.7 回退线验收后再排期。

## 17. 附录

### 17.1 参考规范

- MCP Specification 2026-07-28
- A2A Protocol v1.0
- OAuth 2.1 + OIDC
- W3C Trace Context
- OWASP Top 10 LLM

### 17.2 术语表

| 术语 | 说明 |
|------|------|
| MCP | Model Context Protocol — Agent 与工具的标准通信协议 |
| A2A | Agent-to-Agent — Agent 间协作协议 |
| 插件 | MCP Server / Skill / A2A Agent 三类可扩展单元的统称，不使用「扩展」作为同义混称 |
| Skill | 用户自定义的可执行逻辑单元；Wasm 只是其 **L3 执行形态**，默认走 L1/L2 隔离 |
| Agent / 子 Agent | Agent 为通用称谓；Supervisor 调度并分派的那些称为「子 Agent」 |
| L1 / L2 / L3 | 浅沙箱（JPMS）/ 进程沙箱（Worker JVM）/ 深沙箱（Wasm + WASI 能力模型） |
| SandboxExecutor | 统一沙箱执行接口，屏蔽 JVM / 进程 / Wasm 实现差异 |
| AgentRuntime | 统一 AI 编排接口，R6 后**唯一实现 `SpringAiRuntime`**（Spring AI 单一栈），无 LangChain4j 辅实现 |
| Endive | Bytecode Alliance 托管的纯 JVM Wasm 运行时（原 Chicory），零原生依赖 |
| Supervisor | 工作流协调者，负责任务分解与子 Agent 调度 |
| StateGraph | 有状态工作流图，支持条件分支与循环 |
| Eval | 对 LLM 输出质量的自动化评估 |
| Pri-* / Ph* / Sev-* | 业务优先级 / 里程碑 Phase / 缺陷严重等级；三套编号互不混用，见《应用场景》§2 与《开发流程》§11.1 |
| Dev-Local / Dep-B / Dep-C / Dep-D | **Dev-Local 为 Arch 本机运行档（JVM 直跑 + 容器化依赖，非部署、非生产）**；Dep-B / Dep-C / Dep-D 为服务器 / Docker / 云服务器**三部署档**；顺序见 C7 与 §1.3.2 |
| AgentBudget | Agent 单次执行的步数 / token / 超时 / 工具白名单硬预算，见 §4.7 |
| VectorStoreAdapter | 向量存储统一接口；Qdrant 主实现，pgvector / Milvus 可选实现，见 §5.5 |
| `SharedStatePort` / `AccelerationCachePort` | R1 重构后：共享状态统一接口（`RedisCache` 全档唯一实现）/ 可选加速接口（NoOp 默认 / Redis 可选）；不再维护 Caffeine 实现，见 §2.1 / §14 |
| `SessionPort` | 会话持久化适配接口，**会话模型由 Spring AI 当前 GA 的 Session Memory API（Session API）承接**，`SessionPort` 仅作 PG 适配 + 租户绑定；替代已废弃的 `ChatMemory` 全家桶（R2），见 §2.1 / §10.3 |
| 三零硬约束 | 零预览 / 零实验 / 零废弃 / **零预发布组件**；`checkNoPreview` + `checkDeprecated` + `checkSpringOfficialAdoption` 门禁，见 §1.4 原则 11 / §16.5 |
| `checkFeatureAdoption` / `version-drift` | 稳定特性「用满」阻断断言 / 官方渠道 GA·LTS 漂移检测，见 §16.5 / §16.6 |
| Spring Cloud Gateway | 纯 Java API 网关（Server WebFlux 变体，GA 正式列车）**默认**；APISIX + etcd 为 Dep-C/D **可选边缘层**（不整体替换），见 §2.4 |
| pnpm 12 | 前端唯一包管理器；`packageManager` 记大版本线、精确解析以 `pnpm-lock.yaml` 为准，standalone script 安装，见 §2.1 / §2.5 |
| Spring Security 7 授权服务器模块 | `spring-security-oauth2-authorization-server`（当前 GA），承载 OAuth 2.1 / OIDC，DPoP / Token Exchange 为稳定特性；不自研 OAuth（R7），见 §6.1 / §17.4 |
| Spring Modulith | 编排服务业务模块结构校验 / 依赖红线 / 模块级集成测试（当前 GA）；不替代 JPMS `ModuleLayer` 沙箱（R9），见 §4.1 |
| `spring-boot-starter-opentelemetry` | Spring Boot 4 当前 GA 官方埋点出口，替代手工 OTel 装配；Langfuse v4 保留为 LLM Trace 后端（R8），见 §7.1 / §7.6 |
| R6–R9 | 本轮 Spring 官方 GA 能力收敛的四个大型重构编号（单一 AI 栈 / 授权服务器 / OTel starter / Modulith），排期见 §14 |


> **用词收敛**：全文统一用「插件」指代 MCP Server / Skill / A2A Agent 三类可扩展单元；「扩展能力」仅作动词性描述（如「扩展平台能力」），不作为「插件」的同义词。预提交钩子可选启用术语检查（见《开发流程》§4.3）。

### 17.3 文档版本矩阵

| 文档             | 版本         | 配套关系                  |
| -------------- | ---------- | --------------------- |
| AgentMesh 开发文档 | **v1.0.0** | 架构与规范基线、版本策略唯一信源      |
| AgentMesh 开发流程 | **v1.0.0** | 与开发文档配套，引用其版本基线       |
| AgentMesh 应用场景 | **v1.0.0** | 与开发文档配套，场景反向指向本文件模块编号 |

> **版本渠道记录**：本机 Temurin 25 LTS 经 **AUR `jdk25-temurin`** 跟随 Adoptium 最新补丁；服务器经 **Adoptium 官方 APT/YUM 源**；容器 / 云经 **`eclipse-temurin:25-jdk` 等官方大版本镜像**。其余组件以各项目官方 Releases / 官方镜像为渠道，跟随最新 GA / LTS 大版本（机制见 §16.6 `version-drift`，组件级判定见 §16.7）。**不做补丁号复核、不锁精确版本**；升级走 `chore(deps)` PR + `agentmesh-policy` + `version-drift`；三零、发布期固化 digest。
>
> **v2.0.0 修订摘要**：① 版本假设纠偏 + GA 回退线（§16.7）；② 默认向量后端 Qdrant → pgvector（§2.1 / §5.5 / §3.2 / §3.5）；③ 门禁收敛为 `agentmesh-policy`（§16.8）；④ §16.5 按已核实 GA 特性重写；⑤ 跨平台三道门（§2.3）；⑥ 重构收益/风险重排（§14）；⑦ 16GB 调优入标准流程（§3.2）；⑧ 零实验收紧（Endive Redline / tsgo / Kotlin Experimental / Next `experimental.*`）；⑨ 版本号区分。**保留不动**：Dev-Local（非部署）→ Dep-B/C/D 交付链、四层抽象 + Profile、SCG 默认 + APISIX 可选边缘、Endive 纯 JVM Wasm、Native Image 禁用、OTel + Langfuse v4、uv + RAGAS、Testcontainers / Playwright / cosign / SBOM / ArgoCD / KEDA / External Secrets、四类 hygiene 与制品同源 `git-sha` 校验。

### 17.4 协议与 SDK 版本对照

| 协议 / 规范           | 版本         | 对应 SDK / 实现                                    | 基线            |
| ----------------- | ---------- | ---------------------------------------------- | ------------- |
| MCP Specification | 2026-07-28 | MCP Java SDK 2.x 当前 GA（Streamable HTTP，精确解析见 lock） | §16.1         |
| A2A Protocol      | v1.0       | A2A Java SDK 1.x 当前 GA（精确解析见 lock）      | §16.1         |
| OAuth 2.1 + OIDC  | —          | **Spring Security 7 内置 `spring-security-oauth2-authorization-server` 模块（当前 GA，DPoP / Token Exchange 稳定特性）** + Spring Cloud Gateway 过滤器链 | §6.1 / §16.1 |
| W3C Trace Context | —          | **Spring Boot 4 `spring-boot-starter-opentelemetry`（GA）** + OTel Collector + Langfuse v4 | §7.6 / §16.2 |
| RESP（Redis 8 / 云档逐家映射） | — | Spring Data Redis 经 `SharedStatePort` 全档统一；Dep-D 按 §3.5 overlay 映射 Valkey 9.1 / Azure Managed Redis | §2.1 / §5.1 / §3.5 |
| pgvector（默认向量后端） | **0.8.7 GA** | PostgreSQL 18 扩展，`PgVectorStore`（Spring AI 2.1.x）；HNSW / IVFFlat / `halfvec` / iterative scan | §5.5 / §16.1 |
| S3 API | — | MinIO SDK（S3 抽象层）；云档切对象存储 endpoint | §5.1 / §3.5 |
| OWASP Top 10 LLM  | 当前版        | 红队攻击集 `owasp_llm_top10.json`（纳入 Git）           | 《开发流程》§12.2   |
| WASI Preview 1（`wasip1`，已稳定） | — | **Endive 1.0**（L3 沙箱，解释器 SIMD + WasmGC 主机集成；**Redline/Cranelift 实验禁用**），capability 由 `plugin.json` 声明 | §9.5 / §16.7（规范名称，非预览 API） |
| TypeScript 编译器 | **TS 7.0 GA** | 命令 `tsc`；编译器 API 型工具走 TS 6 bridge；`tsgo` / `@typescript/native-preview` 预览包名禁用 | §12.2 / §16.7 |
| Kotlin 2.4 语言特性 | **2.4.0 GA** | 仅 Stable 清单（§4.6）；Experimental 清单禁用 | §4.6 / §16.7 |
| Spring 官方 GA 能力（模块边界） | — | **Spring Modulith（当前 GA）** 结构校验 / 依赖红线 / 模块级集成测试；不替代 JPMS `ModuleLayer` | §4.1 / §16.2 |

> 升级 SDK 前必须复核协议版本，避免「SDK 升了、协议没跟」造成与 Claude Desktop / 外部 A2A Agent 不兼容；对照表变更需 PR 审查。组件级 GA 判定与回退线以 §16.7 为准，本表不写补丁号。