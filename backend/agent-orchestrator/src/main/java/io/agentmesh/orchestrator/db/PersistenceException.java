package io.agentmesh.orchestrator.db;

/** 真实数据库故障时向上抛出的非受检异常，避免被误判为「离线兜底」而静默成功。 */
public class PersistenceException extends RuntimeException {
    public PersistenceException(String message, Throwable cause) { super(message, cause); }
}
