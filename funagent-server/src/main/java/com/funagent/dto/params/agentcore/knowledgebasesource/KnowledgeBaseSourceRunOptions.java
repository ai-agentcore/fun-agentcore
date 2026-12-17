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
@Schema(description = "KnowledgeBaseSourceRunOptions")
public class KnowledgeBaseSourceRunOptions {

    @Schema(description = "并发数。")
    @JsonAlias("MaximumTasks")
    @JsonProperty("maximumTasks")
    private Long maximumTasks;

    @Schema(description = "异常容忍策略：\n- NONE：不容忍异常。\n- ALL：容忍所有异常。")
    @JsonAlias("ErrorsTolerance")
    @JsonProperty("errorsTolerance")
    private String errorsTolerance;

    @Schema(description = "事件推送失败时的重试策略。")
    @JsonAlias("RetryStrategy")
    @JsonProperty("retryStrategy")
    @Valid
    private RetryStrategy retryStrategy;

    @Schema(description = "是否启用死信队列。默认不启用死信队列，超过重试策略后的消息将被丢弃。")
    @JsonAlias("DeadLetterQueue")
    @JsonProperty("deadLetterQueue")
    @Valid
    private DeadLetterQueue deadLetterQueue;

    @Schema(description = "攒批窗口。")
    @JsonAlias("BatchWindow")
    @JsonProperty("batchWindow")
    @Valid
    private BatchWindow batchWindow;

    @Schema(description = "业务选项。")
    @JsonAlias("BusinessOption")
    @JsonProperty("businessOption")
    @Valid
    private BusinessOption businessOption;

    @Schema(description = "限流值。")
    @JsonAlias("Throttling")
    @JsonProperty("throttling")
    private Integer throttling;


    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class RetryStrategy {
        @Schema(description = "重试策略：\n- BACKOFF_RETRY：退避重试。\n- EXPONENTIAL_DECAY_RETRY：指数衰减重试。")
        @JsonAlias("PushRetryStrategy")
        @JsonProperty("pushRetryStrategy")
        private String pushRetryStrategy;

        @Schema(description = "最大重试时间。")
        @JsonAlias("MaximumEventAgeInSeconds")
        @JsonProperty("maximumEventAgeInSeconds")
        private Long maximumEventAgeInSeconds;

        @Schema(description = "最大重试次数。")
        @JsonAlias("MaximumRetryAttempts")
        @JsonProperty("maximumRetryAttempts")
        private Long maximumRetryAttempts;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class DeadLetterQueue {
        @Schema(description = "死信队列ARN。")
        @JsonAlias("Arn")
        @JsonProperty("arn")
        private String arn;

        @Schema(description = "网络配置。\n默认值Default，VPC网络是PublicNetwork。")
        @JsonAlias("Network")
        @JsonProperty("network")
        private String network;

        @Schema(description = "VPC的ID。")
        @JsonAlias("VpcId")
        @JsonProperty("vpcId")
        private String vpcId;

        @Schema(description = "Kafka源的交换机ID列表")
        @JsonAlias("VSwitchIds")
        @JsonProperty("vSwitchIds")
        private String vSwitchIds;

        @Schema(description = "安全组ID。")
        @JsonAlias("SecurityGroupId")
        @JsonProperty("securityGroupId")
        private String securityGroupId;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class BatchWindow {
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
    public static class BusinessOption {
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
}
