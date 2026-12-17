package com.funagent.dto.result.agentcore.mcpmarket;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore ListMcpMarketItemsResponseBody.ListMcpMarketItemsResponseBodyItems. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore McpMarketItemResult contract owned by FunAgent")
public class McpMarketItemResult {

    private String category;
    private String description;
    private Map<String, Object> displayMetadata;
    private Map<String, ItemsI18nValue> i18n;
    private String iconUrl;
    private Long installCount;
    private String marketItemId;
    private String mcpType;
    private String name;
    private String officialTag;
    private String protocol;
    private String readme;
    private String schemaVersion;
    private String templateInputSchema;
    private String templateVersion;

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ItemsI18nValue {

        private String description;
        private String name;
        private String readme;

    }

}
