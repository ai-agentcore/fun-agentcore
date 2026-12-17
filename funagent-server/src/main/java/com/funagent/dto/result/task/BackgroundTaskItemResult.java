package com.funagent.dto.result.task;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.funagent.dto.result.usermanager.BatchCreateUserFailureItem;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BackgroundTaskItemResult {

    @JsonProperty("taskId")
    private String taskId;

    private String type;
    private String status;
    private String phase;
    private Integer progress;
    private String message;

    @JsonProperty("updatedAt")
    private String updatedAt;

    @JsonProperty("createdAt")
    private String createdAt;

    private Integer totalRows;
    private Integer successCount;
    private List<BatchCreateUserFailureItem> failedUsers;

}
