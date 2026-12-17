package com.funagent.dto.result.agentcore.memory;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore ListMemoryStoresResponseBody.ListMemoryStoresResponseBodyItems. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore MemoryStoreListItemResult contract owned by FunAgent")
public class MemoryStoreListItemResult {

    private String createdAt;
    private String description;
    private String extractInstructions;
    private String memoryStoreId;
    private String memoryStoreName;
    private String status;
    private String updatedAt;
    private String workspaceId;

}
