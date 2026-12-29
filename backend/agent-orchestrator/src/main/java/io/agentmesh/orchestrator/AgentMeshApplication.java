// 占位骨架：第三方 import / 坐标由后续官方契约执行令补齐（阶段 3 疑问 1 A）
package io.agentmesh.orchestrator;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** 编排服务启动根；SCG 随同一份 jar 同源发布（§2.4 / §3.1）。 */
@SpringBootApplication
public class AgentMeshApplication {
    public static void main(String[] args) {
        SpringApplication.run(AgentMeshApplication.class, args);
    }
}
