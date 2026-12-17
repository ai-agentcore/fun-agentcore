package com.funagent.dto.params.agentcore.knowledgebase;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.StdSerializer;
import io.swagger.v3.oas.annotations.media.Schema;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import javax.validation.Valid;
import javax.validation.constraints.*;
import lombok.Data;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** FunAgent-owned contract derived from the published OpenAPI schema. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonSerialize(using = UpdateKnowledgeBaseParam.Serializer.class)
@Schema(description = "UpdateKnowledgeBaseParam")
public class UpdateKnowledgeBaseParam {

    @Schema(description = "更新后的知识库名称。")
    @Size(max = 127)
    private String name;

    @Schema(description = "更新后的知识库描述；省略表示不修改，显式 null 表示清空。", nullable = true)
    @Size(max = 255)
    private String description;

    @JsonIgnore
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    private boolean descriptionSubmitted;

    @Schema(description = "已解析默认值的有效配置，仅影响后续新上传或显式重新处理的资产。")
    @Valid
    private ChunkConfiguration chunkConfiguration;

    @Schema(description = "更新知识库级默认检索配置，立即对后续检索请求生效；省略表示不修改。")
    @Valid
    private SearchConfiguration searchConfiguration;

    public void setDescription(String description) {
        this.description = description;
        this.descriptionSubmitted = true;
    }

    /** PATCH distinguishes an absent description from an explicitly submitted null. */
    public static class Serializer extends StdSerializer<UpdateKnowledgeBaseParam> {
        public Serializer() {
            super(UpdateKnowledgeBaseParam.class);
        }

        @Override
        public void serialize(UpdateKnowledgeBaseParam value, JsonGenerator json, SerializerProvider provider)
                throws IOException {
            json.writeStartObject(value);
            if (value.name != null) json.writeStringField("name", value.name);
            if (value.descriptionSubmitted) json.writeStringField("description", value.description);
            if (value.chunkConfiguration != null) json.writeObjectField("chunkConfiguration", value.chunkConfiguration);
            if (value.searchConfiguration != null) json.writeObjectField("searchConfiguration", value.searchConfiguration);
            json.writeEndObject();
        }
    }


    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ChunkConfigurationPreprocessRules {
        @Schema(description = "是否将连续空格、换行、制表符替换为单个空格。")
        private Boolean replaceConsecutiveWhitespace;

        @Schema(description = "是否在解析时删除 URL 和邮箱地址。")
        private Boolean removeUrlsAndEmails;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ChunkConfiguration {
        @Schema(description = "返回已保存的分块策略。AUTO 为自动分块，BY_SEPARATOR 为分隔符分块；BY_LENGTH 和 BY_HEADING 仅为历史配置兼容返回，新建或更新配置时一期仅接受 AUTO 和 BY_SEPARATOR。", allowableValues = {"AUTO", "BY_LENGTH", "BY_SEPARATOR", "BY_HEADING"}, required = true)
        @NotNull
        private String strategy;

        @Schema(description = "BY_SEPARATOR 下必填且非空，按字面字符串整体匹配，不使用正则；其他策略忽略。")
        @Size(max = 32)
        private String separator;

        @Schema(description = "1 至 6000 字符，沿用 EB 的字符长度口径，不是 Token 数；省略使用服务端默认值。")
        @Min(1L)
        @Max(6000L)
        private Integer maxChunkSize;

        @Schema(description = "切分前的文本预处理规则。")
        @Valid
        private ChunkConfigurationPreprocessRules preprocessRules;

        @Schema(description = "仅 BY_LENGTH 生效，单位为字符，缺省为 0；有效值须大于等于 0 且小于有效 maxChunkSize，重叠后仍不超过最大分块长度。其他策略忽略，由后端按策略校验。")
        private Integer overlapSize;

        @Schema(description = "BY_HEADING 下必填且范围为 1 至 6。小于等于此级数的标题均作为边界；更深标题保留在正文，超长节按段落或句子回退，无标题文档退化为智能切分。其他策略忽略，由后端按策略校验。")
        private Integer headingLevel;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class SearchConfiguration {
        @Schema(description = "KEYWORD 为关键词检索，VECTOR 为向量检索，HYBRID 为混合检索。请求优先于知识库配置，均未配置时使用 HYBRID。", allowableValues = {"KEYWORD", "VECTOR", "HYBRID"})
        private String mode;

        @Schema(description = "最多返回 100 条。请求优先于知识库配置，均未配置时使用 10；权限和发布版本过滤后可能不足该数量。")
        @Min(1L)
        @Max(100L)
        private Integer topK;

        @Schema(description = "RRF 为倒数排名融合，WEIGHTED 为加权归一融合。仅 HYBRID 生效，系统默认 RRF。", allowableValues = {"RRF", "WEIGHTED"})
        private String rankAlgorithm;

        @Schema(description = "RRF 的 k 参数，系统默认 60，必须大于 0。")
        @Min(1L)
        private Integer rrfK;

        @Schema(description = "WEIGHTED 的向量路权重，系统默认 0.7，关键词路权重为 1 减去此值。")
        @DecimalMin("0")
        @DecimalMax("1")
        private Double vectorWeight;

        @Schema(description = "适用于三种检索模式；请求显式指定时覆盖本配置，均未配置时为 false。")
        private Boolean rerankEnabled;

        @Schema(description = "支持 qwen3-rerank、qwen3.7-text-rerank、gte-rerank-v2、qwen3-vl-rerank；请求优先于本配置，均未配置时使用 qwen3-rerank。", allowableValues = {"qwen3-rerank", "qwen3.7-text-rerank", "gte-rerank-v2", "qwen3-vl-rerank"})
        private String rerankModel;

    }
}
