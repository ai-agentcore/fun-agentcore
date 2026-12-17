package com.funagent.mapper.agentcore;

import static org.assertj.core.api.Assertions.assertThat;

import com.aliyun.tea.TeaModel;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.lang.reflect.*;
import java.util.*;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

/** Recursively checks owned memory DTOs against the pinned SDK, including arbitrary JSON values. */
class AgentCoreMemoryDtoContractTest {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String SDK = "com.aliyun.agentcore20260804.models.";

    record Model(String kind, String dto, String sdk) {}

    @TestFactory Stream<DynamicTest> allMemoryDtosKeepSdkFieldsTypesAndJson() {
        return models().map(model -> DynamicTest.dynamicTest(model.dto(), () -> {
            Class<?> dto = Class.forName("com.funagent.dto." + model.kind() + ".agentcore.memory." + model.dto());
            Class<?> sdk = Class.forName(SDK + model.sdk());
            assertThat(shape(dto, true)).isEqualTo(shape(sdk, false));
            TeaModel upstream = (TeaModel) sample(sdk);
            JsonNode expected = JSON.valueToTree(upstream.toMap());
            Object owned = JSON.treeToValue(expected, dto);
            assertThat(JSON.<JsonNode>valueToTree(owned)).isEqualTo(expected);
            if (model.kind().equals("params")) {
                Method mapper = Arrays.stream(AgentCoreDtoMapper.class.getMethods())
                        .filter(method -> method.getName().equals("toSdk") && method.getParameterTypes()[0] == dto)
                        .findFirst().orElseThrow();
                Object request = mapper.getParameterCount() == 1
                        ? mapper.invoke(null, owned) : mapper.invoke(null, owned, "client-token");
                if (sdk.getEnclosingClass() != null) request = request.getClass().getMethod("getBody").invoke(request);
                assertThat(JSON.<JsonNode>valueToTree(((TeaModel) request).toMap())).isEqualTo(expected);
            } else {
                assertThat(JSON.<JsonNode>valueToTree(AgentCoreDtoMapper.resultModel(upstream, dto))).isEqualTo(expected);
            }
        }));
    }

    private static Map<String, String> shape(Type root, boolean owned) {
        Map<String, String> fields = new TreeMap<>();
        shape(root, "", fields, owned);
        return fields;
    }

    private static void shape(Type type, String path, Map<String, String> fields, boolean owned) {
        if (type instanceof ParameterizedType generic) {
            if (generic.getRawType() == List.class) {
                fields.put(path, "array");
                shape(generic.getActualTypeArguments()[0], path + "[]", fields, owned);
            } else {
                fields.put(path, generic.getTypeName());
            }
            return;
        }
        Class<?> cls = (Class<?>) type;
        if (cls.getName().startsWith("java.")) {
            fields.put(path, cls.getSimpleName());
            return;
        }
        if (owned) assertThat(cls.getName()).startsWith("com.funagent.dto.");
        fields.put(path, "object");
        for (Field field : cls.getDeclaredFields()) {
            if (!Modifier.isStatic(field.getModifiers()) && !field.isSynthetic()) {
                shape(field.getGenericType(), path.isEmpty() ? field.getName() : path + "." + field.getName(), fields, owned);
            }
        }
    }

    private static Object sample(Type type) throws Exception {
        if (type instanceof ParameterizedType generic) {
            if (generic.getRawType() == List.class) return List.of(sample(generic.getActualTypeArguments()[0]));
            return Map.of("metadata-key", sample(generic.getActualTypeArguments()[1]));
        }
        Class<?> cls = (Class<?>) type;
        if (cls == String.class) return "memory 中文 +/&";
        if (cls == Boolean.class) return false;
        if (cls == Integer.class) return 7;
        if (cls == Long.class) return 1234567890123L;
        if (cls == Float.class) return 0.25f;
        if (cls == Object.class) return Map.of("nested", List.of(1, false, Map.of("city", "杭州")));
        Object instance = cls.getConstructor().newInstance();
        for (Field field : cls.getDeclaredFields()) {
            if (!Modifier.isStatic(field.getModifiers()) && !field.isSynthetic()) {
                field.setAccessible(true);
                field.set(instance, sample(field.getGenericType()));
            }
        }
        return instance;
    }

    private static Stream<Model> models() {
        return Stream.of(
                new Model("params", "ListMemoryStoresParam", "ListMemoryStoresRequest"),
                new Model("params", "CreateMemoryStoreParam", "CreateMemoryStoreRequest$CreateMemoryStoreRequestBody"),
                new Model("params", "UpdateMemoryStoreParam", "UpdateMemoryStoreRequest$UpdateMemoryStoreRequestBody"),
                new Model("params", "AddMemoriesParam", "AddMemoriesRequest$AddMemoriesRequestBody"),
                new Model("params", "ListMemoriesParam", "ListMemoriesRequest"),
                new Model("params", "SearchMemoriesParam", "SearchMemoriesRequest$SearchMemoriesRequestBody"),
                new Model("params", "UpdateMemoryParam", "UpdateMemoryRequest$UpdateMemoryRequestBody"),
                new Model("params", "ListMemorySessionsParam", "ListMemorySessionsRequest"),
                new Model("params", "ListMemorySessionMessagesParam", "ListMemorySessionMessagesRequest"),
                new Model("params", "DeleteMemorySessionParam", "DeleteMemorySessionRequest"),
                new Model("params", "CreateMemoryRuleParam", "CreateMemoryRuleRequest$CreateMemoryRuleRequestBody"),
                new Model("params", "ListMemoryRulesParam", "ListMemoryRulesRequest"),
                new Model("params", "UpdateMemoryRuleParam", "UpdateMemoryRuleRequest$UpdateMemoryRuleRequestBody"),
                new Model("params", "ListMemoryTasksParam", "ListMemoryTasksRequest"),
                new Model("result", "MemoryStoreListItemResult", "ListMemoryStoresResponseBody$ListMemoryStoresResponseBodyItems"),
                new Model("result", "CreateMemoryStoreResult", "CreateMemoryStoreResponseBody$CreateMemoryStoreResponseBodyData"),
                new Model("result", "MemoryStoreResult", "GetMemoryStoreResponseBody$GetMemoryStoreResponseBodyData"),
                new Model("result", "UpdateMemoryStoreResult", "UpdateMemoryStoreResponseBody$UpdateMemoryStoreResponseBodyData"),
                new Model("result", "DeleteMemoryStoreResult", "DeleteMemoryStoreResponseBody$DeleteMemoryStoreResponseBodyData"),
                new Model("result", "AddMemoriesResult", "AddMemoriesResponseBody$AddMemoriesResponseBodyData"),
                new Model("result", "MemoryListItemResult", "ListMemoriesResponseBody$ListMemoriesResponseBodyItems"),
                new Model("result", "MemoryResult", "GetMemoryResponseBody$GetMemoryResponseBodyData"),
                new Model("result", "UpdateMemoryResult", "UpdateMemoryResponseBody$UpdateMemoryResponseBodyData"),
                new Model("result", "SearchMemoriesResult", "SearchMemoriesResponseBody$SearchMemoriesResponseBodyData"),
                new Model("result", "MemoryTaskResult", "GetMemoryTaskResponseBody$GetMemoryTaskResponseBodyData"),
                new Model("result", "MemorySessionListItemResult", "ListMemorySessionsResponseBody$ListMemorySessionsResponseBodyItems"),
                new Model("result", "MemorySessionMessageListItemResult", "ListMemorySessionMessagesResponseBody$ListMemorySessionMessagesResponseBodyItems"),
                new Model("result", "CreateMemoryRuleResult", "CreateMemoryRuleResponseBody$CreateMemoryRuleResponseBodyData"),
                new Model("result", "MemoryRuleListItemResult", "ListMemoryRulesResponseBody$ListMemoryRulesResponseBodyItems"),
                new Model("result", "MemoryRuleResult", "GetMemoryRuleResponseBody$GetMemoryRuleResponseBodyData"),
                new Model("result", "UpdateMemoryRuleResult", "UpdateMemoryRuleResponseBody$UpdateMemoryRuleResponseBodyData"),
                new Model("result", "MemoryTaskListItemResult", "ListMemoryTasksResponseBody$ListMemoryTasksResponseBodyItems"),
                new Model("result", "RetryMemoryTaskResult", "RetryMemoryTaskResponseBody$RetryMemoryTaskResponseBodyData"));
    }
}
