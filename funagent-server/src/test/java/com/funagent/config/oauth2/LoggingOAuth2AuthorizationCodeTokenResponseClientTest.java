package com.funagent.config.oauth2;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.Charset;
import org.junit.jupiter.api.Test;

class LoggingOAuth2AuthorizationCodeTokenResponseClientTest {

    @Test
    void buildBodyPreview_decodesGbkWhenUtf8HasReplacement() {
        String original = "错误页面";
        byte[] gbk = original.getBytes(Charset.forName("GBK"));
        String preview = LoggingOAuth2AuthorizationCodeTokenResponseClient.buildBodyPreview(gbk);
        assertTrue(preview.contains("[GBK 解码]"), preview);
        assertTrue(preview.contains("错误页面"), preview);
    }

    @Test
    void buildBodyPreview_utf8Html() {
        byte[] utf8 = "<html><title>err</title></html>".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        String preview = LoggingOAuth2AuthorizationCodeTokenResponseClient.buildBodyPreview(utf8);
        assertTrue(preview.contains("[UTF-8]"), preview);
        assertTrue(preview.contains("<html>"), preview);
    }
}
