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
@Schema(description = "ListAssetsParam")
public class ListAssetsParam {

    @Schema(description = "按原件文件名前缀过滤，最长 255 个字符；省略或空字符串表示不过滤。")
    @Size(max = 255)
    private String fileNamePrefix;

    @Schema(description = "按资产当前处理状态精确过滤；省略时不过滤。已删除资产不在列表中，status 为 DELETED 时返回空列表。", allowableValues = {"UPLOADING", "PENDING", "PROCESSING", "COMPLETED", "FAILED", "DELETING", "DELETED"})
    private String status;

    @Schema(description = "单页最多返回的资产数，最大 100；省略或传 0 时采用默认值 20。")
    @Min(0L)
    @Max(100L)
    private Integer maxResults;

    @Schema(description = "上一次响应返回的不透明 nextToken；基于上传时间和 assetId 的复合游标，绑定资源作用域及筛选条件。首次不传，更换资源或筛选条件从第一页开始，不得解析或修改；不兼容或跨范围 token 返回 InvalidParameter，应清空后重新查询。覆盖上传会移动排序位置，分页不保证跨页快照。")
    private String nextToken;


}
