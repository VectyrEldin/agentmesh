# 多阶段 OCI 镜像（开发文档 §3.3.1 行 607–613 / §2.3 / §2.5）
# 统一 glibc 基线，多架构只出 amd64 / arm64（§2.3 行 325）；发布期由 digest 固化精确 tag。
# hygiene 证据位：UTC + Temporal（§2.3 行 337 / 开发流程 §4.3 行 277）
# 构建：docker buildx build --platform linux/amd64,linux/arm64 -f deploy/portable/Dockerfile .

# ---- 前端 builder：Node 26 LTS 大版本 tag（§2.5 行 414）----
FROM node:26-bookworm-slim AS web-builder
WORKDIR /src
RUN corepack enable && corepack prepare pnpm@12 --activate
COPY frontend/package.json frontend/pnpm-lock.yaml frontend/pnpm-workspace.yaml frontend/.npmrc ./
COPY frontend/web-console/package.json web-console/
COPY frontend/flow-canvas/package.json flow-canvas/
RUN --mount=type=cache,id=pnpm,target=/pnpm/store pnpm install --frozen-lockfile
COPY frontend/ frontend/
# builder 阶段不设 NODE_ENV=production；--prod deploy 裁剪 devDependencies，
# --filter pkg... 三点号带工作区依赖（§3.3.1 行 610）
RUN pnpm --config.inject-workspace-packages=true \
      --filter @agentmesh/web-console... --prod deploy /out/web-console

# ---- 后端 builder：JDK 25 LTS 官方大版本镜像（§2.5 行 414 / §16.6）----
FROM eclipse-temurin:25-jdk AS jar-builder
WORKDIR /src
COPY gradlew gradlew.bat gradle.properties settings.gradle.kts build.gradle.kts ./
COPY gradle/ gradle/
COPY backend/ backend/
COPY cli/ cli/
COPY --from=web-builder /out/web-console /src/web-console
# 分层 jar 由 bootJar 产出；Java 25 toolchain，无 preview flag（§16.8）
RUN ./gradlew bootJar --no-daemon

# ---- 运行时：非 root 基线（§3.3.1 行 609）----
FROM gcr.io/distroless/java25-debian13:nonroot
USER 65532:65532
ENV TZ=UTC
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+UseZGC"
COPY --from=jar-builder /src/backend/agent-orchestrator/build/libs/orchestrator.jar /app.jar
EXPOSE 8080
# exec 形式：JVM 为 PID 1 才收 SIGTERM（§3.3 行 598）
ENTRYPOINT ["java", "-jar", "/app.jar"]
