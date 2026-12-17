import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Generates FunAgent-owned DTO source from the pinned AgentCore SDK model shapes.
 *
 * <p>The generated classes deliberately copy field names and Java types without importing any
 * AgentCore model. Runtime conversion remains in {@code AgentCoreDtoMapper}.
 */
public final class GenerateAgentCoreDtos {

    private static final String SDK_PACKAGE = "com.aliyun.agentcore20260804.models.";

    private GenerateAgentCoreDtos() {}

    public static void main(String[] args) throws Exception {
        int first = args.length > 0 && args[0].startsWith("--area=") ? 1 : 0;
        String area = first == 1 ? args[0].substring("--area=".length()) : null;
        if (args.length - first < 1 || args.length - first > 2) {
            throw new IllegalArgumentException(
                    "usage: GenerateAgentCoreDtos [--area=memory] <java-source-root> [typescript-source-root]");
        }
        Path sourceRoot = Path.of(args[first]);
        Path typescriptSourceRoot = args.length - first == 2 ? Path.of(args[first + 1]) : null;
        List<Spec> selected = specs().stream()
                .filter(spec -> area == null || spec.area().equals(area)).toList();
        if (selected.isEmpty()) throw new IllegalArgumentException("Unknown DTO area: " + area);
        for (Spec spec : selected) {
            generate(sourceRoot, spec);
            if (typescriptSourceRoot != null) {
                generateTypeScript(typescriptSourceRoot, spec);
            }
        }
        if (typescriptSourceRoot != null) {
            generateTypeScriptIndex(typescriptSourceRoot, specs());
        }
    }

    private static List<Spec> specs() {
        List<Spec> specs = new ArrayList<>();

        // Workspace catalog.
        specs.add(param("workspace", "ListWorkspacesParam", "ListWorkspacesRequest"));
        specs.add(result("workspace", "WorkspaceListItemResult", "ListWorkspacesResponseBody$ListWorkspacesResponseBodyItems"));
        specs.add(result("workspace", "WorkspaceResult", "GetWorkspaceResponseBody$GetWorkspaceResponseBodyData"));

        // Agent resources.
        addCrud(specs, "agent", "ManagedAgent", true);
        addCrud(specs, "agent", "CustomAgent", true);
        addCrud(specs, "agent", "ExternalAgent", true);
        specs.add(result("agent", "ExternalAgentBootstrapOptionsResult", "GetExternalAgentBootstrapOptionsResponseBody$GetExternalAgentBootstrapOptionsResponseBodyData"));
        specs.add(param("agent", "CreateExternalAgentBootstrapTokenParam", "CreateExternalAgentBootstrapTokenRequest"));
        specs.add(result("agent", "CreateExternalAgentBootstrapTokenResult", "CreateExternalAgentBootstrapTokenResponseBody$CreateExternalAgentBootstrapTokenResponseBodyData"));

        // CustomAgent code package.
        specs.add(param("codepackage", "GetAgentCodePackageUploadUrlParam", "GetAgentCodePackageUploadUrlRequest$GetAgentCodePackageUploadUrlRequestBody"));
        specs.add(result("codepackage", "AgentCodePackageUploadUrlResult", "GetAgentCodePackageUploadUrlResponseBody$GetAgentCodePackageUploadUrlResponseBodyData"));
        specs.add(param("codepackage", "ValidateAgentCodePackageFromOssParam", "ValidateAgentCodePackageFromOssRequest$ValidateAgentCodePackageFromOssRequestBody"));
        specs.add(result("codepackage", "ValidateAgentCodePackageFromOssResult", "ValidateAgentCodePackageFromOssResponseBody$ValidateAgentCodePackageFromOssResponseBodyData"));

        // Service endpoint.
        specs.add(param("endpoint", "ListServiceEndpointsParam", "ListServiceEndpointsRequest"));
        specs.add(result("endpoint", "ServiceEndpointListItemResult", "ListServiceEndpointsResponseBody$ListServiceEndpointsResponseBodyItems"));
        specs.add(result("endpoint", "ServiceEndpointResult", "GetServiceEndpointResponseBody$GetServiceEndpointResponseBodyData"));
        specs.add(param("endpoint", "GetServiceEndpointApiKeyParam", "GetServiceEndpointApiKeyRequest"));
        specs.add(result("endpoint", "ServiceEndpointApiKeyResult", "GetServiceEndpointApiKeyResponseBody$GetServiceEndpointApiKeyResponseBodyData"));

        // ModelConnection and Model.
        addCrud(specs, "model", "ModelConnection", true, Set.of("apiKeys"));
        addCrud(specs, "model", "Model", true);

        // Credential. Secret metadata is accepted on writes but never present in result DTOs.
        addCrud(specs, "credential", "Credential", true, Set.of("credentialMetadata"));

        // MCP Server and MCP Tool. Auth values are accepted on writes but omitted from results.
        specs.add(param("mcp", "ListMcpsParam", "ListMcpsRequest"));
        specs.add(param("mcp", "CreateMcpParam", "CreateMcpRequest$CreateMcpRequestBody"));
        specs.add(param("mcp", "UpdateMcpParam", "UpdateMcpRequest$UpdateMcpRequestBody"));
        specs.add(result("mcp", "McpListItemResult", "ListMcpsResponseBody$ListMcpsResponseBodyItems", Set.of("credential", "value")));
        specs.add(result("mcp", "CreateMcpResult", "CreateMcpResponseBody$CreateMcpResponseBodyData", Set.of("credential", "value")));
        specs.add(result("mcp", "McpResult", "GetMcpResponseBody$GetMcpResponseBodyData", Set.of("credential", "value")));
        specs.add(param("mcp", "ListMcpToolsParam", "ListMcpToolsRequest"));
        specs.add(result("mcp", "McpToolListItemResult", "ListMcpToolsResponseBody$ListMcpToolsResponseBodyItems"));

        // MCP market templates. MemoryStore exposes its Agent integration by installing the
        // official MEMORY template and associating the resulting MCP through customTags.
        specs.add(param("mcpmarket", "ListMcpMarketItemsParam", "ListMcpMarketItemsRequest"));
        specs.add(result("mcpmarket", "McpMarketItemResult", "ListMcpMarketItemsResponseBody$ListMcpMarketItemsResponseBodyItems"));
        specs.add(param("mcpmarket", "InstallMcpMarketItemParam", "InstallMcpMarketItemRequest$InstallMcpMarketItemRequestBody"));
        specs.add(result("mcpmarket", "InstallMcpMarketItemResult", "InstallMcpMarketItemResponseBody$InstallMcpMarketItemResponseBodyData", Set.of("credential", "value")));

        // Skill keeps the effective AgentCore pageNo/pageSize contract. Although the generated
        // SDK model also declares maxResults/nextToken, the Skill backend ignores those fields.
        specs.add(param(
                "skill",
                "ListSkillsParam",
                "ListSkillsRequest",
                Set.of("maxResults", "nextToken")));
        specs.add(result("skill", "SkillPageResult", "ListSkillsResponseBody$ListSkillsResponseBodyData"));
        specs.add(result("skill", "SkillListItemResult", "ListSkillsResponseBody$ListSkillsResponseBodyDataPageItems"));
        specs.add(result("skill", "SkillResult", "GetSkillDetailResponseBody$GetSkillDetailResponseBodyData"));
        specs.add(result("skill", "SkillVersionResult", "GetSkillVersionDetailResponseBody$GetSkillVersionDetailResponseBodyData"));
        specs.add(param("skill", "CreateSkillDraftParam", "CreateSkillDraftRequest$CreateSkillDraftRequestBody"));
        specs.add(param("skill", "GetSkillImportFileUrlParam", "GetSkillImportFileUrlRequest"));
        specs.add(result("skill", "SkillImportFileUrlResult", "GetSkillImportFileUrlResponseBody$GetSkillImportFileUrlResponseBodyData"));
        specs.add(param("skill", "PrecheckSkillUploadViaOssParam", "PrecheckSkillUploadViaOssRequest$PrecheckSkillUploadViaOssRequestBody"));
        specs.add(result("skill", "SkillUploadPrecheckResult", "PrecheckSkillUploadViaOssResponseBody$PrecheckSkillUploadViaOssResponseBodyData"));
        specs.add(param("skill", "UploadSkillViaOssParam", "UploadSkillViaOssRequest$UploadSkillViaOssRequestBody"));
        specs.add(param("skill", "SubmitSkillVersionParam", "SubmitSkillVersionRequest$SubmitSkillVersionRequestBody"));
        specs.add(param("skill", "PublishSkillVersionParam", "PublishSkillVersionRequest$PublishSkillVersionRequestBody"));
        specs.add(param("skill", "RedraftSkillVersionParam", "RedraftSkillVersionRequest$RedraftSkillVersionRequestBody"));

        // MemoryStore and Memory.
        addCrud(specs, "memory", "MemoryStore", true);
        specs.add(param("memory", "AddMemoriesParam", "AddMemoriesRequest$AddMemoriesRequestBody"));
        specs.add(result("memory", "AddMemoriesResult", "AddMemoriesResponseBody$AddMemoriesResponseBodyData"));
        specs.add(param("memory", "ListMemoriesParam", "ListMemoriesRequest"));
        specs.add(result("memory", "MemoryListItemResult", "ListMemoriesResponseBody$ListMemoriesResponseBodyItems"));
        specs.add(param("memory", "SearchMemoriesParam", "SearchMemoriesRequest$SearchMemoriesRequestBody"));
        specs.add(result("memory", "SearchMemoriesResult", "SearchMemoriesResponseBody$SearchMemoriesResponseBodyData"));
        specs.add(result("memory", "MemoryResult", "GetMemoryResponseBody$GetMemoryResponseBodyData"));
        specs.add(param("memory", "UpdateMemoryParam", "UpdateMemoryRequest$UpdateMemoryRequestBody"));
        specs.add(result("memory", "UpdateMemoryResult", "UpdateMemoryResponseBody$UpdateMemoryResponseBodyData"));
        specs.add(result("memory", "MemoryTaskResult", "GetMemoryTaskResponseBody$GetMemoryTaskResponseBodyData"));
        specs.add(result("memory", "DeleteMemoryStoreResult", "DeleteMemoryStoreResponseBody$DeleteMemoryStoreResponseBodyData"));
        specs.add(param("memory", "ListMemorySessionsParam", "ListMemorySessionsRequest"));
        specs.add(result("memory", "MemorySessionListItemResult", "ListMemorySessionsResponseBody$ListMemorySessionsResponseBodyItems"));
        specs.add(param("memory", "ListMemorySessionMessagesParam", "ListMemorySessionMessagesRequest"));
        specs.add(result("memory", "MemorySessionMessageListItemResult", "ListMemorySessionMessagesResponseBody$ListMemorySessionMessagesResponseBodyItems"));
        specs.add(param("memory", "DeleteMemorySessionParam", "DeleteMemorySessionRequest"));
        specs.add(param("memory", "CreateMemoryRuleParam", "CreateMemoryRuleRequest$CreateMemoryRuleRequestBody"));
        specs.add(result("memory", "CreateMemoryRuleResult", "CreateMemoryRuleResponseBody$CreateMemoryRuleResponseBodyData"));
        specs.add(param("memory", "ListMemoryRulesParam", "ListMemoryRulesRequest"));
        specs.add(result("memory", "MemoryRuleListItemResult", "ListMemoryRulesResponseBody$ListMemoryRulesResponseBodyItems"));
        specs.add(result("memory", "MemoryRuleResult", "GetMemoryRuleResponseBody$GetMemoryRuleResponseBodyData"));
        specs.add(param("memory", "UpdateMemoryRuleParam", "UpdateMemoryRuleRequest$UpdateMemoryRuleRequestBody"));
        specs.add(result("memory", "UpdateMemoryRuleResult", "UpdateMemoryRuleResponseBody$UpdateMemoryRuleResponseBodyData"));
        specs.add(param("memory", "ListMemoryTasksParam", "ListMemoryTasksRequest"));
        specs.add(result("memory", "MemoryTaskListItemResult", "ListMemoryTasksResponseBody$ListMemoryTasksResponseBodyItems"));
        specs.add(result("memory", "RetryMemoryTaskResult", "RetryMemoryTaskResponseBody$RetryMemoryTaskResponseBodyData"));

        return specs;
    }

    private static void addCrud(List<Spec> specs, String area, String resource, boolean list) {
        addCrud(specs, area, resource, list, Set.of());
    }

    private static void addCrud(
            List<Spec> specs,
            String area,
            String resource,
            boolean list,
            Set<String> resultExcludedFields) {
        if (list) {
            specs.add(param(area, "List" + resource + "sParam", "List" + resource + "sRequest"));
            specs.add(result(
                    area,
                    resource + "ListItemResult",
                    "List" + resource + "sResponseBody$List" + resource + "sResponseBodyItems",
                    resultExcludedFields));
        }
        specs.add(param(area, "Create" + resource + "Param", "Create" + resource + "Request$Create" + resource + "RequestBody"));
        specs.add(param(area, "Update" + resource + "Param", "Update" + resource + "Request$Update" + resource + "RequestBody"));
        specs.add(result(area, "Create" + resource + "Result", "Create" + resource + "ResponseBody$Create" + resource + "ResponseBodyData", resultExcludedFields));
        specs.add(result(area, resource + "Result", "Get" + resource + "ResponseBody$Get" + resource + "ResponseBodyData", resultExcludedFields));
        specs.add(result(area, "Update" + resource + "Result", "Update" + resource + "ResponseBody$Update" + resource + "ResponseBodyData", resultExcludedFields));
    }

    private static Spec param(String area, String name, String sdkClass) {
        return param(area, name, sdkClass, Set.of());
    }

    private static Spec param(
            String area, String name, String sdkClass, Set<String> excluded) {
        return new Spec("com.funagent.dto.params.agentcore." + area, name, sdkClass, excluded);
    }

    private static Spec result(String area, String name, String sdkClass) {
        return result(area, name, sdkClass, Set.of());
    }

    private static Spec result(String area, String name, String sdkClass, Set<String> excluded) {
        return new Spec("com.funagent.dto.result.agentcore." + area, name, sdkClass, excluded);
    }

    private static void generate(Path sourceRoot, Spec spec) throws Exception {
        Class<?> root = Class.forName(SDK_PACKAGE + spec.sdkClassName);
        ModelGraph graph = ModelGraph.create(root);
        String source = render(spec, graph);
        Path output = sourceRoot
                .resolve(spec.packageName.replace('.', '/'))
                .resolve(spec.className + ".java");
        Files.createDirectories(output.getParent());
        writeIfChanged(output, source);
    }

    private static void generateTypeScript(Path sourceRoot, Spec spec) throws Exception {
        Class<?> root = Class.forName(SDK_PACKAGE + spec.sdkClassName);
        ModelGraph graph = ModelGraph.create(root);
        String source = renderTypeScript(spec, graph);
        Path output = sourceRoot.resolve(spec.area()).resolve(spec.className + ".ts");
        Files.createDirectories(output.getParent());
        writeIfChanged(output, source);
    }

    private static void generateTypeScriptIndex(Path sourceRoot, List<Spec> specs)
            throws IOException {
        StringBuilder out = new StringBuilder("// Generated from the pinned AgentCore SDK. Do not edit manually.\n\n");
        specs.stream()
                .sorted(Comparator.comparing((Spec spec) -> spec.area())
                        .thenComparing(spec -> spec.className))
                .forEach(spec -> out.append("export * from \"./")
                        .append(spec.area())
                        .append('/')
                        .append(spec.className)
                        .append("\";\n"));
        writeIfChanged(sourceRoot.resolve("index.ts"), out.toString());
    }

    private static String renderTypeScript(Spec spec, ModelGraph graph) {
        StringBuilder out = new StringBuilder()
                .append("// Generated from AgentCore ")
                .append(spec.sdkClassName.replace('$', '.'))
                .append(". Do not edit manually.\n\n");
        renderTypeScriptInterface(out, spec.className, graph.root, graph, spec);
        for (Class<?> nested : graph.nestedClasses()) {
            renderTypeScriptInterface(
                    out, typeScriptNestedName(spec, graph, nested), nested, graph, spec);
        }
        if (out.length() > 0 && out.charAt(out.length() - 1) == '\n') {
            out.setLength(out.length() - 1);
        }
        return out.toString();
    }

    private static void renderTypeScriptInterface(
            StringBuilder out, String name, Class<?> type, ModelGraph graph, Spec spec) {
        List<Field> fields = publicFields(type, spec.excludedFields);
        if (fields.isEmpty()) {
            out.append("export interface ").append(name).append(" {}\n\n");
            return;
        }
        out.append("export interface ").append(name).append(" {\n");
        for (Field field : fields) {
            out.append("  ")
                    .append(field.getName())
                    .append("?: ")
                    .append(typeScriptType(field.getGenericType(), graph, spec))
                    .append(";\n");
        }
        out.append("}\n\n");
    }

    private static String typeScriptType(Type type, ModelGraph graph, Spec spec) {
        if (type instanceof Class<?>) {
            Class<?> clazz = (Class<?>) type;
            if (graph.contains(clazz)) {
                return typeScriptNestedName(spec, graph, clazz);
            }
            if (clazz.isArray()) {
                return "Array<" + typeScriptType(clazz.getComponentType(), graph, spec) + ">";
            }
            if (clazz.equals(String.class) || clazz.equals(Character.class)) {
                return "string";
            }
            if (clazz.equals(Boolean.class) || clazz.equals(boolean.class)) {
                return "boolean";
            }
            if (Number.class.isAssignableFrom(clazz)
                    || clazz.equals(byte.class)
                    || clazz.equals(short.class)
                    || clazz.equals(int.class)
                    || clazz.equals(long.class)
                    || clazz.equals(float.class)
                    || clazz.equals(double.class)) {
                return "number";
            }
            return "unknown";
        }
        if (type instanceof ParameterizedType) {
            ParameterizedType parameterized = (ParameterizedType) type;
            Type raw = parameterized.getRawType();
            Type[] arguments = parameterized.getActualTypeArguments();
            if (raw.equals(List.class)) {
                return "Array<" + typeScriptType(arguments[0], graph, spec) + ">";
            }
            if (raw.equals(Map.class)) {
                return "Record<string, " + typeScriptType(arguments[1], graph, spec) + ">";
            }
        }
        return "unknown";
    }

    private static String typeScriptNestedName(Spec spec, ModelGraph graph, Class<?> nested) {
        if (nested.equals(graph.root)) {
            return spec.className;
        }
        return spec.className + graph.name(nested);
    }

    private static String render(Spec spec, ModelGraph graph) {
        boolean explicitJsonNames = graph.names.keySet().stream()
                .flatMap(type -> publicFields(type, spec.excludedFields).stream())
                .anyMatch(field -> requiresExplicitJsonName(field.getName()));
        StringBuilder out = new StringBuilder();
        out.append("package ").append(spec.packageName).append(";\n\n")
                .append("import com.fasterxml.jackson.annotation.JsonInclude;\n")
                .append(explicitJsonNames ? "import com.fasterxml.jackson.annotation.JsonProperty;\n" : "")
                .append("import io.swagger.v3.oas.annotations.media.Schema;\n")
                .append("import java.util.List;\n")
                .append("import java.util.Map;\n")
                .append("import lombok.Data;\n")
                .append(explicitJsonNames ? "import lombok.Getter;\n" : "")
                .append("import lombok.NoArgsConstructor;\n")
                .append(explicitJsonNames ? "import lombok.Setter;\n" : "")
                .append('\n')
                .append("/** FunAgent-owned mirror of AgentCore ")
                .append(spec.sdkClassName.replace('$', '.'))
                .append(". */\n")
                .append("@Data\n@NoArgsConstructor\n")
                .append("@JsonInclude(JsonInclude.Include.NON_NULL)\n")
                .append("@Schema(description = \"AgentCore ")
                .append(spec.className)
                .append(" contract owned by FunAgent\")\n")
                .append("public class ").append(spec.className).append(" {\n\n");

        renderFields(out, graph.root, graph, spec.excludedFields, "    ");
        for (Class<?> nested : graph.nestedClasses()) {
            out.append("    @Data\n")
                    .append("    @NoArgsConstructor\n")
                    .append("    @JsonInclude(JsonInclude.Include.NON_NULL)\n")
                    .append("    public static class ").append(graph.name(nested)).append(" {\n\n");
            renderFields(out, nested, graph, spec.excludedFields, "        ");
            out.append("    }\n\n");
        }
        out.append("}\n");
        return out.toString();
    }

    private static void renderFields(
            StringBuilder out,
            Class<?> type,
            ModelGraph graph,
            Set<String> excludedFields,
            String indent) {
        List<Field> fields = publicFields(type, excludedFields);
        for (Field field : fields) {
            // Jackson's default bean naming lowercases the leading acronym in getVSwitchId.
            // Annotate both generated accessors; a field annotation alone creates two JSON keys.
            if (requiresExplicitJsonName(field.getName())) {
                out.append(indent).append("@Getter(onMethod_ = @JsonProperty(\"")
                        .append(field.getName()).append("\"))\n")
                        .append(indent).append("@Setter(onMethod_ = @JsonProperty(\"")
                        .append(field.getName()).append("\"))\n");
            }
            out.append(indent)
                    .append("private ")
                    .append(javaType(field.getGenericType(), graph))
                    .append(' ')
                    .append(field.getName())
                    .append(";\n");
        }
        if (!fields.isEmpty()) {
            out.append('\n');
        }
    }

    private static boolean requiresExplicitJsonName(String fieldName) {
        String accessorSuffix = Character.toUpperCase(fieldName.charAt(0)) + fieldName.substring(1);
        StringBuilder beanName = new StringBuilder(accessorSuffix);
        for (int i = 0; i < beanName.length(); i++) {
            char original = beanName.charAt(i);
            char lower = Character.toLowerCase(original);
            if (original == lower) break;
            beanName.setCharAt(i, lower);
        }
        return !fieldName.contentEquals(beanName);
    }

    private static List<Field> publicFields(Class<?> type, Set<String> excludedFields) {
        List<Field> fields = new ArrayList<>();
        for (Field field : type.getFields()) {
            if (!Modifier.isStatic(field.getModifiers()) && !excludedFields.contains(field.getName())) {
                fields.add(field);
            }
        }
        fields.sort(Comparator.comparing(Field::getName));
        return fields;
    }

    private static String javaType(Type type, ModelGraph graph) {
        if (type instanceof Class<?>) {
            Class<?> clazz = (Class<?>) type;
            if (graph.contains(clazz)) {
                return graph.name(clazz);
            }
            if (clazz.isArray()) {
                return javaType(clazz.getComponentType(), graph) + "[]";
            }
            if (clazz.getPackageName().equals("java.lang")) {
                return clazz.getSimpleName();
            }
            return clazz.getCanonicalName();
        }
        if (type instanceof ParameterizedType) {
            ParameterizedType parameterized = (ParameterizedType) type;
            String raw = javaType(parameterized.getRawType(), graph);
            if (raw.equals("java.util.List")) {
                raw = "List";
            } else if (raw.equals("java.util.Map")) {
                raw = "Map";
            }
            List<String> arguments = new ArrayList<>();
            for (Type argument : parameterized.getActualTypeArguments()) {
                arguments.add(javaType(argument, graph));
            }
            return raw + "<" + String.join(", ", arguments) + ">";
        }
        return "Object";
    }

    private static void writeIfChanged(Path output, String source) throws IOException {
        if (Files.exists(output)
                && Files.readString(output, StandardCharsets.UTF_8).equals(source)) {
            return;
        }
        Files.writeString(output, source, StandardCharsets.UTF_8);
    }

    private static final class ModelGraph {
        private final Class<?> root;
        private final Map<Class<?>, String> names;

        private ModelGraph(Class<?> root, Map<Class<?>, String> names) {
            this.root = root;
            this.names = names;
        }

        private static ModelGraph create(Class<?> root) {
            Set<Class<?>> models = new HashSet<>();
            ArrayDeque<Class<?>> queue = new ArrayDeque<>();
            queue.add(root);
            while (!queue.isEmpty()) {
                Class<?> current = queue.removeFirst();
                if (!models.add(current)) {
                    continue;
                }
                for (Field field : current.getFields()) {
                    if (!Modifier.isStatic(field.getModifiers())) {
                        collectModelTypes(field.getGenericType(), queue);
                    }
                }
            }

            String rootToken = root.getSimpleName();
            Map<Class<?>, String> names = new LinkedHashMap<>();
            names.put(root, null);
            Map<String, Class<?>> used = new HashMap<>();
            for (Class<?> model : models.stream().sorted(Comparator.comparing(Class::getName)).toList()) {
                if (model.equals(root)) {
                    continue;
                }
                String simple = model.getSimpleName();
                String candidate = simple.startsWith(rootToken)
                        ? simple.substring(rootToken.length())
                        : simple;
                if (candidate.isEmpty()) {
                    candidate = simple;
                }
                Class<?> previous = used.putIfAbsent(candidate, model);
                if (previous != null && !previous.equals(model)) {
                    candidate = simple;
                    previous = used.putIfAbsent(candidate, model);
                }
                if (previous != null && !previous.equals(model)) {
                    throw new IllegalStateException(
                            "DTO nested type name collision: " + previous.getName() + " and " + model.getName());
                }
                names.put(model, candidate);
            }
            return new ModelGraph(root, names);
        }

        private static void collectModelTypes(Type type, ArrayDeque<Class<?>> queue) {
            if (type instanceof Class<?>) {
                Class<?> clazz = (Class<?>) type;
                if (clazz.getName().startsWith(SDK_PACKAGE)) {
                    queue.add(clazz);
                }
            } else if (type instanceof ParameterizedType) {
                for (Type argument : ((ParameterizedType) type).getActualTypeArguments()) {
                    collectModelTypes(argument, queue);
                }
            }
        }

        private boolean contains(Class<?> type) {
            return names.containsKey(type);
        }

        private String name(Class<?> type) {
            if (type.equals(root)) {
                throw new IllegalArgumentException("root type has no nested DTO name");
            }
            return names.get(type);
        }

        private List<Class<?>> nestedClasses() {
            return names.keySet().stream()
                    .filter(type -> !type.equals(root))
                    .sorted(Comparator.comparing(this::name))
                    .toList();
        }
    }

    private static final class Spec {
        private final String packageName;
        private final String className;
        private final String sdkClassName;
        private final Set<String> excludedFields;

        private Spec(
                String packageName,
                String className,
                String sdkClassName,
                Set<String> excludedFields) {
            this.packageName = packageName;
            this.className = className;
            this.sdkClassName = sdkClassName;
            this.excludedFields = excludedFields;
        }

        private String area() {
            return packageName.substring(packageName.lastIndexOf('.') + 1);
        }
    }
}
