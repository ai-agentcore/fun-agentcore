# Fun-AgentCore DTO generator

`GenerateAgentCoreDtos` reads the pinned AgentCore Java SDK model classes and generates:

- Fun-AgentCore-owned Java request/response DTOs.
- Matching TypeScript DTOs for the user frontend and admin frontend.

Workspace DTOs include the list catalog item and the full `GetWorkspace` detail result. Local
workspace grant views remain separate from the cloud workspace detail contract.

The generated TypeScript fields are optional because Fun-AgentCore omits null JSON fields and different
operations may return only the fields populated by AgentCore. API modules may validate identifiers
and expose stricter page view models after receiving the DTO.

The generator may explicitly exclude SDK fields that AgentCore declares but does not implement.
For example, `ListSkills` keeps AgentCore's effective `pageNo/pageSize` contract and excludes the
ineffective `maxResults/nextToken` compatibility fields.

Fields such as `vSwitchId` need explicit JSON names on both generated Lombok accessors. Jackson's
default bean naming would otherwise expose `vswitchId`, silently dropping the value at the SDK
boundary. The generated TypeScript and HTTP JSON contracts keep the SDK's `vSwitchId` spelling.

Skill write DTOs cover draft creation, import upload URLs, archive prechecks/imports, submission,
publication and redrafting. Structured request and response fields mirror the pinned SDK; scalar
`data` values remain strings in Fun-AgentCore's existing `Response<String>` envelope. Operations that
only return an upstream request ID keep Fun-AgentCore's normal empty success response.

Run from the repository root:

```bash
SERVER_DIR="$(printf '%s\n' "$PWD"/*-server)"
USER_WEB_DIR="$(printf '%s\n' "$PWD"/*-web/*-frontend)"
ADMIN_WEB_DIR="$(printf '%s\n' "$PWD"/*-web/*-admin)"

javac \
  -cp "$HOME/.m2/repository/com/aliyun/agentcore20260804/3.10.0/agentcore20260804-3.10.0.jar" \
  -d /tmp/agentcore-dto-generator \
  scripts/agentcore-dto-generator/GenerateAgentCoreDtos.java

DTO_CP="/tmp/agentcore-dto-generator:$HOME/.m2/repository/com/aliyun/agentcore20260804/3.10.0/agentcore20260804-3.10.0.jar:$HOME/.m2/repository/com/aliyun/tea/1.4.1/tea-1.4.1.jar:$HOME/.m2/repository/org/slf4j/slf4j-api/2.0.18/slf4j-api-2.0.18.jar"

java -cp "$DTO_CP" GenerateAgentCoreDtos \
  "$SERVER_DIR/src/main/java" \
  "$USER_WEB_DIR/src/api/dto/agentcore"

java -cp "$DTO_CP" GenerateAgentCoreDtos \
  "$SERVER_DIR/src/main/java" \
  "$ADMIN_WEB_DIR/src/api/dto/agentcore"
```

Do not manually edit files under either `src/api/dto/agentcore` directory.

To generate only the memory Java DTOs, without changing other resources or the frontend:

```bash
java -cp "$DTO_CP" GenerateAgentCoreDtos --area=memory "$SERVER_DIR/src/main/java"
```

The optional `--area` argument filters the existing resource areas. Omitting the TypeScript output
path generates Java only. Memory includes store deletion results, source sessions and messages,
extraction rules and tasks, as well as the fields added to existing memory operations in SDK 3.10.0.

## Native knowledge-base TypeScript DTOs

The knowledge-base and source contracts are already owned by Fun-AgentCore. Generate their TypeScript
interfaces directly from the compiled server DTOs, without regenerating other AgentCore resources:

```bash
# Run after compiling the server, using the directory variables defined above.
KB_TYPES_CP="$SERVER_DIR/target/classes:$HOME/.m2/repository/com/fasterxml/jackson/core/jackson-annotations/2.13.5/jackson-annotations-2.13.5.jar"
javac -cp "$KB_TYPES_CP" -d /tmp/agentcore-kb-types \
  scripts/agentcore-dto-generator/GenerateKnowledgeBaseTypes.java
java -cp "/tmp/agentcore-kb-types:$KB_TYPES_CP" GenerateKnowledgeBaseTypes \
  "$SERVER_DIR/target/classes" \
  "$USER_WEB_DIR/src/api/dto/knowledgeBase.ts" \
  "$ADMIN_WEB_DIR/src/api/dto/knowledgeBase.ts"
```

This includes inherited source fields, nested models and explicit JSON field names, skips
`@JsonIgnore` implementation state, and preserves the nullable description PATCH contract.
