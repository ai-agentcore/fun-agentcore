package com.funagent.service;

import com.funagent.dto.params.agentcore.knowledgebasesource.*;
import com.funagent.dto.result.agentcore.AgentCorePageResult;
import com.funagent.dto.result.agentcore.knowledgebasesource.*;

/** Source management boundary owned by FunAgent, independent of generated SDK models. */
public interface KnowledgeBaseSourceApi {
    CreateKnowledgeBaseSourceResult createSource(String workspaceId, String knowledgeBaseId,
            CreateKnowledgeBaseSourceParam request);
    AgentCorePageResult<KnowledgeBaseSourceResult> listSources(String workspaceId, String knowledgeBaseId,
            ListKnowledgeBaseSourcesParam request);
    KnowledgeBaseSourceResult getSource(String workspaceId, String knowledgeBaseId, String sourceName);
    void updateSource(String workspaceId, String knowledgeBaseId, String sourceName,
            UpdateKnowledgeBaseSourceParam request);
    void startSource(String workspaceId, String knowledgeBaseId, String sourceName);
    void pauseSource(String workspaceId, String knowledgeBaseId, String sourceName);
    void deleteSource(String workspaceId, String knowledgeBaseId, String sourceName);
}
