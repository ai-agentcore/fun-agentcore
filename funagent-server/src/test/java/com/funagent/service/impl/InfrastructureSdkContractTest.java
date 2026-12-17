package com.funagent.service.impl;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.aliyun.tea.TeaException;
import com.aliyun.teaopenapi.models.Config;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.funagent.client.InfrastructureClientFactory;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.junit.jupiter.api.*;

/** Runs generated OpenSDK methods against local HTTP to verify the actual wire contract. */
class InfrastructureSdkContractTest {
    private HttpServer server;
    private VpcListServiceImpl service;
    private final List<Map<String, String>> calls = new ArrayList<>();
    private boolean rejected;

    @BeforeEach void setup() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            var params = form(exchange.getRequestURI().getRawQuery());
            params.putAll(form(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)));
            String action = exchange.getRequestHeaders().getFirst("x-acs-action");
            params.put("_action", action);
            params.put("_version", exchange.getRequestHeaders().getFirst("x-acs-version"));
            params.put("_authorization", exchange.getRequestHeaders().getFirst("Authorization"));
            params.put("_sts", exchange.getRequestHeaders().getFirst("x-acs-security-token"));
            calls.add(params);
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("RequestId", "infrastructure-request");
            if (rejected) {
                body.put("Code", "Forbidden.Infrastructure"); body.put("Message", "original infrastructure error");
            } else {
                body.put("TotalCount", 0);
                switch (action) {
                    case "DescribeVpcs" -> body.put("Vpcs", Map.of("Vpc", List.of()));
                    case "DescribeVSwitches" -> body.put("VSwitches", Map.of("VSwitch", List.of()));
                    case "DescribeNatGateways" -> body.put("NatGateways", Map.of("NatGateway", List.of()));
                    case "DescribeSecurityGroups" -> body.put("SecurityGroups", Map.of("SecurityGroup", List.of()));
                    case "DescribeFileSystems" -> body.put("FileSystems", Map.of("FileSystem", List.of()));
                    case "ListAccessPoints" -> body.put("AccessPoints", List.of());
                    default -> throw new AssertionError(action);
                }
            }
            byte[] bytes = new ObjectMapper().writeValueAsBytes(body);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(rejected ? 403 : 200, bytes.length);
            try (var out = exchange.getResponseBody()) { out.write(bytes); }
            exchange.close();
        });
        server.start();
        var factory = mock(InfrastructureClientFactory.class);
        when(factory.vpc()).thenReturn(new com.aliyun.vpc20160428.Client(config()));
        when(factory.ecs()).thenReturn(new com.aliyun.ecs20140526.Client(config()));
        when(factory.nas()).thenReturn(new com.aliyun.nas20170626.Client(config()));
        when(factory.regionId()).thenReturn("cn-hangzhou");
        service = new VpcListServiceImpl(factory);
    }
    @AfterEach void close() { server.stop(0); }

    @Test void everyInfrastructureActionUsesTheGeneratedSdkWithFiltersAndSigning() {
        assertThat(service.listVpcs()).isEmpty();
        assertThat(service.listVSwitches("vpc")).isEmpty();
        assertThat(service.checkPublicNat("vpc").getHasPublicNat()).isFalse();
        assertThat(service.listSecurityGroups("vpc")).isEmpty();
        assertThat(service.listNasMountTargets("vpc")).isEmpty();
        assertThat(service.listAgenticFsFileSystems()).isEmpty();
        assertThat(service.listAgenticFsAccessPoints("fs", "vpc")).isEmpty();
        assertThat(calls).extracting(call -> call.get("_action")).containsExactly("DescribeVpcs", "DescribeVSwitches",
                "DescribeNatGateways", "DescribeSecurityGroups", "DescribeFileSystems", "DescribeFileSystems", "ListAccessPoints");
        assertThat(calls).allSatisfy(call -> {
            assertThat(call.get("_authorization")).isNotBlank();
            assertThat(call.get("_sts")).isEqualTo("local-infrastructure-token");
        });
        for (int i = 0; i < 3; i++) {
            assertThat(calls.get(i)).containsEntry("_version", "2016-04-28").containsEntry("RegionId", "cn-hangzhou")
                    .containsEntry("PageNumber", "1").containsEntry("PageSize", "50");
        }
        assertThat(calls.get(1)).containsEntry("VpcId", "vpc");
        assertThat(calls.get(2)).containsEntry("VpcId", "vpc");
        assertThat(calls.get(3)).containsEntry("_version", "2014-05-26").containsEntry("VpcId", "vpc");
        assertThat(calls.get(4)).containsEntry("_version", "2017-06-26").containsEntry("PageSize", "100");
        assertThat(calls.get(5)).containsEntry("FileSystemType", "standard");
        assertThat(calls.get(6)).containsEntry("_version", "2017-06-26").containsEntry("FileSystemId", "fs").containsEntry("MaxResults", "100");
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {"vpc", "ecs", "nas"})
    void allProductsKeepRawSdkErrors(String product) {
        rejected = true;
        assertThatThrownBy(() -> {
            switch (product) {
                case "vpc" -> service.listVpcs();
                case "ecs" -> service.listSecurityGroups("vpc");
                case "nas" -> service.listAgenticFsAccessPoints("fs", "vpc");
            }
        }).isInstanceOfSatisfying(TeaException.class, error -> {
            assertThat(error.getCode()).isEqualTo("Forbidden.Infrastructure");
            assertThat(error.getMessage()).contains("original infrastructure error");
            assertThat(error.getStatusCode()).isEqualTo(403);
            assertThat(error.getData()).containsEntry("RequestId", "infrastructure-request");
        });
    }

    private Config config() {
        return new Config().setAccessKeyId("local-infrastructure-key").setAccessKeySecret("local-infrastructure-secret")
                .setSecurityToken("local-infrastructure-token").setRegionId("cn-hangzhou").setProtocol("http")
                .setEndpoint("127.0.0.1:" + server.getAddress().getPort());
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
