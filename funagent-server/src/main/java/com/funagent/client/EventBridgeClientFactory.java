package com.funagent.client;

import com.aliyun.eventbridge20200401.Client;
import com.aliyun.teaopenapi.models.Config;
import com.funagent.dto.KeyCredentialDto;
import com.funagent.service.KeyCredentialService;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import org.springframework.stereotype.Component;

/** Uses the same configured cloud identity and region as AgentCore. */
@Component
@RequiredArgsConstructor
public class EventBridgeClientFactory {
    private final KeyCredentialService credentials;
    private final AgentCoreClientFactory agentCore;

    @SneakyThrows
    public Client requireClient() {
        KeyCredentialDto key = credentials.getDecrypted();
        String region = agentCore.resolveRegionId();
        return new Client(new Config().setAccessKeyId(key.getAccessKey())
                .setAccessKeySecret(key.getAccessSecret()).setSecurityToken(key.getStsToken())
                .setRegionId(region));
    }
}
