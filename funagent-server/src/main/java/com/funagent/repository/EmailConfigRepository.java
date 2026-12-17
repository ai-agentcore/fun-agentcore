package com.funagent.repository;

import com.funagent.entity.EmailConfig;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmailConfigRepository extends JpaRepository<EmailConfig, String> {

    Optional<EmailConfig> findFirstByOrderByIdAsc();
}
