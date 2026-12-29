package io.agentmesh.orchestrator.api;

import org.springframework.http.HttpStatus;

/**
 * 唯一的 API 失败出口：携带稳定的错误码与 HTTP 语义，由 {@link ApiExceptionHandler} 统一渲染。
 *
 * <p>此前 controller 用 {@code catch (Exception)} 把任何异常压成 400 EXECUTION_REJECTED，
 * 基础设施故障被误报为客户端错误。领域/协议错误现在显式声明自己的码，其余异常走 500。
 */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    public ApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public ApiException(HttpStatus status, String code, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
        this.code = code;
    }

    public HttpStatus status() { return status; }
    public String code() { return code; }

    public static ApiException badRequest(String code, String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, code, message);
    }

    public static ApiException notFound(String code, String message) {
        return new ApiException(HttpStatus.NOT_FOUND, code, message);
    }
}
