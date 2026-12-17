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
@Schema(description = "UpdateAssetParam")
public class UpdateAssetParam {

    @Schema(description = "更新后的显示名称，最长 255 个字符，不改变原件内容。")
    @Size(max = 255)
    private String name;

    @Schema(description = "false 时资产不参与普通查看、检索和下载。")
    private Boolean enabled;

    @Schema(description = "仅允许 metadataSchema 声明的字段，按 key 增量合并，未提供的键保留；value 省略、为 null 或空字符串表示删除该键，空数组不修改任何键。固定值或系统变量字段不可由客户覆盖或删除，后端拒绝此类修改。影响检索投影的变更随新代次发布，发布前旧结果仍受当前权限、启用状态和删除状态校验；与 chunkConfiguration 同传时新分块使用合并后的元数据。")
    @Valid
    private List<MetadataItem> metadata;

    @Schema(description = "一期仅支持 AUTO 和 BY_SEPARATOR，maxChunkSize 为 1 至 6000 字符。UPLOADING 状态仅更新配置快照，确认上传后使用；COMPLETED 状态按新策略异步重新解析、切分和向量化，重建切片会覆盖人工正文及启停修改。FAILED 状态不支持重试，PENDING、PROCESSING、DELETING、DELETED 状态也返回 InvalidAssetState。异步处理成功并条件发布前，旧结果仍须通过当前权限、启用和删除状态校验；同请求 enabled=false 时立即停止普通读取。")
    @Valid
    private ChunkConfiguration chunkConfiguration;


    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class MetadataItem {
        @Schema(description = "metadataSchema 中声明的字段名；同一请求中不得重复。固定值及系统变量字段由服务端生成，不接受客户覆盖。", required = true)
        @NotNull
        @Size(max = 64)
        private String key;

        @Schema(description = "按 schema 类型解析的字符串。上传时省略或空值表示未赋值，由 schema 填充；UpdateAsset 中省略、null 或空串表示删除该 key，未提交的 key 保持不变。DATETIME 接受 ISO 8601 含时区、yyyy-MM-dd HH:mm:ss 或 yyyy-MM-dd。")
        @Size(max = 1024)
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
}
