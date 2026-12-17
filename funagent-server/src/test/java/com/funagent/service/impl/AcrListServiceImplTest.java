package com.funagent.service.impl;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.aliyun.cr20181201.Client;
import com.aliyun.tea.TeaException;
import com.aliyun.teaopenapi.models.Config;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.funagent.client.InfrastructureClientFactory;
import com.funagent.core.exception.BusinessException;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.IntStream;
import org.junit.jupiter.api.*;

class AcrListServiceImplTest {
    private static final ObjectMapper JSON = new ObjectMapper();
    private HttpServer server;
    private AcrListServiceImpl service;
    private InfrastructureClientFactory factory;
    private Client sdk;
    private final List<Map<String, String>> calls = new ArrayList<>();
    private boolean paginate;
    private boolean rejected;
    private String businessRejectedAction;

    @BeforeEach void setup() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            var params = form(exchange.getRequestURI().getRawQuery());
            params.putAll(form(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)));
            String action = exchange.getRequestHeaders().getFirst("x-acs-action");
            params.put("_action", action);
            params.put("_version", exchange.getRequestHeaders().getFirst("x-acs-version"));
            params.put("_authorization", exchange.getRequestHeaders().getFirst("Authorization"));
            calls.add(params);
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("RequestId", "acr-request");
            if (action.equals(businessRejectedAction)) {
                body.put("Code", "Forbidden.Acr.Business"); body.put("IsSuccess", false);
            } else if (rejected) {
                body.put("Code", "Forbidden.Acr"); body.put("Message", "original acr permission detail");
            } else {
                int size = paginate && "1".equals(params.get("PageNo")) ? 100 : 1;
                Map<String, Object> item = switch (action) {
                    case "ListInstance" -> Map.of("InstanceId", "cri", "InstanceName", "registry", "InstanceStatus", "RUNNING");
                    case "ListRepository" -> Map.of("RepoId", "repo", "RepoNamespaceName", "namespace", "RepoName", "name", "RepoType", "PRIVATE");
                    case "ListRepoTag" -> Map.of("Tag", "v1", "ImageSize", 123L, "Digest", "sha256:123", "ImageUpdate", "2026-11-27");
                    default -> throw new AssertionError(action);
                };
                body.put(switch (action) { case "ListInstance" -> "Instances"; case "ListRepository" -> "Repositories"; default -> "Images"; },
                        IntStream.range(0, size).mapToObj(i -> item).toList());
                body.put("IsSuccess", true);
            }
            byte[] bytes = JSON.writeValueAsBytes(body);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(rejected ? 403 : 200, bytes.length);
            try (var out = exchange.getResponseBody()) { out.write(bytes); }
            exchange.close();
        });
        server.start();
        factory = mock(InfrastructureClientFactory.class);
        sdk = spy(new Client(new Config().setAccessKeyId("local-acr-key").setAccessKeySecret("local-acr-secret")
                .setProtocol("http").setRegionId("cn-hangzhou").setEndpoint("127.0.0.1:" + server.getAddress().getPort())));
        when(factory.acr()).thenReturn(sdk);
        when(factory.regionId()).thenReturn("cn-hangzhou");
        service = new AcrListServiceImpl(factory);
    }
    @AfterEach void close() { server.stop(0); }

    @Test void mapsEnterpriseInstanceRepositoryAndTagUsingGeneratedSdk() throws Exception {
        var instance = service.listInstances().get(0);
        assertThat(instance.getInstanceName()).isEqualTo("registry");
        assertThat(instance.getInstanceStatus()).isEqualTo("RUNNING");
        var repo = service.listRepositories("enterprise", " cri ").get(0);
        assertThat(repo.getRepoId()).isEqualTo("repo");
        assertThat(repo.getRepoNamespace()).isEqualTo("namespace");
        assertThat(repo.getRepoName()).isEqualTo("name");
        assertThat(repo.getRepoType()).isEqualTo("PRIVATE");
        assertThat(repo.getRepoDomain()).isEqualTo("registry-registry-vpc.cn-hangzhou.cr.aliyuncs.com");
        var tag = service.listImageTags("enterprise", " cri ", " repo ", null, null).get(0);
        assertThat(tag.getTag()).isEqualTo("v1");
        assertThat(tag.getImageSize()).isEqualTo(123L);
        assertThat(tag.getDigest()).isEqualTo("sha256:123");
        assertThat(tag.getImageUpdate()).isEqualTo("2026-11-27");
        assertThat(calls).allSatisfy(call -> {
            assertThat(call).containsEntry("PageSize", "100").containsEntry("PageNo", "1").containsEntry("_version", "2018-12-01");
            assertThat(call.get("_authorization")).isNotBlank();
        });
        assertThat(calls.get(2)).containsEntry("InstanceId", "cri");
        assertThat(calls.get(3)).containsEntry("InstanceId", "cri").containsEntry("RepoId", "repo");
        verify(sdk, times(2)).listInstanceWithOptions(any(), any());
        verify(sdk).listRepositoryWithOptions(any(), any());
        verify(sdk).listRepoTagWithOptions(any(), any());
    }

    @Test void allThreeCatalogsRetainPageNumberAndShortPageTermination() {
        paginate = true;
        assertThat(service.listInstances()).hasSize(101);
        assertThat(service.listRepositories("enterprise", "cri")).hasSize(101);
        assertThat(service.listImageTags("enterprise", "cri", "repo", null, null)).hasSize(101);
        for (String action : List.of("ListInstance", "ListRepository", "ListRepoTag")) {
            assertThat(calls.stream().filter(call -> action.equals(call.get("_action"))).map(call -> call.get("PageNo")))
                    .contains("1", "2").doesNotContain("3");
        }
    }

    @Test void personalIsRejectedBeforeAnyCloudCall() {
        assertThatThrownBy(() -> service.listRepositories("personal", null)).isInstanceOf(BusinessException.class).hasMessageContaining("不支持个人版");
        assertThatThrownBy(() -> service.listImageTags("personal", null, null, "namespace", "name"))
                .isInstanceOf(BusinessException.class).hasMessageContaining("不支持个人版");
        assertThat(calls).isEmpty();
        verifyNoInteractions(factory);
    }

    @Test void enterpriseIdentifiersRemainRequired() {
        assertThatThrownBy(() -> service.listRepositories("enterprise", " ")).isInstanceOf(BusinessException.class).hasMessageContaining("instanceId");
        assertThatThrownBy(() -> service.listImageTags("enterprise", "cri", null, null, null))
                .isInstanceOf(BusinessException.class).hasMessageContaining("repoId");
        verifyNoInteractions(factory);
    }

    @Test void upstreamErrorKeepsCodeDetailAndRequestId() {
        rejected = true;
        assertThatThrownBy(service::listInstances).isInstanceOfSatisfying(TeaException.class, error -> {
            assertThat(error.getCode()).isEqualTo("Forbidden.Acr");
            assertThat(error.getMessage()).contains("original acr permission detail");
            assertThat(error.getData()).containsEntry("RequestId", "acr-request");
            assertThat(error.getStatusCode()).isEqualTo(403);
        });
    }

    @Test void instanceLookupFailureIsNotSwallowedWhenListingRepositories() {
        rejected = true;
        assertThatThrownBy(() -> service.listRepositories("enterprise", "cri")).isInstanceOf(TeaException.class)
                .hasMessageContaining("original acr permission detail");
        assertThat(calls).extracting(call -> call.get("_action")).containsExactly("ListInstance");
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {"ListInstance", "ListRepository", "ListRepoTag"})
    void businessFailureDoesNotBecomeAnEmptyListOrNullPointerException(String action) {
        businessRejectedAction = action;
        assertThatThrownBy(() -> {
            switch (action) {
                case "ListInstance" -> service.listInstances();
                case "ListRepository" -> service.listRepositories("enterprise", "cri");
                case "ListRepoTag" -> service.listImageTags("enterprise", "cri", "repo", null, null);
            }
        }).isInstanceOfSatisfying(TeaException.class, error -> {
            assertThat(error.getCode()).isEqualTo("Forbidden.Acr.Business");
            assertThat(error.getMessage()).isEqualTo("Forbidden.Acr.Business");
            assertThat(error.getStatusCode()).isEqualTo(200);
            assertThat(error.getData()).containsEntry("RequestId", "acr-request");
        });
    }

    private static Map<String, String> form(String value) {
        Map<String, String> result = new LinkedHashMap<>();
        if (value == null || value.isEmpty()) return result;
        for (String p : value.split("&")) {
            String[] pair = p.split("=", 2);
            result.put(URLDecoder.decode(pair[0], StandardCharsets.UTF_8), URLDecoder.decode(pair[1], StandardCharsets.UTF_8));
        }
        return result;
    }
}
