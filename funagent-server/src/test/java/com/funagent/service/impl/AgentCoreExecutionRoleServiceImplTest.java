package com.funagent.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.funagent.entity.WebProperties;
import com.funagent.repository.WebPropertiesRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class AgentCoreExecutionRoleServiceImplTest {

    private final WebPropertiesRepository repository = mock(WebPropertiesRepository.class);
    private final AgentCoreExecutionRoleServiceImpl service =
            new AgentCoreExecutionRoleServiceImpl(repository);

    @Test
    void shouldBuildAgentCoreConsoleDefaultRoleFromAliyunUid() {
        when(repository.findById("ALIYUN_UID"))
                .thenReturn(Optional.of(WebProperties.builder().proV(" 123456789 ").build()));

        assertThat(service.resolveDefaultCustomAgentRoleArn())
                .isEqualTo("acs:ram::123456789:role/aliyunagentcoredefaultrole");
        assertThat(service.resolveDefaultMcpRoleArn())
                .isEqualTo("acs:ram::123456789:role/AliyunAgentCoreMcpServerDefaultRole");
    }

    @Test
    void shouldRejectCreationWhenAliyunUidIsMissing() {
        when(repository.findById("ALIYUN_UID")).thenReturn(Optional.empty());

        assertThatThrownBy(service::resolveDefaultCustomAgentRoleArn)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("阿里云账号 UID");
    }
}
