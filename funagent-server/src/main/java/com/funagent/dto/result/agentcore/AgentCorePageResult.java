package com.funagent.dto.result.agentcore;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** Stable FunAgent pagination view for AgentCore token-based list operations. */
@Getter
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AgentCorePageResult<T> {

    private final List<T> items;
    private final Integer maxResults;
    private final String nextToken;
    private final Long totalCount;

    public static <T> AgentCorePageResult<T> of(
            List<T> items, Integer maxResults, String nextToken, Number totalCount) {
        return new AgentCorePageResult<>(
                items,
                maxResults,
                nextToken,
                totalCount == null ? null : totalCount.longValue());
    }
}
