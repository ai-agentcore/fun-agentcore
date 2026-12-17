package com.funagent.controller.developer;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.funagent.core.advice.ExceptionAdvice;
import com.funagent.core.advice.ResponseWrapAdvice;
import com.funagent.core.annotation.DeveloperAuth;
import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import com.funagent.core.exception.OssFileUploadException;
import com.funagent.dto.params.agentcore.knowledgebase.BeginAssetUploadParam;
import com.funagent.dto.result.agentcore.knowledgebase.AssetResult;
import com.funagent.service.AgentCoreAccessControlService;
import com.funagent.service.KnowledgeBaseFileUploadService;
import com.funagent.support.enums.AgentCoreResourceType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

class DeveloperKnowledgeBaseUploadControllerTest {
    private static final String PATH = "/developer/workspaces/ws/knowledge-bases/kb/assets/upload";
    private final AgentCoreAccessControlService access = mock(AgentCoreAccessControlService.class);
    private final KnowledgeBaseFileUploadService uploads = mock(KnowledgeBaseFileUploadService.class);
    private final MockMultipartFile file = new MockMultipartFile("file", "doc.md", "application/octet-stream", new byte[] {1, 2, 3});
    private MockMvc mvc;

    @BeforeEach void setup() {
        var negotiation = new org.springframework.web.accept.ContentNegotiationManagerFactoryBean();
        negotiation.setDefaultContentType(MediaType.APPLICATION_JSON);
        negotiation.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new DeveloperKnowledgeBaseUploadController(access, uploads))
                .setContentNegotiationManager(negotiation.getObject())
                .setControllerAdvice(new ResponseWrapAdvice(), new ExceptionAdvice()).build();
    }

    private MockMultipartFile params(String json) {
        return new MockMultipartFile("params", "", "application/json", json.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    @Test void multipartBindsOwnedDtoAndChecksKnowledgeBaseBeforeUpload() throws Exception {
        assertThat(DeveloperKnowledgeBaseUploadController.class.isAnnotationPresent(DeveloperAuth.class)).isTrue();
        var result = new AssetResult(); result.setAssetId("asset"); result.setStatus("PROCESSING");
        when(uploads.upload(eq("ws"), eq("kb"), eq("stable-token"), any(), any())).thenReturn(result);
        mvc.perform(multipart(PATH).file(file).file(params("{\"fileName\":\"doc.md\",\"assetId\":\"old\",\"overwrite\":true,\"metadata\":[{\"key\":\"category\",\"value\":\"docs\"}]}"))
                        .param("clientToken", "stable-token").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.data.assetId").value("asset"))
                .andExpect(jsonPath("$.data.status").value("PROCESSING"));
        var body = ArgumentCaptor.forClass(BeginAssetUploadParam.class);
        var order = inOrder(access, uploads);
        order.verify(access).assertCurrentUserResourceAccess("ws", AgentCoreResourceType.KNOWLEDGE_BASE, "kb");
        order.verify(uploads).upload(eq("ws"), eq("kb"), eq("stable-token"), body.capture(), eq(file));
        assertThat(body.getValue().getAssetId()).isEqualTo("old"); assertThat(body.getValue().getOverwrite()).isTrue();
        assertThat(body.getValue().getMetadata().get(0).getValue()).isEqualTo("docs");
    }

    @Test void unauthorizedKnowledgeBaseNeverReachesUploadService() throws Exception {
        doThrow(new BusinessException(ErrorCode.FORBIDDEN, "未获得知识库权限"))
                .when(access).assertCurrentUserResourceAccess("ws", AgentCoreResourceType.KNOWLEDGE_BASE, "kb");
        mvc.perform(multipart(PATH).file(file).file(params("{\"fileName\":\"doc.md\"}")).param("clientToken", "token"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(uploads);
    }

    @Test void missingPartsInvalidDtoAndMissingTokenAreBadRequestsBeforeAnyServiceCall() throws Exception {
        mvc.perform(multipart(PATH).file(params("{\"fileName\":\"doc.md\"}")).param("clientToken", "token")).andExpect(status().isBadRequest());
        mvc.perform(multipart(PATH).file(file).param("clientToken", "token")).andExpect(status().isBadRequest());
        mvc.perform(multipart(PATH).file(file).file(params("{}")).param("clientToken", "token")).andExpect(status().isBadRequest());
        mvc.perform(multipart(PATH).file(file).file(params("{\"fileName\":\"doc.md\"}"))).andExpect(status().isBadRequest());
        verifyNoInteractions(access, uploads);
    }

    @Test void originalOssFailureReachesTheCallerWithoutRewritingItsBody() throws Exception {
        String xml = "<Error><Code>AccessDenied</Code><Message>original OSS detail</Message></Error>";
        when(uploads.upload(any(), any(), any(), any(), any())).thenThrow(new OssFileUploadException(403, xml, "oss-request"));
        mvc.perform(multipart(PATH).file(file).file(params("{\"fileName\":\"doc.md\"}")).param("clientToken", "token"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.message").value(xml))
                .andExpect(jsonPath("$.code").value("AccessDenied"))
                .andExpect(jsonPath("$.requestId").value("oss-request"));
    }

    @Test void multipartSizeFailureIsReportedAsPayloadTooLarge() throws Exception {
        when(uploads.upload(any(), any(), any(), any(), any())).thenThrow(new MaxUploadSizeExceededException(50 * 1024 * 1024));
        mvc.perform(multipart(PATH).file(file).file(params("{\"fileName\":\"doc.md\"}")).param("clientToken", "token"))
                .andExpect(status().isPayloadTooLarge());
    }
}
