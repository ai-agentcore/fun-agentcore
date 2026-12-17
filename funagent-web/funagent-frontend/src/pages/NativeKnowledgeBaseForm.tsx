import React, { useEffect, useRef, useState } from "react";
import { ArrowLeft, Plus, Trash2 } from "lucide-react";
import { useNavigate, useParams } from "react-router-dom";
import {
  createKnowledgeBase,
  getKnowledgeBase,
  updateKnowledgeBase,
} from "../api/nativeKnowledgeBases";
import type {
  CreateKnowledgeBaseParam,
  CreateKnowledgeBaseParamMetadataSchemaItem,
} from "../api/dto/knowledgeBase";
import { Button } from "../components/ui/button";
import {
  Field,
  fieldClass,
  LoadState,
} from "../components/knowledge/KnowledgeUi";
import {
  ChunkConfigurationFields,
  SearchConfigurationFields,
  embeddingModels,
  defaultSearch,
} from "../components/knowledge/KnowledgeConfiguration";
import { useWorkspace } from "../contexts/WorkspaceContext";
import { useAlert } from "../contexts/AlertContext";
import { errorToModalOptions } from "../contexts/ErrorModalContext";
import { useScopedRequestGuard } from "../hooks/useScopedRequestGuard";

export const NativeKnowledgeBaseForm: React.FC = () => {
  const { currentWorkspaceId } = useWorkspace();
  const { knowledgeBaseId } = useParams();
  return (
    <KnowledgeBaseForm
      key={`${currentWorkspaceId}:${knowledgeBaseId}`}
      workspaceId={currentWorkspaceId}
      knowledgeBaseId={knowledgeBaseId}
    />
  );
};

const KnowledgeBaseForm = ({
  workspaceId,
  knowledgeBaseId,
}: {
  workspaceId: string | null;
  knowledgeBaseId?: string;
}) => {
  const navigate = useNavigate();
  const { showError, showSuccess } = useAlert();
  const { workspaces } = useWorkspace();
  const regionId = workspaces.find((w) => w.id === workspaceId)?.regionId;
  const guard = useScopedRequestGuard(`${workspaceId}:${knowledgeBaseId}`);
  const [value, setValue] = useState<CreateKnowledgeBaseParam>({
    name: "",
    description: "",
    embeddingModel: "text-embedding-v4",
    embeddingDimension: 1024,
    chunkConfiguration: { strategy: "AUTO", maxChunkSize: 512 },
    searchConfiguration: defaultSearch,
    metadataSchema: [],
  });
  const [loading, setLoading] = useState(Boolean(knowledgeBaseId));
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);
  const retry = useRef({ body: "", token: "" });
  useEffect(() => {
    if (!workspaceId || !knowledgeBaseId) {
      setLoading(false);
      return;
    }
    const valid = guard("load");
    getKnowledgeBase(workspaceId, knowledgeBaseId)
      .then((result) => {
        if (valid())
          setValue({
            ...result,
            searchConfiguration: {
              ...defaultSearch,
              ...result.searchConfiguration,
            },
          });
      })
      .catch((e) => {
        if (valid()) setError(e.message);
      })
      .finally(() => {
        if (valid()) setLoading(false);
      });
  }, [workspaceId, knowledgeBaseId, guard]);
  const updateMetadata = (
    i: number,
    patch: Partial<CreateKnowledgeBaseParamMetadataSchemaItem>,
  ) =>
    setValue((v) => ({
      ...v,
      metadataSchema: v.metadataSchema?.map((m, n) =>
        n === i ? { ...m, ...patch } : m,
      ),
    }));
  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!workspaceId) return;
    const valid = guard("save");
    setSaving(true);
    const body = { ...value, name: value.name?.trim() };
    try {
      let id = knowledgeBaseId;
      if (id)
        await updateKnowledgeBase(workspaceId, id, {
          name: body.name,
          description: body.description?.trim() || null,
          searchConfiguration: body.searchConfiguration,
          ...(["AUTO", "BY_SEPARATOR"].includes(
            body.chunkConfiguration?.strategy ?? "",
          )
            ? { chunkConfiguration: body.chunkConfiguration }
            : {}),
        });
      else {
        const payload: CreateKnowledgeBaseParam = {
          name: body.name,
          description: body.description,
          embeddingModel: body.embeddingModel,
          embeddingDimension: body.embeddingDimension,
          chunkConfiguration: body.chunkConfiguration,
          searchConfiguration: body.searchConfiguration,
          metadataSchema: body.metadataSchema,
        };
        const serialized = JSON.stringify(payload);
        if (retry.current.body !== serialized)
          retry.current = { body: serialized, token: crypto.randomUUID() };
        const result = await createKnowledgeBase(
          workspaceId,
          payload,
          retry.current.token,
        );
        id = result.knowledgeBaseId;
      }
      if (valid()) {
        showSuccess(
          knowledgeBaseId
            ? "知识库已更新"
            : "知识库已提交创建，请在创建完成后上传文档或配置来源",
        );
        navigate(`/knowledge-bases/native/${encodeURIComponent(id!)}`);
      }
    } catch (reason) {
      if (valid()) {
        const options = errorToModalOptions(reason);
        if (options) showError(options);
      }
    } finally {
      if (valid()) setSaving(false);
    }
  };
  return (
    <div className="flex h-full flex-col bg-gray-50">
      <header className="flex shrink-0 items-center gap-3 border-b bg-white px-6 py-4">
        <Button
          variant="ghost"
          size="icon"
          aria-label="返回"
          onClick={() =>
            navigate(
              knowledgeBaseId
                ? `/knowledge-bases/native/${encodeURIComponent(knowledgeBaseId)}`
                : "/knowledge-bases",
            )
          }
        >
          <ArrowLeft className="h-5 w-5" />
        </Button>
        <div>
          <h1 className="text-xl font-semibold">
            {knowledgeBaseId ? "编辑知识库" : "创建知识库"}
          </h1>
          <p className="mt-1 text-sm text-gray-500">
            {knowledgeBaseId
              ? "管理分片和检索配置"
              : "先创建知识库，再上传文件或配置外部来源"}
          </p>
        </div>
      </header>
      <main className="min-h-0 flex-1 overflow-y-auto p-6">
        <LoadState
          loading={loading}
          error={error}
          empty={!workspaceId ? "请先选择工作空间" : undefined}
        >
          <form onSubmit={submit} className="mx-auto max-w-4xl space-y-6">
            <section className="space-y-5 rounded-2xl border bg-white p-6">
              <h2 className="font-semibold">基本信息</h2>
              <Field label="名称">
                <input
                  required
                  maxLength={127}
                  className={fieldClass}
                  value={value.name ?? ""}
                  onChange={(e) => setValue({ ...value, name: e.target.value })}
                />
              </Field>
              <Field label="描述">
                <textarea
                  className={fieldClass}
                  maxLength={255}
                  rows={3}
                  value={value.description ?? ""}
                  onChange={(e) =>
                    setValue({ ...value, description: e.target.value })
                  }
                />
              </Field>
              <div className="grid gap-4 sm:grid-cols-2">
                <Field label="向量模型" hint="创建后不可修改">
                  <select
                    className={fieldClass}
                    disabled={Boolean(knowledgeBaseId)}
                    value={value.embeddingModel}
                    onChange={(e) =>
                      setValue({
                        ...value,
                        embeddingModel: e.target.value,
                        embeddingDimension: 1024,
                      })
                    }
                  >
                    {Object.keys(embeddingModels).map((model) => (
                      <option key={model}>{model}</option>
                    ))}
                  </select>
                </Field>
                <Field label="向量维度">
                  <select
                    className={fieldClass}
                    disabled={Boolean(knowledgeBaseId)}
                    value={value.embeddingDimension}
                    onChange={(e) =>
                      setValue({
                        ...value,
                        embeddingDimension: Number(e.target.value),
                      })
                    }
                  >
                    {(embeddingModels[value.embeddingModel!] ?? []).map((n) => (
                      <option key={n}>{n}</option>
                    ))}
                  </select>
                </Field>
              </div>
            </section>
            <section className="space-y-5 rounded-2xl border bg-white p-6">
              <div>
                <h2 className="font-semibold">分片设置</h2>
                <p className="mt-1 text-xs text-gray-500">
                  修改后用于后续上传或重新处理的文档
                </p>
              </div>
              <ChunkConfigurationFields
                value={value.chunkConfiguration!}
                onChange={(chunkConfiguration) =>
                  setValue({ ...value, chunkConfiguration })
                }
              />
            </section>
            <section className="space-y-5 rounded-2xl border bg-white p-6">
              <h2 className="font-semibold">检索设置</h2>
              <SearchConfigurationFields
                value={value.searchConfiguration!}
                onChange={(searchConfiguration) =>
                  setValue({ ...value, searchConfiguration })
                }
                regionId={regionId}
              />
            </section>
            {!knowledgeBaseId && (
              <section className="space-y-4 rounded-2xl border bg-white p-6">
                <div className="flex items-center justify-between">
                  <div>
                    <h2 className="font-semibold">文档元数据</h2>
                    <p className="mt-1 text-xs text-gray-500">
                      可选；字段定义创建后不可修改
                    </p>
                  </div>
                  <Button
                    type="button"
                    size="sm"
                    variant="outline"
                    onClick={() =>
                      setValue({
                        ...value,
                        metadataSchema: [
                          ...(value.metadataSchema ?? []),
                          { name: "", type: "STRING", valueMode: "CONSTANT" },
                        ],
                      })
                    }
                  >
                    <Plus className="mr-1 h-4 w-4" />
                    添加字段
                  </Button>
                </div>
                {value.metadataSchema?.map((m, i) => (
                  <div
                    key={i}
                    className="grid items-end gap-3 rounded-lg bg-gray-50 p-3 sm:grid-cols-[1fr_100px_120px_1fr_36px]"
                  >
                    <Field label="字段名">
                      <input
                        className={fieldClass}
                        required
                        maxLength={64}
                        value={m.name}
                        onChange={(e) =>
                          updateMetadata(i, { name: e.target.value })
                        }
                      />
                    </Field>
                    <Field label="类型">
                      <select
                        className={fieldClass}
                        value={m.type}
                        onChange={(e) =>
                          updateMetadata(i, { type: e.target.value })
                        }
                      >
                        {[
                          "STRING",
                          "LONG",
                          "DOUBLE",
                          "BOOLEAN",
                          "DATETIME",
                        ].map((v) => (
                          <option key={v}>{v}</option>
                        ))}
                      </select>
                    </Field>
                    <Field label="赋值方式">
                      <select
                        className={fieldClass}
                        value={m.valueMode}
                        onChange={(e) =>
                          updateMetadata(i, {
                            valueMode: e.target.value,
                            value: "",
                          })
                        }
                      >
                        <option value="CONSTANT">常量／上传赋值</option>
                        <option value="SYSTEM_VARIABLE">系统变量</option>
                      </select>
                    </Field>
                    <Field
                      label={
                        m.valueMode === "SYSTEM_VARIABLE"
                          ? "系统变量"
                          : "固定值（可选）"
                      }
                    >
                      {m.valueMode === "SYSTEM_VARIABLE" ? (
                        <select
                          required
                          className={fieldClass}
                          value={m.value ?? ""}
                          onChange={(e) =>
                            updateMetadata(i, { value: e.target.value })
                          }
                        >
                          <option value="">请选择</option>
                          {[
                            "DOCUMENT_NAME",
                            "FILE_TYPE",
                            "FILE_SIZE",
                            "DOCUMENT_UPLOAD_TIME",
                            "SOURCE_TYPE",
                            "SOURCE_URI",
                            "SOURCE_MODIFIED_TIME",
                          ].map((v) => (
                            <option key={v}>{v}</option>
                          ))}
                        </select>
                      ) : (
                        <input
                          className={fieldClass}
                          maxLength={255}
                          value={m.value ?? ""}
                          onChange={(e) =>
                            updateMetadata(i, { value: e.target.value })
                          }
                        />
                      )}
                    </Field>
                    <Button
                      type="button"
                      variant="ghost"
                      size="icon"
                      aria-label="删除字段"
                      className="text-red-600"
                      onClick={() =>
                        setValue({
                          ...value,
                          metadataSchema: value.metadataSchema?.filter(
                            (_, n) => i !== n,
                          ),
                        })
                      }
                    >
                      <Trash2 className="h-4 w-4" />
                    </Button>
                  </div>
                ))}
              </section>
            )}
            <div className="flex justify-end gap-3 pb-4">
              <Button
                type="button"
                variant="outline"
                onClick={() => navigate("/knowledge-bases")}
              >
                取消
              </Button>
              <Button type="submit" disabled={saving}>
                {saving ? "提交中..." : knowledgeBaseId ? "保存" : "创建知识库"}
              </Button>
            </div>
          </form>
        </LoadState>
      </main>
    </div>
  );
};
