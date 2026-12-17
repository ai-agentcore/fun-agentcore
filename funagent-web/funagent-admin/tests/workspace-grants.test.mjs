import assert from "node:assert/strict";
import { test } from "node:test";
import { buildWorkspaceGrantItems } from "../src/utils/workspaceGrants.ts";

test("newly selected workspace sends its actual name with the direct grant", () => {
  assert.deepEqual(
    buildWorkspaceGrantItems(
      { "ws-hmt": { enabled: true, accessMode: "SELECTED" } },
      [{ id: "ws-hmt", name: " hmt " }],
    ),
    [{ workspaceId: "ws-hmt", workspaceName: "hmt", accessMode: "SELECTED" }],
  );
});

test("missing, empty and whitespace names all produce nonempty request metadata", () => {
  for (const name of [undefined, null, "", " \t "]) {
    const request = {
      workspaces: buildWorkspaceGrantItems(
        { "ws-hmt": { enabled: true, accessMode: "ALL" } },
        [{ id: "ws-hmt", name }],
      ),
    };
    assert.equal(
      JSON.parse(JSON.stringify(request)).workspaces[0].workspaceName,
      "ws-hmt",
    );
  }
});

test("a workspace absent from the refreshed catalog still retains its ID and mode", () => {
  assert.deepEqual(
    buildWorkspaceGrantItems(
      { "ws-existing": { enabled: true, accessMode: "SELECTED" } },
      [],
    ),
    [
      {
        workspaceId: "ws-existing",
        workspaceName: "ws-existing",
        accessMode: "SELECTED",
      },
    ],
  );
});

test("inherited and disabled workspaces are not accidentally converted to direct grants", () => {
  assert.deepEqual(
    buildWorkspaceGrantItems(
      {
        "ws-direct": { enabled: true, accessMode: "ALL" },
        "ws-disabled": { enabled: false, accessMode: "SELECTED" },
      },
      [
        { id: "ws-direct", name: "Direct" },
        { id: "ws-inherited", name: "Inherited" },
      ],
    ),
    [{ workspaceId: "ws-direct", workspaceName: "Direct", accessMode: "ALL" }],
  );
});
