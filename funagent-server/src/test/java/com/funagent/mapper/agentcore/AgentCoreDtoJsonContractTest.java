package com.funagent.mapper.agentcore;

import static org.assertj.core.api.Assertions.assertThat;

import com.aliyun.tea.TeaModel;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.funagent.dto.result.agentcore.agent.CreateCustomAgentResult;
import com.funagent.dto.result.agentcore.agent.CustomAgentResult;
import com.funagent.dto.result.agentcore.agent.UpdateCustomAgentResult;
import com.funagent.dto.result.agentcore.mcp.CreateMcpResult;
import com.funagent.dto.result.agentcore.mcp.McpListItemResult;
import com.funagent.dto.result.agentcore.mcp.McpResult;
import com.funagent.dto.result.agentcore.mcpmarket.InstallMcpMarketItemResult;
import com.funagent.dto.result.agentcore.workspace.WorkspaceListItemResult;
import com.funagent.dto.result.agentcore.workspace.WorkspaceResult;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AssignableTypeFilter;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

class AgentCoreDtoJsonContractTest {

    // Same default naming rules used at the Spring HTTP boundary, without a custom case workaround.
    private final ObjectMapper mapper = Jackson2ObjectMapperBuilder.json().build();

    @Test
    void everyGeneratedDtoPreservesCanonicalFieldNamesInBothDirections() throws Exception {
        Set<Class<?>> types = generatedTypes();
        assertThat(types.size()).isGreaterThanOrEqualTo(588);
        int fieldsChecked = 0;
        for (Class<?> type : types) {
            Set<String> expected = Arrays.stream(type.getDeclaredFields())
                    .filter(field -> !Modifier.isStatic(field.getModifiers()) && !field.isSynthetic())
                    .filter(field -> !field.isAnnotationPresent(JsonIgnore.class))
                    .map(Field::getName).collect(Collectors.toCollection(TreeSet::new));
            Set<String> serialized = mapper.getSerializationConfig().introspect(mapper.constructType(type))
                    .findProperties().stream().filter(property -> property.couldSerialize())
                    .map(property -> property.getName()).collect(Collectors.toCollection(TreeSet::new));
            Set<String> deserialized = mapper.getDeserializationConfig().introspect(mapper.constructType(type))
                    .findProperties().stream().filter(property -> property.couldDeserialize())
                    .map(property -> property.getName()).collect(Collectors.toCollection(TreeSet::new));
            assertThat(serialized).as("HTTP response properties of %s", type.getName()).isEqualTo(expected);
            assertThat(deserialized).as("HTTP request properties of %s", type.getName()).isEqualTo(expected);
            fieldsChecked += expected.size();
        }
        assertThat(fieldsChecked).isGreaterThanOrEqualTo(2583);
    }

    @Test
    void allSwitchFieldsReadCanonicalHttpJsonAndWriteExactlyOneCanonicalKey() throws Exception {
        int checked = 0;
        for (Class<?> type : generatedTypes()) {
            for (Field field : type.getDeclaredFields()) {
                String name = field.getName();
                if (!name.equals("vSwitchId") && !name.equals("vSwitchIds")) continue;
                Object value = List.class.isAssignableFrom(field.getType()) ? List.of("vsw-contract") : "vsw-contract";
                Object dto = mapper.readValue(mapper.writeValueAsBytes(Map.of(name, value)), type);
                field.setAccessible(true);
                assertThat(field.get(dto)).as("HTTP input for %s", type.getName()).isEqualTo(value);
                JsonNode json = mapper.readTree(mapper.writeValueAsBytes(dto));
                assertThat(json).as("single canonical property for %s", type.getName())
                        .isEqualTo(mapper.valueToTree(Map.of(name, value)));
                checked++;
            }
        }
        // AgentCore switch lists plus the EventBridge source request/response queue switch strings.
        assertThat(checked).isEqualTo(19);
    }

    record ResponseCase(String sdkRoot, Class<?> dtoRoot, String path) {}

    @TestFactory
    Stream<DynamicTest> sdkResponseSwitchFieldsSurviveTheRealResultMapper() {
        return responseCases().map(test -> DynamicTest.dynamicTest(
                test.dtoRoot().getSimpleName() + ":" + test.path(), () -> {
                    Object value = test.path().endsWith("Ids") ? List.of("vsw-result") : "vsw-result";
                    Class<?> sdkType = Class.forName("com.aliyun.agentcore20260804.models." + test.sdkRoot());
                    TeaModel sdkData = (TeaModel) sdkType.getMethod("build", Map.class)
                            .invoke(null, nestedValue(test.path(), value));
                    Object result = AgentCoreDtoMapper.resultModel(sdkData, test.dtoRoot());
                    JsonNode json = mapper.readTree(mapper.writeValueAsBytes(result));
                    assertThat(json.at("/" + test.path().replace('.', '/'))).isEqualTo(mapper.valueToTree(value));
                }));
    }

    private static Map<String, Object> nestedValue(String path, Object value) {
        String[] segments = path.split("\\.");
        Map<String, Object> result = new LinkedHashMap<>();
        Map<String, Object> current = result;
        for (int i = 0; i < segments.length - 1; i++) {
            Map<String, Object> child = new LinkedHashMap<>();
            current.put(segments[i], child);
            current = child;
        }
        current.put(segments[segments.length - 1], value);
        return result;
    }

    private static Stream<ResponseCase> responseCases() {
        return Stream.of(
                new ResponseCase("CreateCustomAgentResponseBody$CreateCustomAgentResponseBodyData", CreateCustomAgentResult.class, "currentImage.pullNetwork.vSwitchId"),
                new ResponseCase("CreateCustomAgentResponseBody$CreateCustomAgentResponseBodyData", CreateCustomAgentResult.class, "customImage.pullNetwork.vSwitchId"),
                new ResponseCase("GetCustomAgentResponseBody$GetCustomAgentResponseBodyData", CustomAgentResult.class, "currentImage.pullNetwork.vSwitchId"),
                new ResponseCase("GetCustomAgentResponseBody$GetCustomAgentResponseBodyData", CustomAgentResult.class, "customImage.pullNetwork.vSwitchId"),
                new ResponseCase("UpdateCustomAgentResponseBody$UpdateCustomAgentResponseBodyData", UpdateCustomAgentResult.class, "currentImage.pullNetwork.vSwitchId"),
                new ResponseCase("UpdateCustomAgentResponseBody$UpdateCustomAgentResponseBodyData", UpdateCustomAgentResult.class, "customImage.pullNetwork.vSwitchId"),
                new ResponseCase("CreateMcpResponseBody$CreateMcpResponseBodyData", CreateMcpResult.class, "deploymentConfig.networkConfiguration.vSwitchIds"),
                new ResponseCase("ListMcpsResponseBody$ListMcpsResponseBodyItems", McpListItemResult.class, "deploymentConfig.networkConfiguration.vSwitchIds"),
                new ResponseCase("GetMcpResponseBody$GetMcpResponseBodyData", McpResult.class, "deploymentConfig.networkConfiguration.vSwitchIds"),
                new ResponseCase("InstallMcpMarketItemResponseBody$InstallMcpMarketItemResponseBodyData", InstallMcpMarketItemResult.class, "deploymentConfig.networkConfiguration.vSwitchIds"),
                new ResponseCase("ListWorkspacesResponseBody$ListWorkspacesResponseBodyItems", WorkspaceListItemResult.class, "networkConfiguration.vpc.vSwitchIds"),
                new ResponseCase("GetWorkspaceResponseBody$GetWorkspaceResponseBodyData", WorkspaceResult.class, "networkConfiguration.vpc.vSwitchIds"));
    }

    private static Set<Class<?>> generatedTypes() throws ClassNotFoundException {
        ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AssignableTypeFilter(Object.class));
        Set<Class<?>> types = new java.util.HashSet<>();
        for (String base : List.of("com.funagent.dto.params.agentcore", "com.funagent.dto.result.agentcore")) {
            for (var definition : scanner.findCandidateComponents(base)) {
                Class<?> type = Class.forName(definition.getBeanClassName());
                if (type.isAnnotationPresent(JsonInclude.class)) types.add(type);
            }
        }
        return types;
    }
}
