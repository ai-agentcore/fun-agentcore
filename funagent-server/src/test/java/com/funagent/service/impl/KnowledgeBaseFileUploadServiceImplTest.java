package com.funagent.service.impl;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.aliyun.tea.TeaException;
import com.funagent.core.exception.OssFileUploadException;
import com.funagent.dto.params.agentcore.knowledgebase.BeginAssetUploadParam;
import com.funagent.dto.params.agentcore.knowledgebase.CompleteAssetUploadParam;
import com.funagent.dto.result.agentcore.knowledgebase.AssetResult;
import com.funagent.dto.result.agentcore.knowledgebase.BeginAssetUploadResult;
import com.funagent.service.AgentCoreKnowledgeBaseApi;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;

class KnowledgeBaseFileUploadServiceImplTest {
    private final AgentCoreKnowledgeBaseApi api = mock(AgentCoreKnowledgeBaseApi.class);
    private final KnowledgeBaseFileUploadServiceImpl service = new KnowledgeBaseFileUploadServiceImpl(api, new com.funagent.service.SignedOssFileUploadService());
    private final BeginAssetUploadParam params = new BeginAssetUploadParam();
    private final MockMultipartFile file = new MockMultipartFile("file", "资料.md", "application/octet-stream", "测试原始字节".getBytes(StandardCharsets.UTF_8));
    private final AtomicInteger requests = new AtomicInteger();
    private HttpServer oss;
    private int status = 200;
    private String responseBody = "";
    private String receivedMethod;
    private String receivedQuery;
    private String receivedType;
    private String receivedForbid;
    private String receivedAuth;
    private String receivedCookie;
    private byte[] receivedBytes;
    private String redirectedPath;

    @BeforeEach void setup() throws Exception {
        params.setFileName("资料.md");
        oss = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        oss.createContext("/", exchange -> {
            requests.incrementAndGet(); receivedMethod = exchange.getRequestMethod();
            receivedQuery = exchange.getRequestURI().getRawQuery();
            receivedType = exchange.getRequestHeaders().getFirst("Content-Type");
            receivedForbid = exchange.getRequestHeaders().getFirst("x-oss-forbid-overwrite");
            receivedAuth = exchange.getRequestHeaders().getFirst("Authorization");
            receivedCookie = exchange.getRequestHeaders().getFirst("Cookie");
            receivedBytes = exchange.getRequestBody().readAllBytes();
            exchange.getResponseHeaders().add("x-oss-request-id", "original-oss-request");
            if (redirectedPath != null) exchange.getResponseHeaders().add("Location", redirectedPath);
            byte[] body = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, body.length == 0 ? -1 : body.length);
            exchange.getResponseBody().write(body); exchange.close();
        });
        oss.start();
    }

    @AfterEach void cleanup() { oss.stop(0); }

    private BeginAssetUploadResult ticket(String stage) {
        var ticket = new BeginAssetUploadResult(); ticket.setAssetId("asset"); ticket.setUploadId("upload");
        ticket.setStatus(stage);
        if ("UPLOADING".equals(stage)) {
            ticket.setUploadUrl("http://127.0.0.1:" + oss.getAddress().getPort() + "/original?Signature=a%2Bb%2F%3D&token=opaque");
            ticket.setHeaders(Map.of("Content-Type", "text/markdown", "x-oss-forbid-overwrite", "true"));
        }
        when(api.beginAssetUpload("ws", "kb", "token", params)).thenReturn(ticket);
        return ticket;
    }

    @Test void transfersRawFileWithUnchangedSignedQueryAndHeadersThenConfirms() throws Exception {
        ticket("UPLOADING"); var result = new AssetResult(); result.setStatus("PROCESSING");
        when(api.completeAssetUpload(eq("ws"), eq("kb"), eq("asset"), any())).thenReturn(result);
        assertThat(service.upload("ws", "kb", "token", params, file)).isSameAs(result);
        assertThat(receivedMethod).isEqualTo("PUT");
        assertThat(receivedQuery).isEqualTo("Signature=a%2Bb%2F%3D&token=opaque");
        assertThat(receivedType).isEqualTo("text/markdown"); assertThat(receivedForbid).isEqualTo("true");
        assertThat(receivedBytes).isEqualTo(file.getBytes());
        assertThat(receivedAuth).isNull(); assertThat(receivedCookie).isNull();
        var complete = ArgumentCaptor.forClass(CompleteAssetUploadParam.class);
        verify(api).completeAssetUpload(eq("ws"), eq("kb"), eq("asset"), complete.capture());
        assertThat(complete.getValue().getUploadId()).isEqualTo("upload");
    }

    @Test void keepsOssFailureBodyCodeStatusAndRequestIdAndDoesNotConfirm() {
        ticket("UPLOADING"); status = 403;
        responseBody = "<Error><Code>SignatureDoesNotMatch</Code><Message>original signature detail</Message></Error>";
        assertThatThrownBy(() -> service.upload("ws", "kb", "token", params, file))
                .isInstanceOfSatisfying(OssFileUploadException.class, error -> {
                    assertThat(error.getMessage()).isEqualTo(responseBody);
                    assertThat(error.getCode()).isEqualTo("SignatureDoesNotMatch");
                    assertThat(error.getStatusCode()).isEqualTo(403);
                    assertThat(error.getRequestId()).isEqualTo("original-oss-request");
                });
        verify(api, never()).completeAssetUpload(any(), any(), any(), any());
    }

    @Test void retryAfterSuccessfulPutAndFailedConfirmationCompletesTheSameUpload() {
        ticket("UPLOADING"); var upstream = new TeaException(Map.of("code", "Original.Complete.Error", "message", "original detail"));
        var result = new AssetResult(); result.setStatus("PROCESSING");
        when(api.completeAssetUpload(eq("ws"), eq("kb"), eq("asset"), any())).thenThrow(upstream).thenReturn(result);
        assertThatThrownBy(() -> service.upload("ws", "kb", "token", params, file)).isSameAs(upstream);
        status = 409; responseBody = "<Error><Code>FileAlreadyExists</Code></Error>";
        assertThat(service.upload("ws", "kb", "token", params, file)).isSameAs(result);
        verify(api, times(2)).beginAssetUpload("ws", "kb", "token", params);
        verify(api, times(2)).completeAssetUpload(eq("ws"), eq("kb"), eq("asset"), any());
        assertThat(requests.get()).isEqualTo(2);
    }

    @Test void otherConflictsAreNotTreatedAsSuccessfulUploads() {
        ticket("UPLOADING"); status = 409; responseBody = "<Error><Code>FileImmutable</Code></Error>";
        assertThatThrownBy(() -> service.upload("ws", "kb", "token", params, file)).hasMessage(responseBody);
        verify(api, never()).completeAssetUpload(any(), any(), any(), any());
    }

    @Test void plainHttpFailuresArePreservedAndRedirectsAreNotFollowed() {
        ticket("UPLOADING"); status = 307; responseBody = "original redirect body"; redirectedPath = "/another-destination";
        assertThatThrownBy(() -> service.upload("ws", "kb", "token", params, file))
                .isInstanceOfSatisfying(OssFileUploadException.class, e -> {
                    assertThat(e.getCode()).isEqualTo("307"); assertThat(e.getMessage()).isEqualTo(responseBody);
                });
        assertThat(requests.get()).isEqualTo(1);
    }

    @Test void pendingReplayOnlyConfirmsWithoutAnotherPut() {
        ticket("PENDING"); service.upload("ws", "kb", "token", params, file);
        verify(api).completeAssetUpload(eq("ws"), eq("kb"), eq("asset"), any());
        assertThat(requests.get()).isZero();
    }

    @ParameterizedTest @ValueSource(strings = {"PROCESSING", "COMPLETED", "FAILED"})
    void processingOrTerminalReplayReturnsCurrentAssetWithoutPutOrComplete(String status) {
        ticket(status); var asset = new AssetResult(); asset.setStatus(status);
        when(api.getAsset("ws", "kb", "asset")).thenReturn(asset);
        assertThat(service.upload("ws", "kb", "token", params, file)).isSameAs(asset);
        verify(api, never()).completeAssetUpload(any(), any(), any(), any());
        assertThat(requests.get()).isZero();
    }

    @Test void sourceVersionDeduplicationDoesNotReconfirm() {
        ticket("PENDING"); params.setSourceETag("source-v1"); service.upload("ws", "kb", "token", params, file);
        verify(api).getAsset("ws", "kb", "asset");
        verify(api, never()).completeAssetUpload(any(), any(), any(), any());
        assertThat(requests.get()).isZero();
    }

    @Test void replacementUsesExistingAssetAndSdkFailureDoesNotSendAnyFile() {
        params.setAssetId("existing-asset"); params.setOverwrite(true);
        var error = new TeaException(Map.of("code", "Original.Begin.Error", "message", "original begin detail"));
        when(api.beginAssetUpload("ws", "kb", "token", params)).thenThrow(error);
        assertThatThrownBy(() -> service.upload("ws", "kb", "token", params, file)).isSameAs(error);
        verify(api).beginAssetUpload("ws", "kb", "token", params);
        assertThat(requests.get()).isZero();
    }
}
