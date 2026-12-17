import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { test } from "node:test";
import vm from "node:vm";
import ts from "typescript";

test("changing cloud credentials does not resend the previously displayed account UID", async () => {
  const calls = [];
  const exports = {};
  const code = ts.transpileModule(readFileSync(new URL("../src/services/settings.ts", import.meta.url), "utf8"), {
    compilerOptions: { module: ts.ModuleKind.CommonJS, target: ts.ScriptTarget.ES2020 },
  }).outputText;
  vm.runInNewContext(code, {
    exports,
    require: (id) => {
      if (id === "../config/api") return {
        apiUrl: (path) => path,
        redirectIfUnauthorized: () => {},
        adminFetch: async (...args) => { calls.push(args); return { ok: true, json: async () => ({ data: null }) }; },
      };
      if (id === "../utils/errorMessage") return { getServerErrorMessage: (_body, fallback) => fallback };
      throw new Error(`Unexpected dependency ${id}`);
    },
  });
  await exports.updateAliyunConfig({
    accessKeyId: "new-account-ak", accessKeySecret: "new-account-secret",
    aliyunUid: "previous-account-uid",
  });
  assert.equal(calls[0][0], "/system/settings/credentials");
  assert.deepEqual(JSON.parse(calls[0][1].body), {
    accessKey: "new-account-ak", accessSecret: "new-account-secret",
  });
});
