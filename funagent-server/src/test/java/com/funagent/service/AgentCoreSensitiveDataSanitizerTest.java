package com.funagent.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.aliyun.agentcore20260804.models.GetCredentialResponseBody;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class AgentCoreSensitiveDataSanitizerTest {

    @Test
    void sanitize_removesCredentialMetadataFromTeaModel() {
        GetCredentialResponseBody.GetCredentialResponseBodyData data =
                new GetCredentialResponseBody.GetCredentialResponseBodyData()
                        .setCredentialId("cred-1")
                        .setCredentialMetadata("secret-json")
                        .setName("production");

        Object result = AgentCoreSensitiveDataSanitizer.sanitize(
                data, Set.of("credentialMetadata"));

        assertThat(result).isInstanceOf(Map.class);
        @SuppressWarnings("unchecked")
        Map<String, Object> resultMap = (Map<String, Object>) result;
        assertThat(resultMap)
                .containsEntry("credentialId", "cred-1")
                .containsEntry("name", "production")
                .doesNotContainKey("credentialMetadata");
    }
}
