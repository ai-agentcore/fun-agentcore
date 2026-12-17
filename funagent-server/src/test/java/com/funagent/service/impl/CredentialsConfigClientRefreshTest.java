package com.funagent.service.impl;

import static org.mockito.Mockito.*;

import com.funagent.client.AgentCoreClientFactory;
import com.funagent.client.OssClientFactory;
import com.funagent.client.SlsLogClientFactory;
import com.funagent.dto.params.adminsettings.UpdateCredentialsParam;
import com.funagent.repository.KeyCredentialRepository;
import com.funagent.repository.WebPropertiesRepository;
import com.funagent.service.AliyunAccountIdService;
import com.funagent.service.KeyCredentialService;
import org.junit.jupiter.api.Test;

class CredentialsConfigClientRefreshTest {
    @Test
    void credentialChangesInvalidateEveryCachingCloudClient() {
        var keys = mock(KeyCredentialService.class);
        var agentCore = mock(AgentCoreClientFactory.class);
        var oss = mock(OssClientFactory.class);
        var sls = mock(SlsLogClientFactory.class);
        var account = mock(AliyunAccountIdService.class);
        var service = new CredentialsConfigServiceImpl(keys, mock(KeyCredentialRepository.class),
                agentCore, oss, sls, mock(WebPropertiesRepository.class), account);
        var param = new UpdateCredentialsParam();
        param.setAliyunUid("test-only-account");
        service.updateCredentials(param);
        var order = inOrder(keys, agentCore, oss, sls);
        order.verify(keys).saveEncrypted(param);
        order.verify(agentCore).clearCache();
        order.verify(oss).clearCache();
        order.verify(sls).clearCache();
        verifyNoInteractions(account);
    }
}
