# AgentMesh

AgentMesh 是一个多智能体协同应用开发平台，围绕 **MCP / A2A / Skill / StateGraph** 编排能力，提供从工作流定义、执行治理、插件沙箱到评估与部署的一致性工程闭环。

## 核心能力

- **编排与运行时**：基于 StateGraph 的状态机执行、条件分支、上下文压缩、预算与取消控制、幂等执行与租户隔离。
- **工具与插件生态**：MCP（Streamable HTTP）工具接入、工具白名单与调用限额、插件清单与 L1/L2/L3 分级沙箱（社区来源强制提升至 L3）。
- **安全治理**：ABAC 授权、分层提示词注入检测、审计留痕、统一策略门禁（`agentmeshPolicy`，本地钩子与 CI 共用同一规则集）。
- **前端**：React Flow 流程画布 + Next.js 管理控制台，契约优先的双线类型检查与测试。
- **工程化**：Gradle 多模块构建、前端 pnpm workspace、Python 离线评估套件、CI 矩阵与多档部署（Dev-Local / Linux 原生 / Docker / 云 overlay）。

## 目录结构

| 路径 | 说明 |
|---|---|
| `backend/` | `common` 端口契约、`agent-orchestrator` 编排服务、`plugin-runtime`、`skill-sandbox`、`module-structure` |
| `frontend/` | `flow-canvas` 画布、`web-console` 控制台、`shared` 共享契约 |
| `cli/` | AgentMesh 命令行工具 |
| `deploy/` | 本地开发、Linux 原生、Docker/Compose、安全与五家云 overlay |
| `eval/` | 离线评估、红队门禁与阈值 |
| `policy/` `tools/` | 版本基线、策略门禁与验收套件 |
| `docs/` 与根目录 `AgentMesh*.md` | 使用教程、应用场景、开发文档与开发流程 |

## 环境要求

- JDK 25 LTS
- Node 26 LTS + pnpm 12（`corepack enable && corepack prepare pnpm@12 --activate`）
- Python 3.15 + `uv`（评估侧）
- Docker（可选，用于本地依赖容器与容器化部署）

## 快速开始

**一键本地验证**（Java 编译与测试 + 前端测试 + 评估 + 契约套件 + 策略门禁）：

```bash
./gradlew agentmeshVerify
```

**分模块验证**：

```bash
./gradlew build integrationTest --no-daemon
./gradlew agentmeshPolicy --no-daemon

cd frontend
pnpm install --frozen-lockfile
pnpm -r type-check && pnpm -r test --coverage && pnpm -r build
```

**本机运行（Dev-Local）**：

```bash
bash deploy/dev/init-dev.sh
docker compose -f deploy/dev/compose.dev.yml up -d --wait
cp backend/.env.example backend/.env   # 按需填写本地数据库密码等配置
./gradlew flywayMigrate
./gradlew bootRun                      # 后端，健康检查 /actuator/health
cd frontend && pnpm dev                # 前端画布与控制台
```

> Dev-Local 为本机运行档，非生产部署；真实 LLM 凭据与签名私钥不入库，由本机 `.env` 注入。

## 文档

- [使用教程](docs/使用教程.md)
- [应用场景清单 v1.0.0](AgentMesh应用场景.md)
- [开发文档 v1.0.0](AgentMesh开发文档.md)
- [项目开发流程 v1.0.0](AgentMesh开发流程.md)

## 许可证

本项目采用 [MIT License](LICENSE)。

> Gradle Wrapper 脚本（`gradlew`、`gradlew.bat`、`gradle/wrapper/gradle-wrapper.jar`）沿用 Gradle 官方 Apache-2.0 许可头。
