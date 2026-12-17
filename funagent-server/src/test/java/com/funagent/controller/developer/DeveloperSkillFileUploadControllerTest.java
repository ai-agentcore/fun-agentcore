package com.funagent.controller.developer;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.aliyun.agentcore20260804.models.*;
import com.aliyun.tea.TeaException;
import com.funagent.core.advice.ExceptionAdvice;
import com.funagent.core.advice.ResponseWrapAdvice;
import com.funagent.core.annotation.DeveloperAuth;
import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import com.funagent.service.*;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.*;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/** Real multipart binding, production services/advice and an OSS HTTP server with no CORS headers. */
class DeveloperSkillFileUploadControllerTest {
    private static final String PATH = "/developer/workspaces/ws/skill-actions/upload";
    private final AgentCoreApiService api = mock(AgentCoreApiService.class);
    private final AgentCoreAccessControlService access = mock(AgentCoreAccessControlService.class);
    private final MockMultipartFile file = new MockMultipartFile("file", "skill.zip", "application/octet-stream",
            "synthetic archive".getBytes(StandardCharsets.UTF_8));
    private final AtomicInteger requests = new AtomicInteger();
    private HttpServer oss;
    private MockMvc mvc;
    private GetSkillImportFileUrlResponseBody.GetSkillImportFileUrlResponseBodyData ticket;
    private int status = 200;
    private String responseBody = "";
    private byte[] received;
    private String method, query, contentType, authorization, cookie, origin;

    @BeforeEach void setup() throws Exception {
        oss = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        oss.createContext("/", exchange -> {
            requests.incrementAndGet(); method = exchange.getRequestMethod();
            query = exchange.getRequestURI().getRawQuery();
            contentType = exchange.getRequestHeaders().getFirst("Content-Type");
            authorization = exchange.getRequestHeaders().getFirst("Authorization");
            cookie = exchange.getRequestHeaders().getFirst("Cookie");
            origin = exchange.getRequestHeaders().getFirst("Origin");
            received = exchange.getRequestBody().readAllBytes();
            exchange.getResponseHeaders().add("x-oss-request-id", "oss-request");
            if (status == 302) exchange.getResponseHeaders().add("Location", "/redirected");
            byte[] body = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, body.length == 0 ? -1 : body.length);
            exchange.getResponseBody().write(body); exchange.close();
        });
        oss.start();
        ticket = new GetSkillImportFileUrlResponseBody.GetSkillImportFileUrlResponseBodyData()
                .setUploadUrl("http://127.0.0.1:" + oss.getAddress().getPort() + "/archive?Signature=a%2Bb%2F%3D&token=opaque")
                .setContentType("application/zip").setMaxSize("31457280").setOssObjectName("imports/skill.zip");
        when(api.getSkillImportFileUrl(eq("ws"), any())).thenReturn(new GetSkillImportFileUrlResponse()
                .setBody(new GetSkillImportFileUrlResponseBody().setData(ticket)));
        when(api.precheckSkillUploadViaOss(eq("ws"), any())).thenReturn(new PrecheckSkillUploadViaOssResponse()
                .setBody(new PrecheckSkillUploadViaOssResponseBody().setData(List.of(
                        new PrecheckSkillUploadViaOssResponseBody.PrecheckSkillUploadViaOssResponseBodyData()
                                .setSkillName("example").setPrecheckCode("DRAFT_EXISTS").setTargetVersion("1.0.0")))));
        var skills = new AgentCoreSkillService(api, access);
        var files = new SkillFileUploadService(api, skills, new SignedOssFileUploadService());
        var negotiation = new org.springframework.web.accept.ContentNegotiationManagerFactoryBean();
        negotiation.setDefaultContentType(MediaType.APPLICATION_JSON); negotiation.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new DeveloperAgentCoreSkillActionController(api, access, skills, files))
                .setContentNegotiationManager(negotiation.getObject())
                .setControllerAdvice(new ResponseWrapAdvice(), new ExceptionAdvice()).build();
    }

    @AfterEach void cleanup() { oss.stop(0); }

    @Test void uploadsWithoutOssCorsAndReturnsPrecheckWithoutCreatingOrOverwritingSkill() throws Exception {
        assertThat(DeveloperAgentCoreSkillActionController.class.isAnnotationPresent(DeveloperAuth.class)).isTrue();
        mvc.perform(multipart(PATH).file(file).header("Cookie", "local-session").header("Authorization", "Bearer local-token"))
                .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.data.ossObjectName").value("imports/skill.zip"))
                .andExpect(jsonPath("$.data.items[0].skillName").value("example"))
                .andExpect(jsonPath("$.data.items[0].precheckCode").value("DRAFT_EXISTS"))
                .andExpect(jsonPath("$.data.items[0].targetVersion").value("1.0.0"))
                .andExpect(jsonPath("$.data.uploadUrl").doesNotExist());
        assertThat(method).isEqualTo("PUT"); assertThat(requests.get()).isEqualTo(1);
        assertThat(query).isEqualTo("Signature=a%2Bb%2F%3D&token=opaque");
        assertThat(contentType).isEqualTo("application/zip"); assertThat(received).isEqualTo(file.getBytes());
        assertThat(authorization).isNull(); assertThat(cookie).isNull(); assertThat(origin).isNull();
        var order = inOrder(access, api);
        order.verify(access).assertCurrentUserWorkspaceAccess("ws");
        order.verify(api).getSkillImportFileUrl(eq("ws"), argThat(p -> "application/zip".equals(p.getContentType())));
        order.verify(access).assertCurrentUserWorkspaceAccess("ws");
        order.verify(api).precheckSkillUploadViaOss(eq("ws"), argThat(p -> "imports/skill.zip".equals(p.getBody().getOssObjectName())));
        verify(api, never()).uploadSkillViaOss(any(), any());
        verify(access, never()).assertCurrentUserCreateQuota(any(), any());
        verify(access, never()).recordCurrentUserCreatedResource(any(), any(), any(), any());
    }

    @Test void workspaceDenialStopsBeforeSigningOrUploading() throws Exception {
        doThrow(new BusinessException(ErrorCode.FORBIDDEN, "workspace denied")).when(access).assertCurrentUserWorkspaceAccess("ws");
        mvc.perform(multipart(PATH).file(file)).andExpect(status().isForbidden());
        verifyNoInteractions(api); assertThat(requests.get()).isZero();
    }

    @Test void requiresMultipartFileBeforeAnyCloudCall() throws Exception {
        mvc.perform(multipart(PATH)).andExpect(status().isBadRequest());
        verifyNoInteractions(api, access);
    }

    @Test void enforcesAgentCoreNumericByteLimitBeforeSendingFile() throws Exception {
        ticket.setMaxSize("2");
        mvc.perform(multipart(PATH).file(file)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("代码包超过大小限制（2）"));
        assertThat(requests.get()).isZero(); verify(api, never()).precheckSkillUploadViaOss(any(), any());
    }

    @Test void optionalSizeLimitCanBeAbsent() throws Exception {
        ticket.setMaxSize(null);
        mvc.perform(multipart(PATH).file(file)).andExpect(status().isOk());
    }

    @Test void ossFailurePreservesOriginalBodyCodeStatusAndRequestIdWithoutPrecheck() throws Exception {
        status = 403; responseBody = "<Error><Code>AccessDenied</Code><Message>original OSS detail</Message></Error>";
        mvc.perform(multipart(PATH).file(file)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(responseBody)).andExpect(jsonPath("$.code").value("AccessDenied"))
                .andExpect(jsonPath("$.requestId").value("oss-request"));
        verify(api, never()).precheckSkillUploadViaOss(any(), any());
    }

    @Test void signedUploadRedirectIsNotFollowedOrRetried() throws Exception {
        status = 302; responseBody = "original redirect";
        mvc.perform(multipart(PATH).file(file)).andExpect(status().isFound())
                .andExpect(jsonPath("$.message").value(responseBody));
        assertThat(requests.get()).isEqualTo(1); verify(api, never()).precheckSkillUploadViaOss(any(), any());
    }

    @Test void sdkFailureBeforeSigningNeverUploadsAndKeepsDetails() throws Exception {
        var error = new TeaException(Map.of("code", "Original.Sign.Error", "message", "original signing detail"));
        error.setStatusCode(400);
        when(api.getSkillImportFileUrl(any(), any())).thenThrow(error);
        mvc.perform(multipart(PATH).file(file)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("Original.Sign.Error"))
                .andExpect(jsonPath("$.message").value("original signing detail"));
        assertThat(requests.get()).isZero(); verify(api, never()).precheckSkillUploadViaOss(any(), any());
    }

    @Test void precheckFailureIsNotChangedIntoSuccessfulUpload() throws Exception {
        var error = new TeaException(Map.of("code", "Original.Precheck.Error", "message", "invalid Skill archive"));
        error.setStatusCode(400);
        error.setData(Map.of("RequestId", "precheck-request"));
        when(api.precheckSkillUploadViaOss(any(), any())).thenThrow(error);
        mvc.perform(multipart(PATH).file(file)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("Original.Precheck.Error"))
                .andExpect(jsonPath("$.message").value("invalid Skill archive"))
                .andExpect(jsonPath("$.requestId").value("precheck-request"));
        verify(api, never()).uploadSkillViaOss(any(), any());
    }
}
