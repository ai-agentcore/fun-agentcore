import React, { useEffect, useMemo, useRef, useState } from "react";
import { ArrowLeft, RefreshCw } from "lucide-react";
import { useNavigate } from "react-router-dom";
import {
  getAgentCoreMcpMarketItem,
  installAgentCoreMcpMarketItem,
  listAgentCoreMcpMarketItems,
} from "../api/agentCoreTools";
import type { McpMarketItemResult } from "../api/dto/agentcore";
import { Button } from "../components/ui/button";
import { Input } from "../components/ui/input";
import { useAlert } from "../contexts/AlertContext";
import { errorToModalOptions } from "../contexts/ErrorModalContext";
import { useWorkspace } from "../contexts/WorkspaceContext";
import {
  buildKnowledgeConnectionBody,
  knowledgeConnectionFields,
} from "../utils/knowledgeBaseConnection";

const inputClass =
  "h-10 w-full rounded-lg border border-gray-200 bg-white px-3 text-sm";

const ConnectionForm: React.FC<{ workspaceId: string }> = ({ workspaceId }) => {
  const navigate = useNavigate();
  const { showSuccess, showError } = useAlert();
  const [templates, setTemplates] = useState<McpMarketItemResult[]>([]);
  const [templateId, setTemplateId] = useState("");
  const [template, setTemplate] = useState<McpMarketItemResult | null>(null);
  const [loading, setLoading] = useState(true);
  const [detailLoading, setDetailLoading] = useState(false);
  const [error, setError] = useState("");
  const [reload, setReload] = useState(0);
  const [name, setName] = useState("");
  const [description, setDescription] = useState("");
  const [values, setValues] = useState<Record<string, string>>({});
  const [submitting, setSubmitting] = useState(false);
  // Reuse a token after ambiguous network failures; edits create a different installation intent.
  const intent = useRef<{ key: string; token: string } | null>(null);
  const mounted = useRef(true);
  useEffect(() => {
    mounted.current = true;
    return () => {
      mounted.current = false;
    };
  }, []);

  useEffect(() => {
    let current = true;
    setLoading(true);
    setError("");
    void listAgentCoreMcpMarketItems(workspaceId, {
      officialTag: "KNOWLEDGE_BASE",
    })
      .then((items) => {
        if (!current) return;
        const supported = items.filter(
          (item) =>
            item.name === "百炼知识库" || item.name === "表格存储 OTS 知识库",
        );
        setTemplates(supported);
        setTemplateId((previous) =>
          supported.some((item) => item.marketItemId === previous)
            ? previous
            : "",
        );
      })
      .catch((reason) => {
        if (current)
          setError(
            reason instanceof Error ? reason.message : "加载连接模板失败",
          );
      })
      .finally(() => {
        if (current) setLoading(false);
      });
    return () => {
      current = false;
    };
  }, [workspaceId, reload]);

  useEffect(() => {
    let current = true;
    setTemplate(null);
    setValues({});
    if (!templateId) {
      setDetailLoading(false);
      return;
    }
    setDetailLoading(true);
    setError("");
    void getAgentCoreMcpMarketItem(workspaceId, templateId)
      .then((item) => {
        if (current) setTemplate(item);
      })
      .catch((reason) => {
        if (current)
          setError(
            reason instanceof Error ? reason.message : "加载模板配置失败",
          );
      })
      .finally(() => {
        if (current) setDetailLoading(false);
      });
    return () => {
      current = false;
    };
  }, [workspaceId, templateId, reload]);

  const form = useMemo(() => {
    if (!template) return { fields: [], error: "" };
    try {
      return { fields: knowledgeConnectionFields(template), error: "" };
    } catch (reason) {
      return {
        fields: [],
        error: reason instanceof Error ? reason.message : "模板配置无效",
      };
    }
  }, [template]);

  const submit = async (event: React.FormEvent) => {
    event.preventDefault();
    if (!template || submitting) return;
    try {
      const body = buildKnowledgeConnectionBody(
        template,
        name,
        description,
        values,
      );
      const key = JSON.stringify([
        workspaceId,
        templateId,
        template.templateVersion,
        body,
      ]);
      if (intent.current?.key !== key)
        intent.current = { key, token: crypto.randomUUID() };
      setSubmitting(true);
      await installAgentCoreMcpMarketItem(
        workspaceId,
        templateId,
        template.templateVersion!,
        body,
        intent.current.token,
      );
      if (!mounted.current) return;
      showSuccess("知识库连接已提交创建，就绪后可在 Agent 配置中选择");
      navigate("/knowledge-bases?tab=connections");
    } catch (reason) {
      const options = errorToModalOptions(reason);
      if (mounted.current && options)
        showError({ ...options, title: "创建知识库连接失败" });
    } finally {
      if (mounted.current) setSubmitting(false);
    }
  };

  return (
    <form
      onSubmit={(event) => void submit(event)}
      className="mx-auto max-w-3xl space-y-6 rounded-2xl border border-gray-200 bg-white p-6"
    >
      <p className="text-sm text-gray-500">
        连接已有知识库，创建后即可在 Agent 中使用。知识库内容请在对应平台管理。
      </p>
      {loading ? (
        <p className="flex gap-2 text-sm text-gray-500">
          <RefreshCw className="h-4 w-4 animate-spin" />
          加载连接模板...
        </p>
      ) : (
        <>
          <label className="block space-y-2 text-sm font-medium">
            <span>连接类型</span>
            <select
              value={templateId}
              disabled={submitting}
              onChange={(event) => setTemplateId(event.target.value)}
              className={inputClass}
            >
              <option value="">请选择连接类型</option>
              {templates.map((item) => (
                <option key={item.marketItemId} value={item.marketItemId}>
                  {item.name}
                </option>
              ))}
            </select>
          </label>
          {!templates.length && !error && (
            <p className="text-sm text-gray-500">
              当前地域暂无可用的知识库连接模板。
            </p>
          )}
          {template?.description && (
            <p className="whitespace-pre-wrap text-sm text-gray-500">
              {template.description}
            </p>
          )}
          <label className="block space-y-2 text-sm font-medium">
            <span>
              连接名称 <span className="text-red-500">*</span>
            </span>
            <Input
              value={name}
              disabled={submitting}
              onChange={(event) => setName(event.target.value)}
              placeholder="例如 business-knowledge"
              maxLength={128}
              required
            />
          </label>
          <label className="block space-y-2 text-sm font-medium">
            <span>描述</span>
            <Input
              value={description}
              disabled={submitting}
              onChange={(event) => setDescription(event.target.value)}
              placeholder="请输入描述（可选）"
              maxLength={1000}
            />
          </label>
          {detailLoading && (
            <p className="flex gap-2 text-sm text-gray-500">
              <RefreshCw className="h-4 w-4 animate-spin" />
              加载配置表单...
            </p>
          )}
          {form.fields.map((field) => (
            <label
              key={field.key}
              className="block space-y-2 text-sm font-medium"
            >
              <span>
                {field.label}{" "}
                {field.required && <span className="text-red-500">*</span>}
              </span>
              {field.options.length ? (
                <select
                  disabled={submitting}
                  required={field.required}
                  value={values[field.key] ?? field.initialValue}
                  onChange={(event) =>
                    setValues((previous) => ({
                      ...previous,
                      [field.key]: event.target.value,
                    }))
                  }
                  className={inputClass}
                >
                  {!field.initialValue && <option value="">请选择</option>}
                  {field.options.map((option) => (
                    <option key={option.value} value={option.value}>
                      {option.label}
                    </option>
                  ))}
                </select>
              ) : (
                <Input
                  disabled={submitting}
                  type={field.sensitive ? "password" : "text"}
                  value={values[field.key] ?? field.initialValue}
                  onChange={(event) =>
                    setValues((previous) => ({
                      ...previous,
                      [field.key]: event.target.value,
                    }))
                  }
                  placeholder={field.placeholder}
                  required={field.required}
                  minLength={field.schema.minLength}
                  maxLength={field.schema.maxLength}
                />
              )}
              {field.description && (
                <p className="font-normal text-xs leading-5 text-gray-500">
                  {field.description}
                </p>
              )}
            </label>
          ))}
        </>
      )}
      {(error || form.error) && (
        <div
          role="alert"
          className="rounded-lg bg-red-50 p-3 text-sm text-red-700"
        >
          <p>{error || form.error}</p>
          <Button
            type="button"
            variant="outline"
            className="mt-2"
            onClick={() => setReload((value) => value + 1)}
          >
            重新加载
          </Button>
        </div>
      )}
      <div className="flex justify-end gap-3 border-t pt-5">
        <Button
          type="button"
          variant="outline"
          disabled={submitting}
          onClick={() => navigate("/knowledge-bases?tab=connections")}
        >
          取消
        </Button>
        <Button
          type="submit"
          disabled={
            loading ||
            detailLoading ||
            !template ||
            Boolean(error || form.error) ||
            submitting
          }
        >
          {submitting ? "正在创建..." : "创建连接"}
        </Button>
      </div>
    </form>
  );
};

export const CreateKnowledgeBaseConnection: React.FC = () => {
  const navigate = useNavigate();
  const { currentWorkspaceId: workspaceId } = useWorkspace();
  return (
    <div className="h-full overflow-y-auto p-6">
      <div className="mx-auto mb-6 flex max-w-3xl items-center gap-3">
        <Button
          variant="ghost"
          onClick={() => navigate("/knowledge-bases?tab=connections")}
          aria-label="返回知识库"
        >
          <ArrowLeft className="h-5 w-5" />
        </Button>
        <h1 className="text-2xl font-semibold">创建知识库连接</h1>
      </div>
      {workspaceId ? (
        <ConnectionForm key={workspaceId} workspaceId={workspaceId} />
      ) : (
        <p className="text-center text-sm text-gray-500">请先选择工作空间</p>
      )}
    </div>
  );
};
