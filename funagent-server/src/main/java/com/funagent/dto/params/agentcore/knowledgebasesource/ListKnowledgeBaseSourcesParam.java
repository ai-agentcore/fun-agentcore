package com.funagent.dto.params.agentcore.knowledgebasesource;

import com.fasterxml.jackson.annotation.JsonInclude;
import javax.validation.constraints.Min;
import lombok.Data;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ListKnowledgeBaseSourcesParam {
    @Min(1)
    private Integer maxResults;
    private String nextToken;
    private String namePrefix;
}
