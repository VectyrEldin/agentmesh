package agentmesh.plugin.runtime;

/** 占位验签契约：零真实私钥、零对外签发、零密钥落盘。
 *  真实密钥材料仍按阶段 0 #16 后置到 Dep-C 前停问。 */
public final class SignatureContract {
    private SignatureContract() {}

    public static final String ALGORITHM = "Ed25519";

    /** 安装时用公钥校验插件完整性。 */
    public interface SignatureVerifier {
        boolean verify(SignedPackage pkg);
    }

    public record SignedPackage(String payloadDigest, String signature, String publicKeyId) {}

    /** 内存固定测试向量：仅用于「签名校验」占位闭环，不含任何密钥材料。 */
    public static final class SignatureTestVectors {
        private SignatureTestVectors() {}

        public static final String TEST_PUBLIC_KEY_ID = "placeholder-test-key";
        public static final String TEST_PAYLOAD_DIGEST = "placeholder-payload-digest";
        public static final String TEST_SIGNATURE = "placeholder-signature";
        public static final String TAMPERED_SIGNATURE = "tampered-signature";

        public static final SignedPackage VALID =
                new SignedPackage(TEST_PAYLOAD_DIGEST, TEST_SIGNATURE, TEST_PUBLIC_KEY_ID);
        public static final SignedPackage TAMPERED =
                new SignedPackage(TEST_PAYLOAD_DIGEST, TAMPERED_SIGNATURE, TEST_PUBLIC_KEY_ID);
        public static final SignedPackage FOREIGN_KEY =
                new SignedPackage(TEST_PAYLOAD_DIGEST, TEST_SIGNATURE, "foreign-key");
    }
}