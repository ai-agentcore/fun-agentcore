package com.funagent.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class CsvUserImportJobRunner {

    private final UserManagerService userManagerService;

    @Async
    public void runAsync(String taskId) {
        try {
            userManagerService.runBatchImportJob(taskId);
        } catch (Exception e) {
            log.error("CSV import async job failed taskId={}", taskId, e);
        }
    }
}
