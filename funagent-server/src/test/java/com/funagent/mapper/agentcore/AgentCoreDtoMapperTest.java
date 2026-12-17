package com.funagent.mapper.agentcore;

import static org.assertj.core.api.Assertions.assertThat;

import com.aliyun.agentcore20260804.models.GetManagedAgentResponse;
import com.aliyun.agentcore20260804.models.GetManagedAgentResponseBody;
import com.aliyun.agentcore20260804.models.ListMcpsResponse;
import com.aliyun.agentcore20260804.models.ListMcpsResponseBody;
import com.aliyun.agentcore20260804.models.ListMemoriesResponse;
import com.aliyun.agentcore20260804.models.ListMemoriesResponseBody;
import com.funagent.dto.params.agentcore.agent.CreateManagedAgentParam;
import com.funagent.dto.params.agentcore.skill.ListSkillsParam;
import com.funagent.dto.result.agentcore.AgentCorePageResult;
import com.funagent.dto.result.agentcore.KnowledgeBaseConnectionResult;
import com.funagent.dto.result.agentcore.agent.ManagedAgentResult;
import com.funagent.dto.result.agentcore.memory.MemoryListItemResult;
import java.util.List;
import org.junit.jupiter.api.Test;

class AgentCoreDtoMapperTest {

    @Test
    void toSdk_mapsNestedFunAgentParamWithoutSdkTypesInThePublicDto() {
        CreateManagedAgentParam.Model model = new CreateManagedAgentParam.Model();
        model.setModelConnectionId("connection-1");
        model.setModelName("qwen-max");
        CreateManagedAgentParam param = new CreateManagedAgentParam();
        param.setName("agent-1");
        param.setDescription("demo");
        param.setModel(model);

        var request = AgentCoreDtoMapper.toSdk(param, "token-1");

        assertThat(request.getClientToken()).isEqualTo("token-1");
        assertThat(request.getBody().getName()).isEqualTo("agent-1");
        assertThat(request.getBody().getModel().getModelConnectionId())
                .isEqualTo("connection-1");
    }

    @Test
    void result_mapsNestedAgentCoreDataToFunAgentResult() {
        var sdkModel = new GetManagedAgentResponseBody.GetManagedAgentResponseBodyDataModel()
                .setModelConnectionId("connection-1")
                .setModelName("qwen-max");
        var data = new GetManagedAgentResponseBody.GetManagedAgentResponseBodyData()
                .setAgentId("agent-1")
                .setName("demo")
                .setModel(sdkModel);
        var response = new GetManagedAgentResponse()
                .setBody(new GetManagedAgentResponseBody().setData(data));

        ManagedAgentResult result =
                AgentCoreDtoMapper.result(response, ManagedAgentResult.class);

        assertThat(result.getAgentId()).isEqualTo("agent-1");
        assertThat(result.getModel().getModelName()).isEqualTo("qwen-max");
    }

    @Test
    void toSdk_keepsTheNativeSkillPagePagination() {
        ListSkillsParam param = new ListSkillsParam();
        param.setPageNo(2);
        param.setPageSize(50);

        var request = AgentCoreDtoMapper.toSdk(param);

        assertThat(request.getPageNo()).isEqualTo(2);
        assertThat(request.getPageSize()).isEqualTo(50);
        assertThat(request.getMaxResults()).isNull();
        assertThat(request.getNextToken()).isNull();
    }

    @Test
    void page_toleratesAgentCoreListResponsesWithoutTotalCount() {
        var item = new ListMemoriesResponseBody.ListMemoriesResponseBodyItems()
                .setMemoryId("memory-1");
        var response = new ListMemoriesResponse().setBody(new ListMemoriesResponseBody()
                .setItems(List.of(item))
                .setMaxResults(20)
                .setNextToken("next"));

        AgentCorePageResult<MemoryListItemResult> result =
                AgentCoreDtoMapper.page(response, MemoryListItemResult.class);

        assertThat(result.getItems()).extracting(MemoryListItemResult::getMemoryId)
                .containsExactly("memory-1");
        assertThat(result.getTotalCount()).isNull();
    }

    @Test
    void knowledgeBasePage_keepsTheFunAgentProjectionAndFlattensMarketItemId() {
        var marketSource = new ListMcpsResponseBody.ListMcpsResponseBodyItemsMarketSource()
                .setMarketItemId("market-1");
        var item = new ListMcpsResponseBody.ListMcpsResponseBodyItems()
                .setMcpServerId("mcp-1")
                .setName("knowledge")
                .setOfficialTag("KNOWLEDGE_BASE")
                .setMarketSource(marketSource);
        var response = new ListMcpsResponse().setBody(new ListMcpsResponseBody()
                .setItems(List.of(item))
                .setMaxResults(20)
                .setTotalCount(1L));

        AgentCorePageResult<KnowledgeBaseConnectionResult> result =
                AgentCoreDtoMapper.knowledgeBasePage(response);

        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getItems().get(0).getMarketItemId()).isEqualTo("market-1");
    }
}
