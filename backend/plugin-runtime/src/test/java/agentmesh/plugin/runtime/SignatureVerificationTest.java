package agentmesh.plugin.runtime;

/** Ed25519 占位测试向量闭环：有效 / 篡改 / 外来公钥 / 空包 / 固定向量签发（疑问 1 A）。 */
public final class SignatureVerificationTest implements PluginTestSupport.TestCase {

    @Override
    public String name() { return "ed25519-placeholder-verification"; }

    @Override
    public void run() {
        PluginTestSupport.eq("Ed25519", SignatureContract.ALGORITHM, "algorithm declared");
        PlaceholderSigner signer = new PlaceholderSigner();

        PluginTestSupport.check(signer.verify(SignatureContract.SignatureTestVectors.VALID),
                "valid vector accepted");
        PluginTestSupport.check(!signer.verify(SignatureContract.SignatureTestVectors.TAMPERED),
                "tampered rejected");
        PluginTestSupport.check(!signer.verify(SignatureContract.SignatureTestVectors.FOREIGN_KEY),
                "foreign key rejected");
        PluginTestSupport.check(!signer.verify(null), "null package rejected");

        PluginTestSupport.eq(SignatureContract.SignatureTestVectors.VALID,
                signer.signForTest(SignatureContract.SignatureTestVectors.TEST_PAYLOAD_DIGEST),
                "only fixed test vector is signed");
        PluginTestSupport.expectThrows(IllegalArgumentException.class,
                () -> signer.signForTest("real-payload"), "real payload signing refused");

        PluginTestSupport.check(signer.verify(signer.signForTest(
                        SignatureContract.SignatureTestVectors.TEST_PAYLOAD_DIGEST)),
                "install-time verification closes the loop");
    }
}