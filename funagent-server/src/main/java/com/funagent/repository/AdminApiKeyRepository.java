package com.funagent.repository;

import com.funagent.entity.AdminApiKey;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminApiKeyRepository extends JpaRepository<AdminApiKey, String> {

    List<AdminApiKey> findByAdminIdOrderByCreateAtDesc(String adminId);

    Optional<AdminApiKey> findByApiKey(String apiKey);

    Optional<AdminApiKey> findByIdAndAdminId(String id, String adminId);

    long countByAdminId(String adminId);
}
