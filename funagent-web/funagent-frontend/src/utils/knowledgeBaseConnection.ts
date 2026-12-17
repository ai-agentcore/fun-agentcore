import type {
  InstallMcpMarketItemParam,
  McpMarketItemResult,
} from "../api/dto/agentcore";

interface Schema {
  type?: string;
  properties?: Record<string, Schema>;
  required?: string[];
  enum?: string[];
  default?: string;
  minLength?: number;
  maxLength?: number;
  pattern?: string;
  "x-field"?: {
    label?: string;
    description?: string;
    placeholder?: string;
    order?: number;
    dataSource?: string;
    valueResolver?: string;
    sensitive?: boolean;
    options?: { label: string; value: string }[];
  };
}

export interface KnowledgeConnectionField {
  key: string;
  label: string;
  description: string;
  placeholder: string;
  required: boolean;
  sensitive: boolean;
  options: { label: string; value: string }[];
  initialValue: string;
  schema: Schema;
}

function assertRequiredFields(schema: Schema, supported: string[]) {
  const unsupported =
    schema.required?.filter((key) => !supported.includes(key)) ?? [];
  if (unsupported.length) {
    throw new Error(`该模板需要尚未支持的配置：${unsupported.join("、")}`);
  }
}

/** Render the provider inputs declared by official knowledge templates; infrastructure stays managed. */
export function knowledgeConnectionFields(
  template: McpMarketItemResult,
): KnowledgeConnectionField[] {
  if (template.officialTag !== "KNOWLEDGE_BASE")
    throw new Error("请选择知识库连接模板");
  if (!template.marketItemId || !template.templateVersion)
    throw new Error("模板缺少 ID 或版本");
  let schema: Schema;
  try {
    schema = JSON.parse(template.templateInputSchema ?? "") as Schema;
  } catch {
    throw new Error("知识库连接模板未提供有效的配置表单");
  }
  if (!schema || schema.type !== "object")
    throw new Error("知识库连接模板配置格式不受支持");
  assertRequiredFields(schema, ["deploymentConfig"]);
  const deployment = schema.properties?.deploymentConfig;
  const runtime = deployment?.properties?.runtimeConfiguration;
  const environment = runtime?.properties?.environmentVariables;
  if (!deployment || !runtime || !environment?.properties) {
    throw new Error("该知识库模板的接入方式尚未支持");
  }
  assertRequiredFields(deployment, ["runtimeConfiguration"]);
  assertRequiredFields(runtime, ["environmentVariables", "executionRoleArn"]);
  assertRequiredFields(environment, Object.keys(environment.properties));
  return Object.entries(environment.properties)
    .sort(
      ([, a], [, b]) => (a["x-field"]?.order ?? 0) - (b["x-field"]?.order ?? 0),
    )
    .map(([key, field]) => {
      if (field.type !== "string")
        throw new Error(`暂不支持该模板的配置字段：${key}`);
      const meta = field["x-field"];
      const isManualId = Boolean(meta?.dataSource);
      const isManualEndpoint =
        meta?.valueResolver === "tablestore.public-endpoint";
      const label = `${meta?.label || key}${isManualId && key.endsWith("_ID") ? " ID" : ""}`;
      const options = (field.enum ?? []).map((value) => ({
        value,
        label:
          meta?.options?.find((option) => option.value === value)?.label ??
          value,
      }));
      return {
        key,
        label,
        description: isManualEndpoint
          ? "请填写该实例的公网 Endpoint，可在表格存储控制台查看。实例需已启用公网访问。"
          : isManualId
            ? "请填写已有资源的信息，可在对应平台的控制台查看。"
            : (meta?.description ?? ""),
        placeholder: isManualEndpoint
          ? "https://实例名.地域.ots.aliyuncs.com"
          : isManualId
            ? `请输入${label}`
            : (meta?.placeholder ?? `请输入${label}`),
        required: environment.required?.includes(key) ?? false,
        sensitive: meta?.sensitive ?? false,
        options,
        initialValue:
          field.default ?? (options.length === 1 ? options[0].value : ""),
        schema: field,
      };
    });
}

export function buildKnowledgeConnectionBody(
  template: McpMarketItemResult,
  name: string,
  description: string,
  values: Record<string, string>,
): InstallMcpMarketItemParam {
  if (!/^[A-Za-z0-9.-]{1,128}$/.test(name.trim())) {
    throw new Error("名称须包含英文字母、数字、点或短横线，最长 128 个字符");
  }
  if (description.length > 1000) throw new Error("描述不能超过 1000 个字符");
  const fields = knowledgeConnectionFields(template);
  const environmentVariables: Record<string, string> = {};
  for (const field of fields) {
    const value = (values[field.key] ?? field.initialValue).trim();
    if (!value) {
      if (field.required) throw new Error(`请填写${field.label}`);
      continue;
    }
    const { minLength, maxLength, pattern } = field.schema;
    if (
      (minLength != null && value.length < minLength) ||
      (maxLength != null && value.length > maxLength)
    ) {
      throw new Error(`${field.label}长度不符合要求`);
    }
    if (
      (pattern && !new RegExp(pattern).test(value)) ||
      (field.options.length &&
        !field.options.some((option) => option.value === value))
    ) {
      throw new Error(`${field.label}格式不符合要求`);
    }
    environmentVariables[field.key] = value;
  }
  return {
    name: name.trim(),
    ...(description.trim() ? { description: description.trim() } : {}),
    deploymentConfig: { runtimeConfiguration: { environmentVariables } },
  };
}
