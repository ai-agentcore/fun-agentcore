import { beforeEach, describe, expect, it, vi } from "vitest";
import { request } from "./client";
import { listAgentCoreModels } from "./agentCoreModels";

vi.mock("./client", () => ({ request: vi.fn() }));

describe("AgentCore model API", () => {
  beforeEach(() => {
    vi.mocked(request).mockReset();
  });

  it("follows nextToken when listing workspace models", async () => {
    vi.mocked(request)
      .mockResolvedValueOnce({
        data: {
          items: [
            {
              modelId: "model-1",
              connectionId: "conn-1",
              modelName: "qwen-max",
            },
          ],
          nextToken: "next page",
        },
      })
      .mockResolvedValueOnce({
        data: {
          items: [
            {
              modelId: "model-2",
              connectionId: "conn-1",
              modelName: "qwen-plus",
            },
          ],
        },
      });

    const models = await listAgentCoreModels("ws /1");

    expect(models.map((model) => model.modelId)).toEqual([
      "model-1",
      "model-2",
    ]);
    expect(request).toHaveBeenNthCalledWith(
      1,
      "/developer/workspaces/ws%20%2F1/models?maxResults=100",
    );
    expect(request).toHaveBeenNthCalledWith(
      2,
      "/developer/workspaces/ws%20%2F1/models?maxResults=100&nextToken=next+page",
    );
  });
});
