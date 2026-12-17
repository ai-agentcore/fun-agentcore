package com.funagent.dto.result.agentcore.knowledgebasesource;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned contract derived from the published OpenAPI schema. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "CreateKnowledgeBaseSourceResult")
public class CreateKnowledgeBaseSourceResult {

    @Schema(description = "事件流在阿里云上的统一资源标识（ARN）。")
    @JsonAlias("EventStreamingARN")
    @JsonProperty("eventStreamingARN")
    private String eventStreamingARN;


}
