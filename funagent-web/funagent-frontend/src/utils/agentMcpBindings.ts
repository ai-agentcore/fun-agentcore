import type { AgentCoreMcpServer } from "../api/agentCoreTools";

/** Knowledge connections are a filtered view of the same named MCP bindings. */
export function buildAgentMcpCatalog(
  servers: AgentCoreMcpServer[],
  boundNames: string[] = [],
) {
  const bound = new Set(boundNames);
  const names = (items: AgentCoreMcpServer[]) =>
    items
      .map((item) => item.name)
      .filter((name): name is string => Boolean(name));
  const sortedUnique = (items: string[]) =>
    [...new Set(items)].sort((left, right) => left.localeCompare(right));

  return {
    toolNames: sortedUnique([...boundNames, ...names(servers)]),
    knowledgeNames: sortedUnique(
      names(
        servers.filter(
          (item) =>
            item.officialTag === "KNOWLEDGE_BASE" &&
            (item.usageActive === true ||
              Boolean(item.name && bound.has(item.name))),
        ),
      ),
    ),
  };
}

export function toggleAgentMcpBinding(
  values: string[],
  name: string,
  selected: boolean,
): string[] {
  const next = new Set(values);
  if (selected) next.add(name);
  else next.delete(name);
  return [...next];
}
