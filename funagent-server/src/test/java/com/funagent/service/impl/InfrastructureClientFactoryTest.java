package com.funagent.service.impl;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.aliyun.openservices.log.Client;
import com.aliyun.sdk.service.oss2.OSSClient;
import com.aliyun.sdk.service.oss2.OSSClientBuilder;
import com.funagent.client.OssClientFactory;
import com.funagent.client.SlsLogClientFactory;
import com.funagent.dto.KeyCredentialDto;
import com.funagent.repository.WebPropertiesRepository;
import com.funagent.service.KeyCredentialService;
import org.junit.jupiter.api.Test;

class InfrastructureClientFactoryTest {
    @Test
    void slsUsesOptionalStsTokenAndRecreatesAfterInvalidation() {
        var keys = mock(KeyCredentialService.class);
        when(keys.getDecrypted()).thenReturn(KeyCredentialDto.builder()
                .accessKey("test-key").accessSecret("test-secret").stsToken("test-sts").build());
        var factory = new SlsLogClientFactory(keys, mock(WebPropertiesRepository.class));
        try (var construction = mockConstruction(Client.class, (client, context) ->
                assertThat(context.arguments().toArray()).containsExactly("https://cn-hangzhou.log.aliyuncs.com", "test-key", "test-secret", "test-sts"))) {
            var first = factory.getClient(null);
            assertThat(factory.getClient(null)).isSameAs(first);
            factory.clearCache();
            verify(first).shutdown();
            assertThat(factory.getClient(null)).isNotSameAs(first);
            assertThat(construction.constructed()).hasSize(2);
            factory.clearCache();
        }
    }

    @Test
    void ossCachedClientIsClosedAndRebuiltOnInvalidation() throws Exception {
        var keys = mock(KeyCredentialService.class);
        when(keys.getDecrypted()).thenReturn(KeyCredentialDto.builder().accessKey("test-key").accessSecret("test-secret").build());
        var factory = new OssClientFactory(keys, mock(WebPropertiesRepository.class));
        var builder = mock(OSSClientBuilder.class, RETURNS_SELF);
        var first = mock(OSSClient.class);
        var second = mock(OSSClient.class);
        doReturn(first, second).when(builder).build();
        try (var statics = mockStatic(OSSClient.class)) {
            statics.when(OSSClient::newBuilder).thenReturn(builder);
            assertThat(factory.getClient()).isSameAs(first);
            assertThat(factory.getClient()).isSameAs(first);
            factory.clearCache();
            verify(first).close();
            assertThat(factory.getClient()).isSameAs(second);
            verify(builder, times(2)).region("cn-hangzhou");
            factory.clearCache();
        }
    }

    @Test
    void missingCredentialsDoNotConstructClients() {
        var keys = mock(KeyCredentialService.class);
        var repo = mock(WebPropertiesRepository.class);
        assertThat(new OssClientFactory(keys, repo).getClient()).isNull();
        assertThat(new SlsLogClientFactory(keys, repo).getClient(null)).isNull();
    }
}
