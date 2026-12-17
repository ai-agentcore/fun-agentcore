package com.funagent.client;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/**
 * 回归：{@link AcsSignatureSupport}（ACS3）保持独立可用，供非 invoke 路径或对照使用。
 */
class AcsSignatureSupportTest {

    @Test
    void signRequest_stillProducesAcs3Authorization() {
        AcsSignatureSupport.SignatureRequest req = new AcsSignatureSupport.SignatureRequest(
                "POST", "/p", "example.aliyuncs.com", "InvokeApi", "2025-09-10");
        req.setBody("{}".getBytes(StandardCharsets.UTF_8));
        req.setHeader("content-type", "application/json");
        AcsSignatureSupport.signRequest(req, "testAccessKeyId", "testSecret", null);
        assertThat(req.getHeaders().get("Authorization")).startsWith("ACS3-HMAC-SHA256 Credential=");
        assertThat(req.getHeaders().get("x-acs-content-sha256")).isNotBlank();
    }
}
