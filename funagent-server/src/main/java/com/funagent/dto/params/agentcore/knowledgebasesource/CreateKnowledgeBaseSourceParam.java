package com.funagent.dto.params.agentcore.knowledgebasesource;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class CreateKnowledgeBaseSourceParam extends KnowledgeBaseSourceConfig {
    @javax.validation.constraints.NotNull
    private String eventStreamingName;
}
