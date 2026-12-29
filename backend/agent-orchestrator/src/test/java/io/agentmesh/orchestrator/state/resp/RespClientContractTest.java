package io.agentmesh.orchestrator.state.resp;

import io.agentmesh.common.state.SharedStatePort;
import io.agentmesh.orchestrator.state.RedisCache;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 内存 RESP 实现回归：旧版忽略 token 直接 DEL，锁可被任意持有者释放。 */
class RespClientContractTest {

    private final InMemoryRespClient client = new InMemoryRespClient();

    @Test
    void setValueRoundTrip() {
        assertTrue(client.set("k", "v", Duration.ofSeconds(1)));
        assertEquals("v", client.get("k"));
        assertTrue(client.set("k", "v2", null));
        assertEquals("v2", client.get("k"));
    }

    @Test
    void lockReleaseRequiresMatchingToken() {
        String token = client.setIfAbsent("lock", Duration.ofSeconds(30));
        assertNotNull(token);
        assertNull(client.setIfAbsent("lock", Duration.ofSeconds(30)), "second acquire must fail");
        assertFalse(client.compareAndDelete("lock", "foreign-token"));
        assertFalse(client.compareAndDelete("lock", null));
        assertTrue(client.compareAndDelete("lock", token));
        assertNotNull(client.setIfAbsent("lock", Duration.ofSeconds(30)), "lock reacquirable");
    }

    @Test
    void valueAndLockNamespacesDoNotCollide() {
        client.set("shared", "plain-value", null);
        assertNull(client.setIfAbsent("shared", null), "existing value blocks lock acquire");
        assertEquals("plain-value", client.get("shared"));
    }

    @Test
    void lockExpiresAndRateLimitWindowIsBounded() throws Exception {
        client.setIfAbsent("short-lock", Duration.ofMillis(10));
        Thread.sleep(40);
        assertNull(client.get("short-lock"), "expired lock invisible");
        assertNotNull(client.setIfAbsent("short-lock", Duration.ofSeconds(1)),
                "expired lock reacquirable");

        assertEquals(1L, client.incrementWithExpiry("quota", Duration.ofMillis(10)));
        assertEquals(2L, client.incrementWithExpiry("quota", Duration.ofMillis(10)));
        Thread.sleep(40);
        assertEquals(1L, client.incrementWithExpiry("quota", Duration.ofSeconds(1)),
                "counter restarts after window expiry");
    }

    @Test
    void incrementOnNonIntegerValueFailsClearly() {
        client.set("lock", "token", null);
        assertThrows(IllegalStateException.class,
                () -> client.incrementWithExpiry("lock", Duration.ofSeconds(1)));
    }

    @Test
    void sharedStatePortUsesTheSameTokenSemantics() {
        RedisCache cache = new RedisCache(client);

        SharedStatePort.LockHandle first = cache.acquireLock("l", Duration.ofSeconds(1));
        assertNotNull(first);
        cache.releaseLock(new SharedStatePort.LockHandle("l", "wrong"));
        assertNull(cache.acquireLock("l", Duration.ofSeconds(1)), "forged token must not unlock");
        cache.releaseLock(first);
        assertNotNull(cache.acquireLock("l", Duration.ofSeconds(1)), "real token releases the lock");

        assertTrue(cache.tryRateLimit("rate", 2, Duration.ofSeconds(1)));
        assertTrue(cache.tryRateLimit("rate", 2, Duration.ofSeconds(1)));
        assertFalse(cache.tryRateLimit("rate", 2, Duration.ofSeconds(1)));
    }
}
