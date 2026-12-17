package com.funagent.dto.result.task;

import com.funagent.dto.result.usermanager.BatchCreateUserFailureItem;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Serialized into {@code background_task.result_json} when a CSV import job finishes. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CsvImportTaskResultPayload {

    private Integer totalRows;
    private Integer successCount;
    private List<BatchCreateUserFailureItem> failedUsers;
}
