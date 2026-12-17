package com.funagent.dto.params.agentcore.credential;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore ListCredentialsRequest. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore ListCredentialsParam contract owned by FunAgent")
public class ListCredentialsParam {

    private String credentialType;
    private Integer maxResults;
    private String name;
    private String nameLike;
    private String nextToken;

}
