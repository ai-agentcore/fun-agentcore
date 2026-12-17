package com.funagent.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;
import org.springframework.core.io.ClassPathResource;
import org.yaml.snakeyaml.Yaml;

class AgentCoreMemoryTemplatePropertiesTest {

    @ParameterizedTest
    @CsvSource({
        "cn-hangzhou, mcp-market-a98c7f5361d148219251a8412e10c392",
        "cn-beijing, mcp-market-37ddc73ebb904f1a924410f6775c8c53",
        "cn-shanghai, mcp-market-fe9b74bbb69e4dab93be98ea914d30a0",
        "cn-shenzhen, mcp-market-76989b4bf01f4f33b745a84d77a652bb",
        "cn-hongkong, mcp-market-9cf8e2a8389e433589df84c068d45781",
        "ap-southeast-1, mcp-market-04262a0b3bd24ab8b45fbdb529ed61c5"
    })
    void bundledConfiguration_shouldBindOfficialTemplateForEachRegion(
            String regionId, String templateId) throws IOException {
        Map<?, ?> document;
        try (InputStream input = new ClassPathResource("application.yml").getInputStream()) {
            document = new Yaml().load(input);
        }
        Map<?, ?> aliyun = (Map<?, ?>) document.get("aliyun");
        Map<?, ?> agentcore = (Map<?, ?>) aliyun.get("agentcore");
        Map<?, ?> templateIds = (Map<?, ?>) agentcore.get("memory-mcp-market-item-ids");
        MapConfigurationPropertySource source = new MapConfigurationPropertySource();
        source.put("aliyun.agentcore.memory-mcp-market-item-id", "");
        templateIds.forEach((region, id) -> source.put(
                "aliyun.agentcore.memory-mcp-market-item-ids." + region, id));
        AgentCoreProperties properties = new Binder(source)
                .bind("aliyun.agentcore", AgentCoreProperties.class)
                .get();

        assertThat(properties.getMemoryMcpMarketItemId()).isEmpty();
        assertThat(properties.getMemoryMcpMarketItemIds()).containsEntry(regionId, templateId);
    }
}
