import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;

/** Generates the knowledge-base frontend contract from FunAgent's compiled DTOs. */
public final class GenerateKnowledgeBaseTypes {
    private static final Map<Class<?>, String> models = new LinkedHashMap<>();

    private static String type(Type value) {
        if (value instanceof ParameterizedType p) {
            Type[] args = p.getActualTypeArguments();
            if (p.getRawType() == List.class) return "Array<" + type(args[0]) + ">";
            if (p.getRawType() == Map.class) return "Record<string, " + type(args[1]) + ">";
        }
        Class<?> c = (Class<?>) value;
        if (c == String.class) return "string";
        if (c == Boolean.class || c == boolean.class) return "boolean";
        if (Number.class.isAssignableFrom(c) || c == int.class || c == long.class) return "number";
        if (c == Object.class) return "unknown";
        String name = c.getName().substring(c.getName().lastIndexOf('.') + 1).replace("$", "");
        if (!models.containsKey(c)) {
            models.put(c, name);
            for (Field f : fields(c)) type(f.getGenericType());
        }
        return name;
    }

    private static List<Field> fields(Class<?> c) {
        List<Field> result = new ArrayList<>();
        if (c.getSuperclass() != Object.class) result.addAll(fields(c.getSuperclass()));
        for (Field f : c.getDeclaredFields()) {
            if (!Modifier.isStatic(f.getModifiers()) && !f.isAnnotationPresent(JsonIgnore.class)) result.add(f);
        }
        return result;
    }

    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]);
        for (String kind : List.of("params", "result")) {
            for (String group : List.of("knowledgebase", "knowledgebasesource")) {
                try (var files = Files.list(root.resolve("com/funagent/dto/" + kind + "/agentcore/" + group))) {
                    for (Path f : files.sorted().toList()) {
                        if (f.toString().endsWith(".class") && !f.getFileName().toString().contains("$")) {
                            type(Class.forName("com.funagent.dto." + kind + ".agentcore." + group + "."
                                    + f.getFileName().toString().replace(".class", "")));
                        }
                    }
                }
            }
        }
        StringBuilder output = new StringBuilder("// Generated from FunAgent knowledge-base DTOs. Do not edit manually.\n\n");
        for (var entry : models.entrySet()) {
            output.append("export interface ").append(entry.getValue()).append(" {\n");
            for (Field f : fields(entry.getKey())) {
                JsonProperty property = f.getAnnotation(JsonProperty.class);
                String name = property == null ? f.getName() : property.value();
                output.append("  ").append(name).append("?: ").append(type(f.getGenericType()));
                if (entry.getValue().equals("UpdateKnowledgeBaseParam") && name.equals("description")) output.append(" | null");
                output.append(";\n");
            }
            output.append("}\n\n");
        }
        for (int i = 1; i < args.length; i++) Files.writeString(Path.of(args[i]), output.toString());
    }
}
