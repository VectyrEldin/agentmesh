package agentmesh.plugin.runtime;

import java.util.List;

/** 插件清单契约（D13）：承载档位 / 来源、resources、capabilities、minPlatformVersion。 */
public record PluginManifest(
        String pluginId,
        String sandboxLevel,
        String publisher,
        ResourceClaim resources,
        List<String> capabilities,
        String minPlatformVersion,
        String payloadDigest
) {
    public static final String LEVEL_L1 = "L1";
    public static final String LEVEL_L2 = "L2";
    public static final String LEVEL_L3 = "L3";
    public static final String PUBLISHER_INTERNAL = "internal";
    public static final String PUBLISHER_VERIFIED = "verified";
    public static final String PUBLISHER_COMMUNITY = "community";

    public PluginManifest {
        if (pluginId == null || pluginId.isBlank()) {
            throw new IllegalArgumentException("pluginId required");
        }
        if (!List.of(LEVEL_L1, LEVEL_L2, LEVEL_L3).contains(sandboxLevel)) {
            throw new IllegalArgumentException("sandboxLevel must be L1, L2 or L3");
        }
        if (!List.of(PUBLISHER_INTERNAL, PUBLISHER_VERIFIED, PUBLISHER_COMMUNITY).contains(publisher)) {
            throw new IllegalArgumentException("publisher must be internal, verified or community");
        }
        capabilities = capabilities == null ? List.of() : List.copyOf(capabilities);
    }

    /** 四元组：CPU / 内存 / 并发 / 超时。 */
    public record ResourceClaim(long cpuMillis, long memoryBytes, int concurrency, long timeoutMillis) {
        public ResourceClaim {
            if (cpuMillis <= 0 || memoryBytes <= 0 || concurrency <= 0 || timeoutMillis <= 0) {
                throw new IllegalArgumentException("resource claim must be positive");
            }
        }
    }

    /** resolve() 产出的运行期配额。 */
    public record ResourceQuota(long cpuMillis, long memoryBytes, int concurrency, long timeoutMillis) {
        public static ResourceQuota from(ResourceClaim claim) {
            return new ResourceQuota(
                    claim.cpuMillis(), claim.memoryBytes(), claim.concurrency(), claim.timeoutMillis());
        }
    }
}