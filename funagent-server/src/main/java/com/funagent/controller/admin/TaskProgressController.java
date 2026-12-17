package com.funagent.controller.admin;

import com.funagent.core.annotation.AdminAuth;
import com.funagent.core.utils.PageableUtils;
import com.funagent.dto.result.common.PageResult;
import com.funagent.dto.result.task.BackgroundTaskItemResult;
import com.funagent.entity.BackgroundTask;
import com.funagent.service.BackgroundTaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@Tag(name = "后台任务", description = "通用异步任务进度查询")
@RestController
@RequestMapping("/manage/tasks")
@RequiredArgsConstructor
@AdminAuth
public class TaskProgressController {

    private final BackgroundTaskService backgroundTaskService;

    @Operation(summary = "任务列表", description = "可选筛选 type、status、phase、progress；分页 pageNumber 从 1 开始")
    @GetMapping
    public PageResult<BackgroundTaskItemResult> listTasks(
            @RequestParam(name = "pageNumber", required = false, defaultValue = "1") Integer pageNumber,
            @RequestParam(name = "pageSize", required = false, defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String phase,
            @RequestParam(required = false) Integer progress) {
        Pageable pageable = PageableUtils.of(pageNumber, pageSize);
        Page<BackgroundTask> page =
                backgroundTaskService.list(type, status, phase, progress, pageable);
        return PageResult.<BackgroundTaskItemResult>builder()
                .content(page.getContent().stream()
                        .map(backgroundTaskService::toItemResult)
                        .collect(Collectors.toList()))
                .number(page.getNumber() + 1)
                .size(page.getSize())
                .totalElements(page.getTotalElements())
                .build();
    }

    @Operation(summary = "单个任务进度")
    @GetMapping("/{taskId}")
    public BackgroundTaskItemResult getTask(@PathVariable String taskId) {
        return backgroundTaskService
                .findById(taskId)
                .map(backgroundTaskService::toItemResult)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "任务不存在"));
    }
}
