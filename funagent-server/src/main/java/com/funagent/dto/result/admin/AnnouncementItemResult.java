package com.funagent.dto.result.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "公告项")
public class AnnouncementItemResult {

    @Schema(description = "公告标题")
    private String title;

    @Schema(description = "公告内容")
    private String message;

    @Schema(description = "发布时间")
    private String publishTime;
}
