package com.funagent.repository;

import com.funagent.entity.KeyCredential;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface KeyCredentialRepository extends JpaRepository<KeyCredential, String> {

    Optional<KeyCredential> findFirstByOrderByIdAsc();
}
