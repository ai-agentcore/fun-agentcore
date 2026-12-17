package com.funagent.client;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.funagent.dto.KeyCredentialDto;
import com.funagent.service.KeyCredentialService;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class EventBridgeClientFactoryTest {
    @ParameterizedTest
    @ValueSource(strings = {"cn-hangzhou", "cn-shanghai", "cn-beijing", "ap-southeast-1"})
    void resolvesTheOfficialManagementEndpointForTheConfiguredRegion(String region) throws Exception {
        var credentials = mock(KeyCredentialService.class);
        var agentCore = mock(AgentCoreClientFactory.class);
        when(credentials.getDecrypted()).thenReturn(KeyCredentialDto.builder()
                .accessKey("test-key").accessSecret("test-secret").stsToken("test-sts-token").build());
        when(agentCore.resolveRegionId()).thenReturn(region);

        var client = new EventBridgeClientFactory(credentials, agentCore).requireClient();

        assertThat(client._endpoint).isEqualTo("eventbridge-console." + region + ".aliyuncs.com");
        assertThat(client._regionId).isEqualTo(region);
        assertThat(client.getAccessKeyId()).isEqualTo("test-key");
        assertThat(client.getAccessKeySecret()).isEqualTo("test-secret");
        assertThat(client.getSecurityToken()).isEqualTo("test-sts-token");
    }
}
