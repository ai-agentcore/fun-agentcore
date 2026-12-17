package com.funagent.dto.result.agentcore.knowledgebase;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned contract derived from the published OpenAPI schema. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AssetResult")
public class AssetResult {

    @Schema(description = "资产的稳定 ID。新建时可指定；未指定 assetId 但提供 clientToken 时由平台按资源范围和 clientToken 稳定派生，两者均未提供时每次请求创建新资产。overwrite=true 可以为同一资产登记新的上传会话，新结果发布前继续使用旧发布版本。")
    private String assetId;

    @Schema(description = "资产所属知识库。")
    private String knowledgeBaseId;

    @Schema(description = "资产所属工作空间。")
    private String workspaceId;

    @Schema(description = "默认采用上传文件名，可通过 UpdateAsset 修改显示名称。")
    private String name;

    @Schema(description = "当前上传原件的文件名；修改显示名称不改变此值。")
    private String fileName;

    @Schema(description = "该资产上传原件的 MIME 类型。")
    private String contentType;

    @Schema(description = "当前原件字节数；上传确认前不返回，确认后返回经 OSS HEAD 校验的实际大小。")
    private Long sizeBytes;

    @Schema(description = "当前已发布结果的 Chunk 总数，首次发布前为 0；重新分块或编辑处理中仍统计已发布结果。")
    private Integer chunkCount;

    @Schema(description = "资产导入渠道，如 UPLOAD、OSS；由平台根据可信接入路径记录，不用于授予访问权限。")
    private String sourceType;

    @Schema(description = "原件来源的 URI，仅用于溯源，不是下载授权，也不触发服务端抓取。")
    private String sourceUri;

    @Schema(description = "源文件最后修改时间，UTC epoch 毫秒；未提供时不返回。")
    private Long sourceModifiedTime;

    @Schema(description = "本次资产处理使用的有效分块配置。上传显式配置优先于知识库默认值；后续知识库配置修改不改变该快照。")
    private ChunkConfiguration chunkConfiguration;

    @Schema(description = "文档当前上传或处理状态。上传、重建和 Chunk 正文编辑均通过 GetAsset 轮询；PENDING 为等待处理，PROCESSING 为正在处理，完成发布后为 COMPLETED，最终失败为 FAILED 并返回 lastError。不表示某次历史请求的结果。首次处理失败没有可读结果；覆盖上传、重建或编辑期间以及失败后，已发布结果在启用和删除状态允许时仍可读。", allowableValues = {"UPLOADING", "PENDING", "PROCESSING", "COMPLETED", "FAILED", "DELETING", "DELETED"})
    private String status;

    @Schema(description = "禁用后不参与普通查看、检索和下载；管理接口仍受管理权限控制。")
    private Boolean enabled;

    @Schema(description = "已发布版本存在且资产未禁用、未删除时为 true；重新分块或编辑失败时可能仍为 true，首次处理失败时为 false。")
    private Boolean publishedResultAvailable;

    @Schema(description = "当前上传或处理的脱敏错误；不含内部凭据、路径和运行标识。")
    private LastError lastError;

    @Schema(description = "ISO 8601 UTC 时间。")
    private String createdAt;

    @Schema(description = "ISO 8601 UTC 时间。")
    private String updatedAt;

    @Schema(description = "已生效的完整元数据键值列表，含常量和系统变量结果；涉及检索投影的补丁在新结果发布前不覆盖旧生效值。")
    private List<MetadataItem> metadata;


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
        private String strategy;

        @Schema(description = "BY_SEPARATOR 下必填且非空，按字面字符串整体匹配，不使用正则；其他策略忽略。")
        private String separator;

        @Schema(description = "1 至 6000 字符，沿用 EB 的字符长度口径，不是 Token 数；省略使用服务端默认值。")
        private Integer maxChunkSize;

        @Schema(description = "仅 BY_LENGTH 生效，单位为字符，缺省为 0；有效值须大于等于 0 且小于有效 maxChunkSize，重叠后仍不超过最大分块长度。其他策略忽略，由后端按策略校验。")
        private Integer overlapSize;

        @Schema(description = "BY_HEADING 下必填且范围为 1 至 6。小于等于此级数的标题均作为边界；更深标题保留在正文，超长节按段落或句子回退，无标题文档退化为智能切分。其他策略忽略，由后端按策略校验。")
        private Integer headingLevel;

        @Schema(description = "切分前的文本预处理规则。")
        private ChunkConfigurationPreprocessRules preprocessRules;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class LastError {
        @Schema(description = "稳定的产品错误码；不返回内部任务标识、堆栈或存储地址。")
        private String code;

        @Schema(description = "可向用户展示的脱敏错误摘要。")
        private String message;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class MetadataItem {
        @Schema(description = "metadataSchema 中声明的字段名；同一请求中不得重复。固定值及系统变量字段由服务端生成，不接受客户覆盖。", required = true)
        private String key;

        @Schema(description = "按 schema 类型解析的字符串。上传时省略或空值表示未赋值，由 schema 填充；UpdateAsset 中省略、null 或空串表示删除该 key，未提交的 key 保持不变。DATETIME 接受 ISO 8601 含时区、yyyy-MM-dd HH:mm:ss 或 yyyy-MM-dd。")
        private String value;

    }
}
