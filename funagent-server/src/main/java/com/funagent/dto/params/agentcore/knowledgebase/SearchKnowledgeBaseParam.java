package com.funagent.dto.params.agentcore.knowledgebase;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import javax.validation.Valid;
import javax.validation.constraints.*;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned contract derived from the published OpenAPI schema. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "SearchKnowledgeBaseParam")
public class SearchKnowledgeBaseParam {

    @Schema(description = "关键词检索与向量检索均基于该文本，最长 4096 个字符。", required = true)
    @NotNull
    @Size(max = 4096)
    private String query;

    @Schema(description = "KEYWORD 为关键词检索，VECTOR 为向量检索，HYBRID 为混合检索。省略时使用知识库配置，未配置时默认 HYBRID。", allowableValues = {"KEYWORD", "VECTOR", "HYBRID"})
    private String mode;

    @Schema(description = "取值范围为 1～100；省略时使用知识库配置，未配置时默认 10。权限和过滤校验后实际结果数可能更少。")
    @Min(1L)
    @Max(100L)
    private Integer topK;

    @Schema(description = "按文档元数据过滤检索结果的 JSON 表达式树，最长 8192 个字符。逻辑节点为 {\"AndAll\":[子节点...]}（全部满足）、{\"OrAll\":[子节点...]}（任一满足）、{\"NotAll\":[子节点...]}（全部不满足），支持嵌套。叶子为 {\"Key\":字段名,\"Operator\":操作符,\"Value\":值}，In、NotIn 使用 \"Values\":[值...]。操作符为 Equals、NotEquals、In、NotIn、GreaterThan、GreaterThanOrEqual、LessThan、LessThanOrEqual、StartsWith、StringContains；范围操作只适用于 LONG、DOUBLE、DATETIME，字符串操作只适用于 STRING。字段必须在知识库 metadataSchema 中声明；嵌套深度不超过 5，叶子条件总数不超过 20。DATETIME 值接受含时区 ISO-8601、yyyy-MM-dd HH:mm:ss 或 yyyy-MM-dd。不接受 OTS DSL、系统字段或租户控制字段。")
    @Size(max = 8192)
    private String metadataFilter;

    @Schema(description = "适用于 KEYWORD、VECTOR、HYBRID 全部模式。显式值覆盖知识库配置；省略时使用知识库配置，未配置时默认 false。")
    private Boolean rerank;

    @Schema(description = "本次请求覆盖知识库的 RRF 融合参数，仅 HYBRID 模式生效，必须大于 0。省略时使用知识库配置，未配置时默认 60。")
    @Min(1L)
    private Integer rrfK;

    @Schema(description = "RRF 为倒数排名融合，WEIGHTED 为加权归一融合。仅 HYBRID 模式生效；非 HYBRID 模式显式传入 WEIGHTED 返回 InvalidParameter。省略时使用知识库配置，未配置时默认 RRF。", allowableValues = {"RRF", "WEIGHTED"})
    private String rankAlgorithm;

    @Schema(description = "WEIGHTED 融合的向量路权重，范围 [0, 1]，关键词路权重为 1 减去该值。省略时使用知识库配置，未配置时默认 0.7。")
    @DecimalMin("0")
    @DecimalMax("1")
    private Double vectorWeight;

    @Schema(description = "启用重排时在全部检索模式生效。取值为 qwen3-rerank、qwen3.7-text-rerank、gte-rerank-v2、qwen3-vl-rerank。省略时使用知识库配置，未配置时默认 qwen3-rerank。不同模型的分数分布不可横向比较，同一知识库建议固定使用同一模型。", allowableValues = {"qwen3-rerank", "qwen3.7-text-rerank", "gte-rerank-v2", "qwen3-vl-rerank"})
    private String rerankModel;


}
