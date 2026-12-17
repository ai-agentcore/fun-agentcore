import type {
  CreateManagedAgentParamSkills,
  SkillPageResultPageItems,
  SkillResult,
} from "../api/dto/agentcore";

export type AgentSkillReference = CreateManagedAgentParamSkills;

/** Resolve only new bindings; existing references and embedded STATIC skills keep their semantics. */
export async function buildAgentSkillReferences(
  names: readonly string[],
  catalog: readonly SkillPageResultPageItems[],
  loadDetail: (name: string) => Promise<SkillResult>,
  existing: readonly AgentSkillReference[] = [],
): Promise<AgentSkillReference[]> {
  const currentByName = new Map(existing.map((item) => [item.name, item]));
  const catalogByName = new Map(catalog.map((item) => [item.name, item]));
  return Promise.all(
    [...new Set(names)].map(async (name) => {
      const current = currentByName.get(name);
      if (current) {
        return {
          ...current,
          ...(current.versionSelector
            ? { versionSelector: { ...current.versionSelector } }
            : {}),
        };
      }

      const summary = catalogByName.get(name);
      let label: "latest" | "HEAD";
      if (summary?.labels?.latest?.trim()) {
        label = "latest";
      } else if (summary?.editingVersion === "HEAD") {
        label = "HEAD";
      } else {
        // ListSkills does not always include the draft row; confirm it in GetSkillDetail.
        const detail = await loadDetail(name);
        if (detail.labels?.latest?.trim()) label = "latest";
        else if (
          detail.versions?.some((version) => version.version === "HEAD")
        ) {
          label = "HEAD";
        } else {
          throw new Error(`Skill“${name}”没有可用的 latest 或 HEAD 版本`);
        }
      }
      return {
        name,
        sourceType: "REFERENCE",
        versionSelector: { type: "LABEL", value: label },
      };
    }),
  );
}
