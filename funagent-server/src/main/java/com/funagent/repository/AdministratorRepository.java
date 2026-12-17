package com.funagent.repository;

import com.funagent.entity.Administrator;
import java.util.Optional;

public interface AdministratorRepository extends BaseRepository<Administrator, String> {

    Optional<Administrator> findByAdminId(String adminId);

    Optional<Administrator> findByUsername(String username);

    Optional<Administrator> findFirstByOrderByCreateAtAsc();

    Optional<Administrator> findFirstByOrderByCreateAtDesc();
}
