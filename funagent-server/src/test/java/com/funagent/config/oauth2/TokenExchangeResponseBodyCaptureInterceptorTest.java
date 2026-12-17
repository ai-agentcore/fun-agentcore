package com.funagent.config.oauth2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.URISyntaxException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

class TokenExchangeResponseBodyCaptureInterceptorTest {

    @Test
    void formatBody_formUrlEncoded_masksClientParams() {
        byte[] body =
                "grant_type=authorization_code&code=abc&client_secret=secret&client_id=cid"
                        .getBytes(java.nio.charset.StandardCharsets.UTF_8);
        String s = TokenExchangeResponseBodyCaptureInterceptor.formatBody(MediaType.APPLICATION_FORM_URLENCODED, body);
        assertTrue(s.contains("grant_type=authorization_code"));
        assertTrue(s.contains("code=abc"));
        assertTrue(s.contains("client_secret=***"));
        assertTrue(s.contains("client_id=***"));
        assertFalse(s.contains("client_secret=secret"));
        assertFalse(s.contains("client_id=cid"));
    }

    @Test
    void formatHeaders_masksAuthorizationBasic() {
        HttpHeaders h = new HttpHeaders();
        h.set("Authorization", "Basic dGVzdDp0ZXN0");
        h.set("Content-Type", MediaType.APPLICATION_FORM_URLENCODED_VALUE);
        String out = TokenExchangeResponseBodyCaptureInterceptor.formatHeaders(h);
        assertTrue(out.contains("Authorization=Basic ***"));
        assertFalse(out.contains("dGVzdDp0ZXN0"));
        assertTrue(out.contains("Content-Type="));
    }

    @Test
    void maskAuthorizationForLog_bearer() {
        assertEquals(
                "Bearer ***",
                TokenExchangeResponseBodyCaptureInterceptor.maskAuthorizationForLog("Bearer eyJhbGciOi"));
    }

    @Test
    void maskSensitiveClientParams_caseInsensitive() {
        String masked =
                TokenExchangeResponseBodyCaptureInterceptor.maskSensitiveClientParams(
                        "x=1&Client_ID=aaa&CLIENT_SECRET=bbb");
        assertTrue(masked.contains("x=1"));
        assertFalse(masked.contains("aaa"));
        assertFalse(masked.contains("bbb"));
        assertTrue(masked.contains("Client_ID=***"));
        assertTrue(masked.contains("CLIENT_SECRET=***"));
    }

    @Test
    void uriForLog_masksQueryClientParams() throws URISyntaxException {
        URI u =
                new URI(
                        "https://idp.example/token?client_id=x&client_secret=y&code=authz&scope=openid");
        String log = TokenExchangeResponseBodyCaptureInterceptor.uriForLog(u);
        assertTrue(log.contains("client_id=***"));
        assertTrue(log.contains("client_secret=***"));
        assertTrue(log.contains("code=authz"));
        assertTrue(log.contains("scope=openid"));
        assertFalse(log.contains("client_secret=y"));
    }
}
