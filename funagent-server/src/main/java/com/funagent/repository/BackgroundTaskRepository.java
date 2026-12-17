package com.funagent.repository;

import com.funagent.entity.BackgroundTask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface BackgroundTaskRepository
        extends JpaRepository<BackgroundTask, String>, JpaSpecificationExecutor<BackgroundTask> {}
