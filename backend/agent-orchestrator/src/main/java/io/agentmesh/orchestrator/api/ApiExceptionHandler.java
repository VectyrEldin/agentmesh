package io.agentmesh.orchestrator.api;

import io.agentmesh.orchestrator.governance.BudgetExceededException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;
import java.util.concurrent.CancellationException;

/**
 * 一处收口 HTTP 边界的异常语义（原 controller 的 catch-all 已移除）。
 *
 * <p>映射口径：领域/协议错误 → 4xx 稳定错误码；预算与取消 → 4xx 可重试提示；
 * 其余未声明异常 → 500 INTERNAL_ERROR，不再伪装成客户端错误。
 */
@RestControllerAdvice(assignableTypes = WorkflowController.class)
public class ApiExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Map<String, Object>> api(ApiException e) {
        return render(e.status(), ApiError.of(e.code(), e.getMessage()));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MissingRequestHeaderException.class})
    public ResponseEntity<Map<String, Object>> malformed(Exception e) {
        return render(HttpStatus.BAD_REQUEST,
                ApiError.of("INVALID_REQUEST", "malformed request: " + rootMessage(e)));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> invalidArgument(IllegalArgumentException e) {
        return render(HttpStatus.BAD_REQUEST, ApiError.of("INVALID_ARGUMENT", rootMessage(e)));
    }

    @ExceptionHandler(BudgetExceededException.class)
    public ResponseEntity<Map<String, Object>> budget(BudgetExceededException e) {
        return render(HttpStatus.TOO_MANY_REQUESTS, ApiError.of("BUDGET_EXCEEDED", rootMessage(e)));
    }

    @ExceptionHandler(CancellationException.class)
    public ResponseEntity<Map<String, Object>> cancelled(CancellationException e) {
        return render(HttpStatus.CONFLICT, ApiError.of("EXECUTION_CANCELLED", rootMessage(e)));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, Object>> rejected(IllegalStateException e) {
        // 保留旧骨架的 EXECUTION_REJECTED 语义（ABAC / 工具限流 / 租户上下文断言）。
        return render(HttpStatus.BAD_REQUEST, ApiError.of("EXECUTION_REJECTED", rootMessage(e)));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> unexpected(Exception e) {
        return render(HttpStatus.INTERNAL_SERVER_ERROR,
                ApiError.of("INTERNAL_ERROR", "unexpected failure: " + rootMessage(e)));
    }

    private static ResponseEntity<Map<String, Object>> render(HttpStatus status, ApiError error) {
        return ResponseEntity.status(status).body(error.body());
    }

    private static String rootMessage(Throwable e) {
        Throwable cursor = e;
        while (cursor.getCause() != null && cursor.getCause() != cursor) cursor = cursor.getCause();
        String message = cursor.getMessage();
        return message == null || message.isBlank() ? cursor.getClass().getSimpleName() : message;
    }
}
