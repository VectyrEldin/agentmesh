package agentmesh.plugin.runtime;

/** 来源提升：community 忽略自声明档位、强制 L3。
 *  本解析器接管阶段 3 文件 6 中 community 的拒绝分支；已交文件不回改（疑问 4 A）。 */
public final class SandboxLevelResolver {
    private SandboxLevelResolver() {}

    public static String resolve(PluginManifest manifest) {
        if (PluginManifest.PUBLISHER_COMMUNITY.equals(manifest.publisher())) {
            return PluginManifest.LEVEL_L3;
        }
        return manifest.sandboxLevel();
    }

    /** 供「来源提升校验」用例与 CI 断言使用。 */
    public static boolean isForcedUpgrade(PluginManifest manifest) {
        return PluginManifest.PUBLISHER_COMMUNITY.equals(manifest.publisher())
                && !PluginManifest.LEVEL_L3.equals(manifest.sandboxLevel());
    }
}