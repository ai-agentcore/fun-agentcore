package com.funagent.repository;

import com.funagent.entity.AuthConfig;
import java.util.Optional;

public interface AuthConfigRepository extends BaseRepository<AuthConfig, String> {

    Optional<AuthConfig> findFirstByOrderByIdAsc();

    Optional<AuthConfig> findFirstBySsoProtocolTypeOrderByIdAsc(String ssoProtocolType);
}