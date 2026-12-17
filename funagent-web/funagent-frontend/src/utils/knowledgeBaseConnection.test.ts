import { describe, expect, it } from "vitest";
import type { McpMarketItemResult } from "../api/dto/agentcore";
import {
  buildKnowledgeConnectionBody,
  knowledgeConnectionFields,
} from "./knowledgeBaseConnection";

// Shape and constraints from the official Bailian / OTS GetMcpMarketItem schemas.
function template(
  environment: Record<string, unknown>,
  required = Object.keys(environment),
): McpMarketItemResult {
  return {
    marketItemId: "knowledge-template",
    templateVersion: "1.0.1",
    officialTag: "KNOWLEDGE_BASE",
    templateInputSchema: JSON.stringify({
      type: "object",
      required: ["deploymentConfig"],
      properties: {
        deploymentConfig: {
          type: "object",
          required: ["runtimeConfiguration"],
          properties: {
            logConfiguration: {
              type: "object",
              required: ["project", "logstore"],
            },
            runtimeConfiguration: {
              type: "object",
              required: ["environmentVariables", "executionRoleArn"],
              properties: {
                executionRoleArn: { type: "string", minLength: 1 },
                environmentVariables: {
                  type: "object",
                  properties: environment,
                  required,
                },
              },
            },
          },
        },
      },
    }),
  };
}

const bailian = template({
  BAILIAN_INDEX_ID: {
    type: "string",
    minLength: 1,
    "x-field": {
      label: "百炼知识库",
      order: 30,
      dataSource: "bailian.knowledge-bases",
    },
  },
  BAILIAN_WORKSPACE_ID: {
    type: "string",
    minLength: 1,
    maxLength: 128,
    "x-field": {
      label: "百炼业务空间",
      order: 20,
      dataSource: "bailian.workspaces",
    },
  },
  BAILIAN_REGION: {
    type: "string",
    enum: ["cn-beijing"],
    "x-field": {
      label: "百炼地域",
      order: 10,
      options: [{ value: "cn-beijing", label: "华北2（北京）" }],
    },
  },
});

describe("knowledge base connection templates", () => {
  it("sorts real template fields, selects a single region, and does not expose infrastructure", () => {
    const fields = knowledgeConnectionFields(bailian);
    expect(fields.map((field) => field.key)).toEqual([
      "BAILIAN_REGION",
      "BAILIAN_WORKSPACE_ID",
      "BAILIAN_INDEX_ID",
    ]);
    expect(fields[0].initialValue).toBe("cn-beijing");
    expect(fields[1].label).toBe("百炼业务空间 ID");
  });

  it("submits only declared provider fields and leaves default execution role to the server", () => {
    expect(
      buildKnowledgeConnectionBody(bailian, " business-kb ", " Description ", {
        BAILIAN_WORKSPACE_ID: " ws ",
        BAILIAN_INDEX_ID: " index ",
        unknown: "ignored",
      }),
    ).toEqual({
      name: "business-kb",
      description: "Description",
      deploymentConfig: {
        runtimeConfiguration: {
          environmentVariables: {
            BAILIAN_REGION: "cn-beijing",
            BAILIAN_WORKSPACE_ID: "ws",
            BAILIAN_INDEX_ID: "index",
          },
        },
      },
    });
  });

  it("supports the legacy Bailian comma-separated Index IDs as one string", () => {
    const legacy = template({
      BAILIAN_INDEX_IDS: { type: "string", minLength: 1 },
    });
    expect(
      buildKnowledgeConnectionBody(legacy, "kb", "", {
        BAILIAN_INDEX_IDS: "a,b",
      }).deploymentConfig?.runtimeConfiguration?.environmentVariables,
    ).toEqual({ BAILIAN_INDEX_IDS: "a,b" });
  });

  it("validates required fields, enum, length and connection name before installation", () => {
    expect(() => buildKnowledgeConnectionBody(bailian, "kb", "", {})).toThrow(
      "百炼业务空间 ID",
    );
    expect(() =>
      buildKnowledgeConnectionBody(bailian, "kb", "", {
        BAILIAN_REGION: "cn-hangzhou",
      }),
    ).toThrow("百炼地域");
    expect(() =>
      buildKnowledgeConnectionBody(bailian, "kb", "", {
        BAILIAN_WORKSPACE_ID: "a".repeat(129),
      }),
    ).toThrow("长度");
    expect(() =>
      buildKnowledgeConnectionBody(bailian, "bad name", "", {}),
    ).toThrow("名称须");
  });

  it("keeps the console's common MCP name and description constraints", () => {
    const minimal = template({
      REGION: { type: "string", default: "cn-hangzhou" },
    });
    expect(
      buildKnowledgeConnectionBody(minimal, "123.knowledge-connection", "", {})
        .name,
    ).toBe("123.knowledge-connection");
    expect(() =>
      buildKnowledgeConnectionBody(minimal, "a".repeat(129), "", {}),
    ).toThrow("128");
    expect(() =>
      buildKnowledgeConnectionBody(minimal, "kb", "a".repeat(1001), {}),
    ).toThrow("1000");
  });

  it("supports OTS endpoint and optional subspace without serializing an empty optional value", () => {
    const ots = template(
      {
        OTS_ENDPOINT: {
          type: "string",
          pattern: "^https://[^/]+/?$",
          "x-field": {
            label: "实例公网 Endpoint",
            valueResolver: "tablestore.public-endpoint",
            disabled: true,
          },
        },
        OTS_SUBSPACE: { type: "string", minLength: 1 },
      },
      ["OTS_ENDPOINT"],
    );
    const body = buildKnowledgeConnectionBody(ots, "kb", "", {
      OTS_ENDPOINT: "https://instance.cn-hangzhou.ots.aliyuncs.com",
    });
    expect(
      body.deploymentConfig?.runtimeConfiguration?.environmentVariables,
    ).not.toHaveProperty("OTS_SUBSPACE");
    expect(knowledgeConnectionFields(ots)[0].description).toContain("请填写");
    expect(() =>
      buildKnowledgeConnectionBody(ots, "kb", "", {
        OTS_ENDPOINT: "http://invalid",
      }),
    ).toThrow("格式");
  });

  it("blocks missing schemas and new mandatory configurations instead of submitting incomplete requests", () => {
    expect(() =>
      knowledgeConnectionFields({ ...bailian, templateInputSchema: "" }),
    ).toThrow("有效的配置表单");
    const changed = JSON.parse(bailian.templateInputSchema!);
    changed.properties.deploymentConfig.required.push("networkConfiguration");
    expect(() =>
      knowledgeConnectionFields({
        ...bailian,
        templateInputSchema: JSON.stringify(changed),
      }),
    ).toThrow("networkConfiguration");
  });
});
