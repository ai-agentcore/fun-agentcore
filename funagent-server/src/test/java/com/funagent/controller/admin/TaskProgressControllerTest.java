package com.funagent.controller.admin;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.funagent.config.WebMvcConfig;
import com.funagent.dto.result.task.BackgroundTaskItemResult;
import com.funagent.entity.BackgroundTask;
import com.funagent.service.BackgroundTaskService;
import com.funagent.task.BackgroundTaskConstants;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.servlet.MockMvc;

@ExtendWith(SpringExtension.class)
@WebMvcTest(TaskProgressController.class)
@Import({WebMvcConfig.class, TaskProgressController.class})
@WithMockUser(roles = "ADMIN")
class TaskProgressControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BackgroundTaskService backgroundTaskService;

    @Test
    void listTasks_returnsPage() throws Exception {
        when(backgroundTaskService.list(
                        isNull(), isNull(), isNull(), isNull(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(Collections.emptyList(), PageRequest.of(0, 10), 0));

        mockMvc.perform(get("/api/manage/tasks").param("pageNumber", "1").param("pageSize", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void getTask_whenFound_returns200() throws Exception {
        BackgroundTask t = BackgroundTask.builder()
                .id("tid-1")
                .taskType(BackgroundTaskConstants.TYPE_CSV_USER_IMPORT)
                .status(BackgroundTaskConstants.STATUS_RUNNING)
                .phase(BackgroundTaskConstants.PHASE_PARSING)
                .progress(10)
                .message("x")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        when(backgroundTaskService.findById("tid-1")).thenReturn(Optional.of(t));
        when(backgroundTaskService.toItemResult(t))
                .thenReturn(BackgroundTaskItemResult.builder()
                        .taskId("tid-1")
                        .type(BackgroundTaskConstants.TYPE_CSV_USER_IMPORT)
                        .status(BackgroundTaskConstants.STATUS_RUNNING)
                        .phase(BackgroundTaskConstants.PHASE_PARSING)
                        .progress(10)
                        .message("x")
                        .updatedAt("2020-01-01T00:00:00")
                        .build());

        mockMvc.perform(get("/api/manage/tasks/tid-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.taskId").value("tid-1"));
    }

    @Test
    void getTask_whenMissing_returns404() throws Exception {
        when(backgroundTaskService.findById("missing")).thenReturn(Optional.empty());
        mockMvc.perform(get("/api/manage/tasks/missing")).andExpect(status().isNotFound());
    }
}
