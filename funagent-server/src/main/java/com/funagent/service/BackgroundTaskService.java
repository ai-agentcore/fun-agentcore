package com.funagent.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.funagent.dto.result.task.BackgroundTaskItemResult;
import com.funagent.dto.result.task.CsvImportTaskResultPayload;
import com.funagent.entity.BackgroundTask;
import com.funagent.repository.BackgroundTaskRepository;
import com.funagent.task.BackgroundTaskConstants;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import javax.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class BackgroundTaskService {

    private static final DateTimeFormatter ISO_FMT = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    private final BackgroundTaskRepository backgroundTaskRepository;
    private final ObjectMapper objectMapper;

    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public String createPendingCsvImport(String normalizedCsvPayload) {
        String id = UUID.randomUUID().toString();
        LocalDateTime now = LocalDateTime.now();
        BackgroundTask t = BackgroundTask.builder()
                .id(id)
                .taskType(BackgroundTaskConstants.TYPE_CSV_USER_IMPORT)
                .status(BackgroundTaskConstants.STATUS_PENDING)
                .phase(BackgroundTaskConstants.PHASE_QUEUED)
                .progress(0)
                .message("排队中")
                .payloadText(normalizedCsvPayload)
                .createdAt(now)
                .updatedAt(now)
                .build();
        backgroundTaskRepository.save(t);
        return id;
    }

    @Transactional(readOnly = true)
    public Optional<BackgroundTask> findById(String id) {
        return backgroundTaskRepository.findById(id);
    }

    @Transactional
    public void mergeUpdate(String id, Consumer<BackgroundTask> updater) {
        BackgroundTask t = backgroundTaskRepository
                .findById(id)
                .orElseThrow(() -> new IllegalStateException("background_task not found: " + id));
        updater.accept(t);
        t.setUpdatedAt(LocalDateTime.now());
        backgroundTaskRepository.save(t);
    }

    @Transactional(readOnly = true)
    public Page<BackgroundTask> list(
            String taskType, String status, String phase, Integer progress, Pageable pageable) {
        Specification<BackgroundTask> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (taskType != null && !taskType.isEmpty()) {
                ps.add(cb.equal(root.get("taskType"), taskType));
            }
            if (status != null && !status.isEmpty()) {
                ps.add(cb.equal(root.get("status"), status));
            }
            if (phase != null && !phase.isEmpty()) {
                ps.add(cb.equal(root.get("phase"), phase));
            }
            if (progress != null) {
                ps.add(cb.equal(root.get("progress"), progress));
            }
            return ps.isEmpty() ? cb.conjunction() : cb.and(ps.toArray(new Predicate[0]));
        };
        return backgroundTaskRepository.findAll(spec, pageable);
    }

    @Transactional(readOnly = true)
    public BackgroundTaskItemResult toItemResult(BackgroundTask t) {
        BackgroundTaskItemResult.BackgroundTaskItemResultBuilder b = BackgroundTaskItemResult.builder()
                .taskId(t.getId())
                .type(t.getTaskType())
                .status(t.getStatus())
                .phase(t.getPhase())
                .progress(t.getProgress() != null ? t.getProgress() : 0)
                .message(t.getMessage())
                .updatedAt(t.getUpdatedAt() != null ? ISO_FMT.format(t.getUpdatedAt()) : null)
                .createdAt(t.getCreatedAt() != null ? ISO_FMT.format(t.getCreatedAt()) : null);
        if (t.getResultJson() != null && !t.getResultJson().isEmpty()) {
            try {
                CsvImportTaskResultPayload payload =
                        objectMapper.readValue(t.getResultJson(), CsvImportTaskResultPayload.class);
                b.totalRows(payload.getTotalRows())
                        .successCount(payload.getSuccessCount())
                        .failedUsers(payload.getFailedUsers());
            } catch (JsonProcessingException e) {
                log.warn("Failed to parse result_json for task {}", t.getId(), e);
            }
        }
        return b.build();
    }

    public String writeResultJson(CsvImportTaskResultPayload payload) {
        return writeAsJson(payload);
    }

    private String writeAsJson(Object payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("serialize payload", e);
        }
    }
}
