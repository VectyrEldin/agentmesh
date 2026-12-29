package io.agentmesh.orchestrator.api;

import io.agentmesh.orchestrator.governance.BudgetExceededException;
import io.agentmesh.orchestrator.tenant.Tenants;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.concurrent.CancellationException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 错误分类回归：旧 controller 的 catch-all 把所有异常都压成 400 EXECUTION_REJECTED。 */
class ApiExceptionHandlerTest {

    private final ApiExceptionHandler handler = new ApiExceptionHandler();

    @Test
    void domainErrorsKeepStableCodes() {
        var response = handler.api(ApiException.notFound("WORKFLOW_NOT_FOUND", "missing"));
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals("WORKFLOW_NOT_FOUND", response.getBody().get("error"));
        assertTrue(response.getBody().containsKey("detail"),
                "readable detail carried when non-blank");
    }

    @Test
    void unexpectedFailuresBecome500() {
        var response = handler.unexpected(new IllegalStateException("db is down"));
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals("INTERNAL_ERROR", response.getBody().get("error"));
    }

    @Test
    void budgetAndCancellationAreNotClientArgumentErrors() {
        assertEquals(HttpStatus.TOO_MANY_REQUESTS,
                handler.budget(new BudgetExceededException("over budget")).getStatusCode());
        assertEquals(HttpStatus.CONFLICT,
                handler.cancelled(new CancellationException("cancelled")).getStatusCode());
    }

    @Test
    void legacyRejectionSemanticsPreserved() {
        var response = handler.rejected(new IllegalStateException("ABAC denied"));
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("EXECUTION_REJECTED", response.getBody().get("error"));
    }

    @Test
    void tenantHeaderErrorsAreDistinct() {
        assertEquals("TENANT_CLAIM_MISSING",
                assertThrowsCode(() -> Tenants.require(null)));
        assertEquals("INVALID_TENANT_ID",
                assertThrowsCode(() -> Tenants.require("not-a-uuid")));
    }

    private static String assertThrowsCode(Runnable body) {
        try {
            body.run();
        } catch (ApiException e) {
            return e.code();
        }
        throw new AssertionError("expected ApiException");
    }
}
