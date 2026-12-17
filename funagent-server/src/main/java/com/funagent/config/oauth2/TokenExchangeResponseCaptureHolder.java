package com.funagent.config.oauth2;

/**
 * Holds the last OAuth2 token-endpoint HTTP response (status + body bytes) for the current thread,
 * set by {@link TokenExchangeResponseBodyCaptureInterceptor}；每次换 token 请求开始时清空；
 * 成功后在 {@link com.funagent.service.impl.DeveloperAuthServiceImpl#handleOidcCallback} 的 {@code finally} 中清理。
 */
public final class TokenExchangeResponseCaptureHolder {

    public static final class Captured {
        public final int rawStatusCode;
        public final String contentType;
        public final byte[] body;
        /** Non-null when {@link #body} is empty because {@code getBody()} failed (e.g. JDK HttpURLConnection 400 + null errorStream). */
        public final String bodyReadFailureMessage;

        public Captured(int rawStatusCode, String contentType, byte[] body, String bodyReadFailureMessage) {
            this.rawStatusCode = rawStatusCode;
            this.contentType = contentType;
            this.body = body != null ? body : new byte[0];
            this.bodyReadFailureMessage = bodyReadFailureMessage;
        }
    }

    private static final ThreadLocal<Captured> LAST = new ThreadLocal<>();

    private TokenExchangeResponseCaptureHolder() {
    }

    public static void set(Captured captured) {
        LAST.set(captured);
    }

    public static Captured get() {
        return LAST.get();
    }

    public static void clear() {
        LAST.remove();
    }
}
