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
@Schema(description = "CreateKnowledgeBaseParam")
public class CreateKnowledgeBaseParam {

    @Schema(description = "工作空间内的知识库名称。", required = true)
    @NotNull
    @Size(max = 127)
    private String name;

    @Schema(description = "知识库描述。")
    @Size(max = 255)
    private String description;

    @Schema(description = "声明资产可使用的元数据字段，创建后不可修改；省略表示不使用用户元数据。")
    @Valid
    private List<MetadataSchemaItem> metadataSchema;

    @Schema(description = "仅支持列出的百炼通义系模型；省略时默认 text-embedding-v4。创建后不可修改，更换模型须重建知识库。", allowableValues = {"text-embedding-v3", "text-embedding-v4", "qwen3.7-text-embedding", "qwen3.7-text-embedding-flash"})
    private String embeddingModel;

    @Schema(description = "省略时使用模型默认维度 1024。text-embedding-v3 支持 64、128、256、512、768、1024；text-embedding-v4 支持 64、128、256、512、768、1024、1536、2048；qwen3.7-text-embedding 支持 256、512、768、1024、1536、2048、2560；qwen3.7-text-embedding-flash 支持 256、512、768、1024。创建后不可修改。")
    private Integer embeddingDimension;

    @Schema(description = "已解析默认值的有效配置，仅影响后续新上传或显式重新处理的资产。")
    @Valid
    private ChunkConfiguration chunkConfiguration;

    @Schema(description = "知识库级默认检索配置，检索请求未传对应参数时生效，可通过 UpdateKnowledgeBase 修改。")
    @Valid
    private SearchConfiguration searchConfiguration;


    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class MetadataSchemaItem {
        @Schema(description = "工作空间内知识库的元数据字段名；同一 schema 中唯一，不得占用系统控制字段。", required = true)
        @NotNull
        @Size(max = 64)
        private String name;

        @Schema(description = "STRING、LONG、DOUBLE、BOOLEAN 或 DATETIME。上传和更新的字符串 value 由后端按此类型解析；不接受嵌套对象。", allowableValues = {"STRING", "LONG", "DOUBLE", "BOOLEAN", "DATETIME"}, required = true)
        @NotNull
        private String type;

        @Schema(description = "CONSTANT 表示常量：value 非空时使用固定值，未配置值时由上传赋值；SYSTEM_VARIABLE 表示由系统生成，客户不得覆盖。schema 创建后不可修改。", allowableValues = {"CONSTANT", "SYSTEM_VARIABLE"}, required = true)
        @NotNull
        private String valueMode;

        @Schema(description = "固定值或系统变量名。沿用 DOCUMENT_NAME、FILE_TYPE、FILE_SIZE、DOCUMENT_UPLOAD_TIME、SOURCE_TYPE、SOURCE_URI、SOURCE_MODIFIED_TIME；DOCUMENT_* 在本接口中指资产原件，变量名保留 EB 兼容性。")
        @Size(max = 255)
        private String value;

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
