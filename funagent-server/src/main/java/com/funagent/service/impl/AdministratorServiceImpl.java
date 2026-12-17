package com.funagent.service.impl;

import java.time.LocalDateTime;
import com.funagent.core.constant.Resources;
import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import com.funagent.core.security.ContextHolder;
import com.funagent.core.utils.IdGenerator;
import com.funagent.core.utils.PasswordHasher;
import com.funagent.core.utils.TokenUtil;
import com.funagent.dto.result.admin.AdminResult;
import com.funagent.dto.result.common.AuthResult;
import com.funagent.entity.Administrator;
import com.funagent.repository.AdministratorRepository;
import com.funagent.service.AdministratorService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
@Transactional
public class AdministratorServiceImpl implements AdministratorService {

    private final AdministratorRepository administratorRepository;
    private final ContextHolder contextHolder;

    @Override
    public AuthResult login(String username, String password) {
        Administrator admin =
                administratorRepository
                        .findByUsername(username)
                        .orElseThrow(
                                () ->
                                        new BusinessException(
                                                ErrorCode.NOT_FOUND,
                                                Resources.ADMINISTRATOR,
                                                username));

        if (!PasswordHasher.verify(password, admin.getPasswordHash())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Invalid username or password");
        }

        admin.setLastLoginTime(LocalDateTime.now());
        administratorRepository.save(admin);

        String token = TokenUtil.generateAdminToken(admin.getAdminId());
        return AuthResult.of(token, TokenUtil.getTokenExpiresIn());
    }

    @Override
    public boolean needInit() {
        return administratorRepository.count() == 0;
    }

    @Override
    public AdminResult initAdmin(String username, String password) {
        Administrator         admin =
                Administrator.builder()
                        .adminId(IdGenerator.genAdministratorId())
                        .username(username)
                        .passwordHash(PasswordHasher.hash(password))
                        .build();
        administratorRepository.save(admin);
        AdminResult result = new AdminResult().convertFrom(admin);
        result.setPassword("********");
        return result;
    }

    @Override
    public void syncAdminFromInitConfig(String username, String password) {
        long count = administratorRepository.count();
        if (count == 0) {
            initAdmin(username, password);
            return;
        }
        Administrator target =
                administratorRepository
                        .findFirstByOrderByCreateAtAsc()
                        .orElseThrow(
                                () ->
                                        new IllegalStateException(
                                                "Administrator count > 0 but no row ordered by createAt"));
        administratorRepository
                .findByUsername(username)
                .filter(other -> !other.getId().equals(target.getId()))
                .ifPresent(
                        other -> {
                            other.setUsername("legacy-" + other.getId());
                            administratorRepository.save(other);
                        });
        target.setUsername(username);
        target.setPasswordHash(PasswordHasher.hash(password));
        administratorRepository.save(target);
    }

    @Override
    public AdminResult getAdministrator() {
        Administrator administrator = findAdministrator(contextHolder.getUser());
        AdminResult result = new AdminResult().convertFrom(administrator);
        result.setPassword("********");
        return result;
    }

    @Override
    @Transactional
    public void resetPassword(String oldPassword, String newPassword) {
        if (!StringUtils.hasText(newPassword)) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "新密码不能为空");
        }
        Administrator admin = findAdministrator(contextHolder.getUser());
        admin.setPasswordHash(PasswordHasher.hash(newPassword));
        administratorRepository.save(admin);
    }

    private Administrator findAdministrator(String adminId) {
        return administratorRepository
                .findByAdminId(adminId)
                .orElseThrow(
                        () ->
                                new BusinessException(
                                        ErrorCode.NOT_FOUND, Resources.ADMINISTRATOR, adminId));
    }
}
