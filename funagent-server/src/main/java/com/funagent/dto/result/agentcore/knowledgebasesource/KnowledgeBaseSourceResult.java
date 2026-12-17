package com.funagent.dto.result.agentcore.knowledgebasesource;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned contract derived from the published OpenAPI schema. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "KnowledgeBaseSourceResult")
public class KnowledgeBaseSourceResult {

    @Schema(description = "获取到的事件流的名称。")
    @JsonAlias("EventStreamingName")
    @JsonProperty("eventStreamingName")
    private String eventStreamingName;

    @Schema(description = "获取到的事件流的描述。")
    @JsonAlias("Description")
    @JsonProperty("description")
    private String description;

    @Schema(description = "事件提供方。必须选择一种Source，且最多只能选择一种Source进行填选。")
    @JsonAlias("Source")
    @JsonProperty("source")
    private Source source;

    @Schema(description = "事件过滤规则，如果不指定表示匹配全部事件。")
    @JsonAlias("FilterPattern")
    @JsonProperty("filterPattern")
    private String filterPattern;

    @Schema(description = "事件目标。")
    @JsonAlias("Sink")
    @JsonProperty("sink")
    private Sink sink;

    @Schema(description = "运行环境参数。")
    @JsonAlias("RunOptions")
    @JsonProperty("runOptions")
    private RunOptions runOptions;

    @Schema(description = "获取到的事件流的状态。")
    @JsonAlias("Status")
    @JsonProperty("status")
    private String status;

    @Schema(description = "资源组ID")
    @JsonAlias("ResourceGroupId")
    @JsonProperty("resourceGroupId")
    private String resourceGroupId;

    @Schema(description = "详细状态。")
    @JsonAlias("DetailedStatus")
    @JsonProperty("detailedStatus")
    private DetailedStatus detailedStatus;


    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class SourceSourceOSSParameters {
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
        private String loadMode;

        @Schema(description = "文档加载器。")
        @JsonAlias("LoadFormat")
        @JsonProperty("loadFormat")
        private String loadFormat;

        @Schema(description = "分隔符，在分块加载模式下，以该分隔符作为文本的分块标识符，默认以换行符\\n作为分隔符。")
        @JsonAlias("Delimiter")
        @JsonProperty("delimiter")
        private String delimiter;

        @Schema(description = "文件后缀白名单")
        @JsonAlias("FileExtensions")
        @JsonProperty("fileExtensions")
        private List<String> fileExtensions;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class SourceSourceFeiShuDocsParameters {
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
        private String loadMode;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Source {
        @Schema(description = "Source OSS 事件源。")
        @JsonAlias("SourceOSSParameters")
        @JsonProperty("sourceOSSParameters")
        private SourceSourceOSSParameters sourceOSSParameters;

        @Schema(description = "飞书文档源参数")
        @JsonAlias("SourceFeiShuDocsParameters")
        @JsonProperty("sourceFeiShuDocsParameters")
        private SourceSourceFeiShuDocsParameters sourceFeiShuDocsParameters;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class SinkSinkAgentCoreKnowledgeBaseParameters {
        @Schema(description = "AgentCore 工作空间 ID。", required = true)
        @JsonAlias("WorkspaceId")
        @JsonProperty("workspaceId")
        private String workspaceId;

        @Schema(description = "AgentCore 知识库 ID。", required = true)
        @JsonAlias("KnowledgeBaseId")
        @JsonProperty("knowledgeBaseId")
        private String knowledgeBaseId;

        @Schema(description = "AgentCore 知识库角色名称。", required = true)
        @JsonAlias("RoleName")
        @JsonProperty("roleName")
        private String roleName;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Sink {
        @Schema(description = "AgentCore知识库参数")
        @JsonAlias("SinkAgentCoreKnowledgeBaseParameters")
        @JsonProperty("sinkAgentCoreKnowledgeBaseParameters")
        private SinkSinkAgentCoreKnowledgeBaseParameters sinkAgentCoreKnowledgeBaseParameters;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class RunOptionsRetryStrategy {
        @Schema(description = "重试策略：BACKOFF_RETRY（退避重试）和EXPONENTIALDECAY_RETRY（指数衰减重试）。")
        @JsonAlias("PushRetryStrategy")
        @JsonProperty("pushRetryStrategy")
        private String pushRetryStrategy;

        @Schema(description = "最大重试时间。")
        @JsonAlias("MaximumEventAgeInSeconds")
        @JsonProperty("maximumEventAgeInSeconds")
        private Double maximumEventAgeInSeconds;

        @Schema(description = "最大重试次数。")
        @JsonAlias("MaximumRetryAttempts")
        @JsonProperty("maximumRetryAttempts")
        private Double maximumRetryAttempts;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class RunOptionsDeadLetterQueue {
        @Schema(description = "死信队列ARN。")
        @JsonAlias("Arn")
        @JsonProperty("arn")
        private String arn;

        @Schema(description = "死信队列的网络类型。")
        @JsonAlias("Network")
        @JsonProperty("network")
        private String network;

        @Schema(description = "死信队列所在的VPC网络ID。")
        @JsonAlias("VpcId")
        @JsonProperty("vpcId")
        private String vpcId;

        @Schema(description = "死信队列所在的虚拟交换机ID。")
        @JsonAlias("VSwitchIds")
        @JsonProperty("vSwitchIds")
        private String vSwitchIds;

        @Schema(description = "死信队列所在实例的安全组ID。")
        @JsonAlias("SecurityGroupId")
        @JsonProperty("securityGroupId")
        private String securityGroupId;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class RunOptionsBatchWindow {
        @Schema(description = "窗口中最大可容纳的事件数量。当达到此阈值，会触发窗口内的数据往下游推送。当存在多个窗口时，有一个窗口满足即触发。")
        @JsonAlias("CountBasedWindow")
        @JsonProperty("countBasedWindow")
        private Integer countBasedWindow;

        @Schema(description = "窗口中最大可容纳的时间范围内的事件（单位秒）。当达到此阈值，会触发窗口内的数据往下游推送。当存在多个窗口时，有一个窗口满足即触发。")
        @JsonAlias("TimeBasedWindow")
        @JsonProperty("timeBasedWindow")
        private Integer timeBasedWindow;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class RunOptionsBusinessOption {
        @Schema(description = "业务模式。")
        @JsonAlias("BusinessMode")
        @JsonProperty("businessMode")
        private String businessMode;

        @Schema(description = "最小容量单元数。")
        @JsonAlias("MinCapacityUnitCount")
        @JsonProperty("minCapacityUnitCount")
        private Long minCapacityUnitCount;

        @Schema(description = "最大容量单元数。")
        @JsonAlias("MaxCapacityUnitCount")
        @JsonProperty("maxCapacityUnitCount")
        private Long maxCapacityUnitCount;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class RunOptions {
        @Schema(description = "并发数。")
        @JsonAlias("MaximumTasks")
        @JsonProperty("maximumTasks")
        private Integer maximumTasks;

        @Schema(description = "事件推送失败时的重试策略。")
        @JsonAlias("RetryStrategy")
        @JsonProperty("retryStrategy")
        private RunOptionsRetryStrategy retryStrategy;

        @Schema(description = "异常容忍策略：NONE（不容忍异常）、ALL（容忍所有异常）。")
        @JsonAlias("ErrorsTolerance")
        @JsonProperty("errorsTolerance")
        private String errorsTolerance;

        @Schema(description = "是否启用死信队列。默认不启用死信队列，超过重试策略后的消息将被丢弃。")
        @JsonAlias("DeadLetterQueue")
        @JsonProperty("deadLetterQueue")
        private RunOptionsDeadLetterQueue deadLetterQueue;

        @Schema(description = "攒批窗口。")
        @JsonAlias("BatchWindow")
        @JsonProperty("batchWindow")
        private RunOptionsBatchWindow batchWindow;

        @Schema(description = "业务选项。")
        @JsonAlias("BusinessOption")
        @JsonProperty("businessOption")
        private RunOptionsBusinessOption businessOption;

        @Schema(description = "限流值。")
        @JsonAlias("Throttling")
        @JsonProperty("throttling")
        private Integer throttling;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class DetailedStatus {
        @Schema(description = "每秒处理事务数。")
        @JsonAlias("TPS")
        @JsonProperty("tPS")
        private Double tPS;

        @Schema(description = "延迟时间。")
        @JsonAlias("DelayTime")
        @JsonProperty("delayTime")
        private Long delayTime;

        @Schema(description = "差异偏移。")
        @JsonAlias("DiffOffset")
        @JsonProperty("diffOffset")
        private Long diffOffset;

        @Schema(description = "扩展属性。")
        @JsonAlias("Extensions")
        @JsonProperty("extensions")
        private Map<String, Object> extensions;

    }
}
