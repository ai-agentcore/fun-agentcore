package com.funagent.dto.params.agentcore.knowledgebasesource;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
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
@Schema(description = "KnowledgeBaseSourceParameters")
public class KnowledgeBaseSourceParameters {

    @Schema(description = "Source OSS 事件源。")
    @JsonAlias("SourceOSSParameters")
    @JsonProperty("sourceOSSParameters")
    @Valid
    private SourceOSSParameters sourceOSSParameters;

    @Schema(description = "飞书文档源参数")
    @JsonAlias("SourceFeiShuDocsParameters")
    @JsonProperty("sourceFeiShuDocsParameters")
    @Valid
    private SourceFeiShuDocsParameters sourceFeiShuDocsParameters;


    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class SourceOSSParameters {
        @Schema(description = "授权事件总线 EventBridge 读取 OSS文件的角色名称，要求该角色至少具有OSS的只读权限。")
        @JsonAlias("RoleName")
        @JsonProperty("roleName")
        private String roleName;

        @Schema(description = "对象存储OSS中的存储空间名称。")
        @JsonAlias("BucketName")
        @JsonProperty("bucketName")
        private String bucketName;

        @Schema(description = "文件路径前缀。")
        @JsonAlias("Prefix")
        @JsonProperty("prefix")
        private String prefix;

        @Schema(description = "数据加载模式，single表示单文档加载，element表示分块加载。\n取值：single/element\n默认为single")
        @JsonAlias("LoadMode")
        @JsonProperty("loadMode")
        private String loadMode = "single";

        @Schema(description = "文档加载器。")
        @JsonAlias("LoadFormat")
        @JsonProperty("loadFormat")
        private String loadFormat = "binary";

        @Schema(description = "分隔符，在分块加载模式下，以该分隔符作为文本的分块标识符，默认以换行符\\n作为分隔符。")
        @JsonAlias("Delimiter")
        @JsonProperty("delimiter")
        private String delimiter;

        @Schema(description = "文件后缀白名单")
        @JsonAlias("FileExtensions")
        @JsonProperty("fileExtensions")
        @Valid
        private List<String> fileExtensions;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class SourceFeiShuDocsParameters {
        @Schema(description = "飞书自建应用的 App ID，在飞书开放平台创建应用后获取")
        @JsonAlias("AppId")
        @JsonProperty("appId")
        private String appId;

        @Schema(description = "飞书自建应用的 App Secret，在飞书开放平台创建应用后获取")
        @JsonAlias("AppSecret")
        @JsonProperty("appSecret")
        private String appSecret;

        @Schema(description = "飞书知识空间名称，需精确匹配")
        @JsonAlias("KnowledgeSpaceName")
        @JsonProperty("knowledgeSpaceName")
        private String knowledgeSpaceName;

        @Schema(description = "文档加载模式：block 表示按块切分，每个文档块一条事件；single（默认）表示整篇文档一条事件，携带文件名/修改时间/原文链接等元数据扩展键，导入 EventHouse 知识库时使用此模式")
        @JsonAlias("LoadMode")
        @JsonProperty("loadMode")
        private String loadMode = "single";

    }
}
