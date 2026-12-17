package com.funagent.repository;

import com.funagent.entity.SystemResourceQuotaDefault;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SystemResourceQuotaDefaultRepository
        extends JpaRepository<SystemResourceQuotaDefault, String> {

    List<SystemResourceQuotaDefault> findAllByOrderByResourceTypeAsc();

    Optional<SystemResourceQuotaDefault> findByResourceType(String resourceType);
}
