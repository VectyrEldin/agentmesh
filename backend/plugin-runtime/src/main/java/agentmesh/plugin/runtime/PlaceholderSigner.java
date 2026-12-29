package agentmesh.plugin.runtime;

/** 单一占位签名器：内存固定测试向量闭环，不读任何密钥文件、不做对外签发。 */
public final class PlaceholderSigner implements SignatureContract.SignatureVerifier {

    @Override
    public boolean verify(SignatureContract.SignedPackage pkg) {
        if (pkg == null) {
            return false;
        }
        if (!SignatureContract.SignatureTestVectors.TEST_PUBLIC_KEY_ID.equals(pkg.publicKeyId())) {
            return false;
        }
        return SignatureContract.SignatureTestVectors.VALID.equals(pkg);
    }

    /** 只接受固定测试向量，拒绝任何真实载荷签发。 */
    public SignatureContract.SignedPackage signForTest(String payloadDigest) {
        if (!SignatureContract.SignatureTestVectors.TEST_PAYLOAD_DIGEST.equals(payloadDigest)) {
            throw new IllegalArgumentException("only the fixed test vector is allowed");
        }
        return SignatureContract.SignatureTestVectors.VALID;
    }
}