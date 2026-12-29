package io.agentmesh.orchestrator.state.resp;

/** RESP 连接 / 协议 / 服务端错误，供调用方显式处理，不再靠 NPE 或 ClassCastException 暴露。 */
public class RespException extends IllegalStateException {
    public RespException(String message) { super(message); }
    public RespException(String message, Throwable cause) { super(message, cause); }
}
