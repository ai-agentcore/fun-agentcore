import React from "react";
import type {
  CreateKnowledgeBaseParamSearchConfiguration,
  CreateKnowledgeBaseParamChunkConfiguration,
} from "../../api/dto/knowledgeBase";
import { Field, fieldClass } from "./KnowledgeUi";

export const embeddingModels: Record<string, number[]> = {
  "text-embedding-v4": [64, 128, 256, 512, 768, 1024, 1536, 2048],
  "text-embedding-v3": [64, 128, 256, 512, 768, 1024],
  "qwen3.7-text-embedding": [256, 512, 768, 1024, 1536, 2048, 2560],
  "qwen3.7-text-embedding-flash": [256, 512, 768, 1024],
};
export const defaultSearch = {
  mode: "HYBRID",
  topK: 10,
  rankAlgorithm: "RRF",
  rrfK: 60,
  vectorWeight: 0.7,
  rerankEnabled: false,
  rerankModel: "qwen3-rerank",
};

export const ChunkConfigurationFields = ({
  value,
  onChange,
}: {
  value: CreateKnowledgeBaseParamChunkConfiguration;
  onChange: (v: CreateKnowledgeBaseParamChunkConfiguration) => void;
}) => (
  <div className="space-y-4">
    <div className="grid gap-4 sm:grid-cols-2">
      <Field label="分片策略">
        <select
          className={fieldClass}
          value={value.strategy}
          onChange={(e) => onChange({ ...value, strategy: e.target.value })}
        >
          {value.strategy &&
            !["AUTO", "BY_SEPARATOR"].includes(value.strategy) && (
              <option value={value.strategy} disabled>
                {value.strategy}（历史配置）
              </option>
            )}
          <option value="AUTO">智能分片</option>
          <option value="BY_SEPARATOR">按分隔符分片</option>
        </select>
      </Field>
      <Field label="最大分片长度" hint="1～6000 个字符">
        <input
          className={fieldClass}
          type="number"
          min={1}
          max={6000}
          required
          value={value.maxChunkSize ?? 512}
          onChange={(e) =>
            onChange({ ...value, maxChunkSize: Number(e.target.value) })
          }
        />
      </Field>
    </div>
    {value.strategy === "BY_SEPARATOR" && (
      <Field label="分隔符" hint="按完整字符串匹配">
        <input
          className={fieldClass}
          maxLength={32}
          required
          value={value.separator ?? ""}
          onChange={(e) => onChange({ ...value, separator: e.target.value })}
        />
      </Field>
    )}
    <label className="flex items-center gap-2 text-sm text-gray-600">
      <input
        type="checkbox"
        checked={value.preprocessRules?.replaceConsecutiveWhitespace ?? false}
        onChange={(e) =>
          onChange({
            ...value,
            preprocessRules: {
              ...value.preprocessRules,
              replaceConsecutiveWhitespace: e.target.checked,
            },
          })
        }
      />
      合并连续空格、换行与制表符
    </label>
    <label className="flex items-center gap-2 text-sm text-gray-600">
      <input
        type="checkbox"
        checked={value.preprocessRules?.removeUrlsAndEmails ?? false}
        onChange={(e) =>
          onChange({
            ...value,
            preprocessRules: {
              ...value.preprocessRules,
              removeUrlsAndEmails: e.target.checked,
            },
          })
        }
      />
      移除 URL 和邮箱地址
    </label>
  </div>
);

export const SearchConfigurationFields = ({
  value,
  onChange,
  regionId,
}: {
  value: CreateKnowledgeBaseParamSearchConfiguration;
  onChange: (v: CreateKnowledgeBaseParamSearchConfiguration) => void;
  regionId?: string;
}) => {
  const models =
    regionId && (regionId === "cn-hongkong" || !regionId.startsWith("cn-"))
      ? ["qwen3-rerank"]
      : [
          "qwen3-rerank",
          "qwen3.7-text-rerank",
          "gte-rerank-v2",
          "qwen3-vl-rerank",
        ];
  return (
    <div className="space-y-4">
      <div className="grid gap-4 sm:grid-cols-2">
        <Field label="检索方式">
          <select
            className={fieldClass}
            value={value.mode}
            onChange={(e) => onChange({ ...value, mode: e.target.value })}
          >
            <option value="HYBRID">混合检索</option>
            <option value="KEYWORD">关键词检索</option>
            <option value="VECTOR">向量检索</option>
          </select>
        </Field>
        <Field label="返回数量 Top K">
          <input
            className={fieldClass}
            type="number"
            required
            min={1}
            max={100}
            value={value.topK}
            onChange={(e) =>
              onChange({ ...value, topK: Number(e.target.value) })
            }
          />
        </Field>
      </div>
      {value.mode === "HYBRID" && (
        <div className="grid gap-4 sm:grid-cols-2">
          <Field label="融合算法">
            <select
              className={fieldClass}
              value={value.rankAlgorithm}
              onChange={(e) =>
                onChange({ ...value, rankAlgorithm: e.target.value })
              }
            >
              <option value="RRF">倒数排名融合 RRF</option>
              <option value="WEIGHTED">加权融合</option>
            </select>
          </Field>
          {value.rankAlgorithm === "WEIGHTED" ? (
            <Field label="向量权重">
              <input
                className={fieldClass}
                type="number"
                min={0}
                max={1}
                step={0.05}
                required
                value={value.vectorWeight}
                onChange={(e) =>
                  onChange({ ...value, vectorWeight: Number(e.target.value) })
                }
              />
            </Field>
          ) : (
            <Field label="RRF k">
              <input
                className={fieldClass}
                type="number"
                min={1}
                required
                value={value.rrfK}
                onChange={(e) =>
                  onChange({ ...value, rrfK: Number(e.target.value) })
                }
              />
            </Field>
          )}
        </div>
      )}
      <label className="flex items-center gap-2 text-sm text-gray-600">
        <input
          type="checkbox"
          checked={value.rerankEnabled}
          onChange={(e) =>
            onChange({ ...value, rerankEnabled: e.target.checked })
          }
        />
        启用重排序
      </label>
      {value.rerankEnabled && (
        <Field label="重排序模型">
          <select
            className={fieldClass}
            value={value.rerankModel}
            onChange={(e) =>
              onChange({ ...value, rerankModel: e.target.value })
            }
          >
            {models.map((model) => (
              <option key={model}>{model}</option>
            ))}
          </select>
        </Field>
      )}
    </div>
  );
};
