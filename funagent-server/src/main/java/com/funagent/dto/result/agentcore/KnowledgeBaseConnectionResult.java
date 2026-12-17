package com.funagent.dto.result.agentcore;

import com.funagent.dto.result.agentcore.mcp.McpListItemResult;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "AgentCore 知识库连接；底层资源类型为 MCP Server")
public class KnowledgeBaseConnectionResult {

    private String mcpServerId;
    private String name;
    private String description;
    private String type;
    private String status;
    private String statusReason;
    private List<String> addresses;
    private String endpoint;
    private String protocol;
    private String permissionMode;
    private String officialTag;
    private List<String> customTags;
    private String marketItemId;
    private Boolean usageActive;
    private String createdAt;
    private String updatedAt;

    public static KnowledgeBaseConnectionResult from(McpListItemResult item) {
        return KnowledgeBaseConnectionResult.builder()
                .mcpServerId(item.getMcpServerId())
                .name(item.getName())
                .description(item.getDescription())
                .type(item.getType())
                .status(item.getStatus())
                .statusReason(item.getStatusReason())
                .addresses(item.getAddresses())
                .endpoint(item.getEndpoint())
                .protocol(item.getProtocol())
                .permissionMode(item.getPermissionMode())
                .officialTag(item.getOfficialTag())
                .customTags(item.getCustomTags())
                .marketItemId(
                        item.getMarketSource() == null
                                ? null
                                : item.getMarketSource().getMarketItemId())
                .usageActive(item.getUsageActive())
                .createdAt(item.getCreatedAt())
                .updatedAt(item.getUpdatedAt())
                .build();
    }
}
