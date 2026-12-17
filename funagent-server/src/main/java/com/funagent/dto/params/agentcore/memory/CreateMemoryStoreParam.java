package com.funagent.dto.params.agentcore.memory;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore CreateMemoryStoreRequest.CreateMemoryStoreRequestBody. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore CreateMemoryStoreParam contract owned by FunAgent")
public class CreateMemoryStoreParam {

    private String description;
    private String extractInstructions;
    private String memoryStoreName;

}
