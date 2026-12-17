package com.funagent.controller.developer;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.aliyun.tea.TeaException;
import com.funagent.controller.admin.AdminKnowledgeBaseController;
import com.funagent.core.advice.ExceptionAdvice;
import com.funagent.core.advice.ResponseWrapAdvice;
import com.funagent.core.annotation.AdminAuth;
import com.funagent.core.annotation.DeveloperAuth;
import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import com.funagent.dto.params.agentcore.knowledgebase.*;
import com.funagent.dto.result.agentcore.AgentCorePageResult;
import com.funagent.dto.result.agentcore.knowledgebase.*;
import com.funagent.service.AgentCoreAccessControlService;
import com.funagent.service.AgentCoreKnowledgeBaseApi;
import com.funagent.service.KnowledgeBaseSourceApi;
import com.funagent.support.enums.AgentCoreResourceType;
import java.util.*;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.accept.ContentNegotiationManagerFactoryBean;

class DeveloperKnowledgeBaseControllerTest {
    private static final String ROOT = "/developer/workspaces/ws/knowledge-bases";
    private static final String KB = ROOT + "/kb";
    private static final AgentCoreResourceType TYPE = AgentCoreResourceType.KNOWLEDGE_BASE;
    private final AgentCoreKnowledgeBaseApi api = mock(AgentCoreKnowledgeBaseApi.class);
    private final KnowledgeBaseSourceApi sources = mock(KnowledgeBaseSourceApi.class);
    private final AgentCoreAccessControlService access = mock(AgentCoreAccessControlService.class);
    private MockMvc mvc;

    @BeforeEach void setup() {
        var negotiation = new ContentNegotiationManagerFactoryBean();
        negotiation.setDefaultContentType(MediaType.APPLICATION_JSON);
        negotiation.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new DeveloperAgentCoreKnowledgeBaseController(api, access),
                        new DeveloperKnowledgeBaseSourceController(sources, access), new AdminKnowledgeBaseController(api))
                .setControllerAdvice(new ResponseWrapAdvice(), new ExceptionAdvice())
                .setContentNegotiationManager(negotiation.getObject()).build();
    }

    @Test void allControllersDeclareTheCorrectIdentityAndListChecksWorkspaceBeforeCallingUpstream() throws Exception {
        assertThat(DeveloperAgentCoreKnowledgeBaseController.class.isAnnotationPresent(DeveloperAuth.class)).isTrue();
        assertThat(DeveloperKnowledgeBaseSourceController.class.isAnnotationPresent(DeveloperAuth.class)).isTrue();
        assertThat(AdminKnowledgeBaseController.class.isAnnotationPresent(AdminAuth.class)).isTrue();
        when(access.hasCurrentUserAllResourceAccess("ws"))
                .thenThrow(new BusinessException(ErrorCode.FORBIDDEN, "workspace denied"));
        mvc.perform(get(ROOT)).andExpect(status().isForbidden());
        verifyNoInteractions(api, sources);
    }

    @Test void selectedListKeepsUpstreamCursorWhenTheAuthorizedPageIsEmpty() throws Exception {
        when(access.getCurrentUserEffectiveResourceIds("ws", TYPE)).thenReturn(Set.of("kb-visible"));
        when(api.listKnowledgeBases(eq("ws"), any())).thenReturn(AgentCorePageResult.of(List.of(kb("hidden")), 20, "cursor", 4));
        mvc.perform(get(ROOT).param("maxResults", "20").param("nextToken", "before"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.items").isEmpty())
                .andExpect(jsonPath("$.data.nextToken").value("cursor"))
                .andExpect(jsonPath("$.data.totalCount").doesNotExist());
        var query = ArgumentCaptor.forClass(ListKnowledgeBasesParam.class);
        verify(api).listKnowledgeBases(eq("ws"), query.capture());
        assertThat(query.getValue().getNextToken()).isEqualTo("before");
    }

    @Test void allListAndAdminCatalogueReturnNativeKnowledgeBasesAndCounts() throws Exception {
        when(access.hasCurrentUserAllResourceAccess("ws")).thenReturn(true);
        when(api.listKnowledgeBases(eq("ws"), any())).thenReturn(AgentCorePageResult.of(List.of(kb("kb")), 20, null, 1));
        mvc.perform(get(ROOT)).andExpect(status().isOk()).andExpect(jsonPath("$.data.items[0].knowledgeBaseId").value("kb"))
                .andExpect(jsonPath("$.data.totalCount").value(1));
        clearInvocations(access);
        mvc.perform(get("/manage/resources/workspaces/ws/knowledge-bases"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.items[0].knowledgeBaseId").value("kb"));
        verifyNoInteractions(access);
    }

    @Test void createUsesTheExistingQuotaAndOwnershipCreationBoundary() throws Exception {
        when(api.createKnowledgeBase(eq("ws"), eq("token"), any())).thenReturn(kb("new-kb"));
        when(access.createCurrentUserResource(eq("ws"), eq(TYPE), any(), any(), any()))
                .thenAnswer(call -> ((Supplier<?>) call.getArgument(2)).get());
        mvc.perform(post(ROOT).param("clientToken", "token").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"知识库\",\"embeddingModel\":\"text-embedding-v4\",\"embeddingDimension\":1024}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.knowledgeBaseId").value("new-kb"));
        verify(access).createCurrentUserResource(eq("ws"), eq(TYPE), any(), any(), any());
        var body = ArgumentCaptor.forClass(CreateKnowledgeBaseParam.class);
        verify(api).createKnowledgeBase(eq("ws"), eq("token"), body.capture());
        assertThat(body.getValue().getName()).isEqualTo("知识库");
        assertThat(body.getValue().getEmbeddingDimension()).isEqualTo(1024);
    }

    @Test void quotaDenialDoesNotCreateACloudKnowledgeBase() throws Exception {
        when(access.createCurrentUserResource(eq("ws"), eq(TYPE), any(), any(), any()))
                .thenThrow(new BusinessException(ErrorCode.CONFLICT, "创建配额已用尽"));
        mvc.perform(post(ROOT).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"kb\"}"))
                .andExpect(status().isConflict());
        verifyNoInteractions(api);
    }

    @Test void everyDocumentChunkSearchAndSourceRouteRejectsUnauthorizedRequestsBeforeUpstream() throws Exception {
        doThrow(new BusinessException(ErrorCode.FORBIDDEN, "knowledge base denied"))
                .when(access).assertCurrentUserResourceAccess("ws", TYPE, "kb");
        for (var route : resourceRoutes()) mvc.perform(route).andExpect(status().isForbidden());
        verifyNoInteractions(api, sources);
    }

    @Test void everyAuthorizedResourceRouteBindsAndReachesItsService() throws Exception {
        for (var route : resourceRoutes()) mvc.perform(route).andExpect(status().isOk());
        verify(api).getKnowledgeBase("ws", "kb");
        verify(api).updateKnowledgeBase(eq("ws"), eq("kb"), isNull(), any());
        verify(api).deleteKnowledgeBase("ws", "kb");
        verify(api).beginAssetUpload(eq("ws"), eq("kb"), isNull(), any());
        verify(api).completeAssetUpload(eq("ws"), eq("kb"), eq("asset"), any());
        verify(api).listAssets(eq("ws"), eq("kb"), any());
        verify(api).getAsset("ws", "kb", "asset");
        verify(api).updateAsset(eq("ws"), eq("kb"), eq("asset"), any());
        verify(api).deleteAsset("ws", "kb", "asset");
        verify(api).getAssetDownloadUrl("ws", "kb", "asset");
        verify(api).listChunks(eq("ws"), eq("kb"), any());
        verify(api).getChunk("ws", "kb", "asset", 1);
        verify(api).updateChunk(eq("ws"), eq("kb"), eq("asset"), eq(1), isNull(), any());
        verify(api).updateChunks(eq("ws"), eq("kb"), eq("asset"), any());
        verify(api).searchKnowledgeBase(eq("ws"), eq("kb"), any());
        verify(sources).createSource(eq("ws"), eq("kb"), any());
        verify(sources).listSources(eq("ws"), eq("kb"), any());
        verify(sources).getSource("ws", "kb", "source");
        verify(sources).updateSource(eq("ws"), eq("kb"), eq("source"), any());
        verify(sources).startSource("ws", "kb", "source");
        verify(sources).pauseSource("ws", "kb", "source");
        verify(sources).deleteSource("ws", "kb", "source");
    }

    @Test void lowerErrorAndRequestIdReachHttpCallerAndFailedDeleteRetainsLocalBookkeeping() throws Exception {
        TeaException error = new TeaException(Map.of("code", "Original.Delete.Error", "message", "original deletion detail",
                "data", Map.of("statusCode", 409, "RequestId", "upstream-id")));
        when(api.deleteKnowledgeBase("ws", "kb")).thenThrow(error);
        mvc.perform(delete(KB)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("Original.Delete.Error"))
                .andExpect(jsonPath("$.message").value("original deletion detail"))
                .andExpect(jsonPath("$.requestId").value("upstream-id"))
                .andExpect(jsonPath("$.successResponse").value(false));
        verify(access, never()).removeResource(any(), any(), any());
        doReturn(kb("kb")).when(api).deleteKnowledgeBase("ws", "kb");
        mvc.perform(delete(KB)).andExpect(status().isOk());
        var order = inOrder(api, access);
        order.verify(api, times(2)).deleteKnowledgeBase("ws", "kb");
        order.verify(access).removeResource("ws", TYPE, "kb");
    }

    @Test void uploadDownloadAreNotCachedAndFalseFilteringSurvivesBinding() throws Exception {
        mvc.perform(post(KB + "/assets/begin-upload").contentType(MediaType.APPLICATION_JSON).content("{\"fileName\":\"a.txt\"}"))
                .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"));
        mvc.perform(get(KB + "/assets/asset/download-url")).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"));
        mvc.perform(get(KB + "/chunks").param("enabled", "false").param("assetId", "asset"))
                .andExpect(status().isOk());
        var query = ArgumentCaptor.forClass(ListChunksParam.class);
        verify(api).listChunks(eq("ws"), eq("kb"), query.capture());
        assertThat(query.getValue().getEnabled()).isFalse();
        assertThat(query.getValue().getAssetId()).isEqualTo("asset");
    }

    @Test void sdkFailureWithoutAnHttpResponseKeepsOriginalCodeAndMessage() throws Exception {
        var client = new com.aliyun.teaopenapi.Client(
                new com.aliyun.teaopenapi.models.Config().setEndpoint("127.0.0.1:1"));
        // The official SDK rejects missing credentials before sending a network request.
        TeaException error = catchThrowableOfType(() -> client.callApi(
                new com.aliyun.teaopenapi.models.Params().setAction("GetEventStreaming")
                        .setVersion("2020-04-01").setProtocol("HTTPS").setMethod("POST")
                        .setPathname("/").setAuthType("AK").setStyle("RPC")
                        .setReqBodyType("formData").setBodyType("json"),
                new com.aliyun.teaopenapi.models.OpenApiRequest(),
                new com.aliyun.teautil.models.RuntimeOptions().setAutoretry(false)), TeaException.class);
        assertThat(error.getCode()).isEqualTo("InvalidCredentials");
        assertThat(error.getStatusCode()).isNull();
        assertThat(error.getData()).isNull();
        when(sources.getSource("ws", "kb", "source")).thenThrow(error);
        mvc.perform(get(KB + "/sources/source")).andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value(error.getCode()))
                .andExpect(jsonPath("$.message").value(error.getMessage()))
                .andExpect(jsonPath("$.httpStatusCode").value("500"))
                .andExpect(jsonPath("$.requestId").isNotEmpty())
                .andExpect(jsonPath("$.successResponse").value(false));
    }

    @Test void chunkContentEditPassesClientTokenAsQueryAndKeepsItOutOfTheBody() throws Exception {
        mvc.perform(patch(KB + "/assets/asset/chunks/1").param("clientToken", "edit +/& 中文")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"chunkToken\":\"version\",\"content\":\"new content\",\"enabled\":false}"))
                .andExpect(status().isOk());
        var body = ArgumentCaptor.forClass(UpdateChunkParam.class);
        verify(api).updateChunk(eq("ws"), eq("kb"), eq("asset"), eq(1), eq("edit +/& 中文"), body.capture());
        assertThat(body.getValue().getChunkToken()).isEqualTo("version");
        assertThat(body.getValue().getContent()).isEqualTo("new content");
        assertThat(body.getValue().getEnabled()).isFalse();
    }

    @Test void lowerHttpErrorWithoutARequestIdKeepsItsStatusCodeAndMessage() throws Exception {
        TeaException error = new TeaException(Map.of("code", "Original.Gateway.Error",
                "message", "original gateway detail", "data", Map.of("statusCode", 502)));
        when(api.getKnowledgeBase("ws", "kb")).thenThrow(error);
        mvc.perform(get(KB)).andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.code").value("Original.Gateway.Error"))
                .andExpect(jsonPath("$.message").value("original gateway detail"))
                .andExpect(jsonPath("$.httpStatusCode").value("502"))
                .andExpect(jsonPath("$.requestId").isNotEmpty())
                .andExpect(jsonPath("$.successResponse").value(false));
    }

    @Test void invalidRequiredFieldsAndPageLimitsFailBeforeUpstream() throws Exception {
        for (var route : List.of(get(ROOT).param("maxResults", "101"), json("POST", ROOT, "{}"),
                json("POST", KB + "/assets/begin-upload", "{}"), json("POST", KB + "/assets/asset/complete-upload", "{}"),
                json("POST", KB + "/search", "{}"), json("POST", KB + "/sources", "{}"))) {
            mvc.perform(route).andExpect(status().isBadRequest());
        }
        verifyNoInteractions(api, sources);
    }

    private static List<MockHttpServletRequestBuilder> resourceRoutes() {
        return List.of(get(KB), json("PATCH", KB, "{}"), delete(KB),
                json("POST", KB + "/assets/begin-upload", "{\"fileName\":\"a.txt\"}"),
                json("POST", KB + "/assets/asset/complete-upload", "{\"uploadId\":\"upload\"}"),
                get(KB + "/assets"), get(KB + "/assets/asset"), json("PATCH", KB + "/assets/asset", "{}"),
                delete(KB + "/assets/asset"), get(KB + "/assets/asset/download-url"), get(KB + "/chunks"),
                get(KB + "/assets/asset/chunks/1"), json("PATCH", KB + "/assets/asset/chunks/1", "{\"chunkToken\":\"token\",\"enabled\":false}"),
                json("PATCH", KB + "/assets/asset/chunks", "{\"chunks\":[{\"chunkSeq\":1,\"chunkToken\":\"token\",\"enabled\":false}]}"),
                json("POST", KB + "/search", "{\"query\":\"question\"}"),
                json("POST", KB + "/sources", "{\"eventStreamingName\":\"source\",\"roleName\":\"role\",\"source\":{\"sourceOSSParameters\":{\"bucketName\":\"bucket\"}}}"),
                get(KB + "/sources"), get(KB + "/sources/source"),
                json("PUT", KB + "/sources/source", "{\"roleName\":\"role\",\"source\":{}}"),
                post(KB + "/sources/source/start"), post(KB + "/sources/source/pause"), delete(KB + "/sources/source"));
    }
    private static MockHttpServletRequestBuilder json(String method, String path, String body) {
        return request(HttpMethod.valueOf(method), path).contentType(MediaType.APPLICATION_JSON).content(body);
    }
    private static KnowledgeBaseResult kb(String id) {
        var result = new KnowledgeBaseResult(); result.setKnowledgeBaseId(id); result.setName("知识库"); return result;
    }
}
