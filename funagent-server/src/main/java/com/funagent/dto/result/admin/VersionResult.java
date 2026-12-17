package com.funagent.dto.result.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "版本信息")
public class VersionResult {

    @Schema(description = "当前版本号")
    private String version;

    @Schema(description = "发布日期，格式 yyyy-MM-dd")
    private String releaseDate;

    @Schema(description = "发布时间戳（毫秒）")
    private Long releaseTime;

    @Schema(description = "更新内容列表")
    private List<String> releaseNotes;
}
