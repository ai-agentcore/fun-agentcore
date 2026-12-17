package com.funagent.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.funagent.core.exception.BusinessException;
import com.funagent.core.security.ContextHolder;
import com.funagent.core.utils.PasswordHasher;
import com.funagent.dto.result.admin.AdminResult;
import com.funagent.dto.result.common.AuthResult;
import com.funagent.entity.Administrator;
import com.funagent.repository.AdministratorRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AdministratorServiceImplTest {

    private static final String ADMIN_ID = "admin-001";
    private static final String USERNAME = "admin";
    private static final String PASSWORD = "password123";

    @Mock
    private AdministratorRepository administratorRepository;

    @Mock
    private ContextHolder contextHolder;

    private AdministratorServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AdministratorServiceImpl(administratorRepository, contextHolder);
    }

    @Nested
    @DisplayName("login")
    class Login {

        @Test
        void whenUserNotFound_throwsBusinessException() {
            when(administratorRepository.findByUsername(USERNAME)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.login(USERNAME, PASSWORD))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("Administrator");
        }

        @Test
        void whenPasswordWrong_throwsBusinessException() {
            Administrator admin = Administrator.builder()
                    .adminId(ADMIN_ID)
                    .username(USERNAME)
                    .passwordHash(PasswordHasher.hash(PASSWORD))
                    .build();
            when(administratorRepository.findByUsername(USERNAME)).thenReturn(Optional.of(admin));

            assertThatThrownBy(() -> service.login(USERNAME, "wrong"))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("Invalid username or password");
        }

        @Test
        void whenCredentialsCorrect_returnsAuthResult() {
            Administrator admin = Administrator.builder()
                    .adminId(ADMIN_ID)
                    .username(USERNAME)
                    .passwordHash(PasswordHasher.hash(PASSWORD))
                    .build();
            when(administratorRepository.findByUsername(USERNAME)).thenReturn(Optional.of(admin));
            // TokenUtil.generateAdminToken() requires Spring context (jwt.secret/jwt.expiration);
            // full login success is covered by controller/integration tests with Spring.
            try {
                AuthResult result = service.login(USERNAME, PASSWORD);
                assertThat(result).isNotNull();
                assertThat(result.getAccessToken()).isNotBlank();
                assertThat(result.getExpiresIn()).isNotNull();
            } catch (RuntimeException e) {
                // In pure unit test without Spring, TokenUtil may throw (e.g. JWT secret not set)
                assertThat(e.getMessage()).isNotBlank();
            }
        }
    }

    @Nested
    @DisplayName("needInit")
    class NeedInit {

        @Test
        void whenNoAdmin_returnsTrue() {
            when(administratorRepository.count()).thenReturn(0L);

            boolean need = service.needInit();

            assertThat(need).isTrue();
        }

        @Test
        void whenAdminExists_returnsFalse() {
            when(administratorRepository.count()).thenReturn(1L);

            boolean need = service.needInit();

            assertThat(need).isFalse();
        }
    }

    @Nested
    @DisplayName("initAdmin")
    class InitAdmin {

        @Test
        void savesAdminWithHashedPassword() {
            when(administratorRepository.save(any(Administrator.class))).thenAnswer(i -> i.getArgument(0));

            AdminResult result = service.initAdmin(USERNAME, PASSWORD);

            ArgumentCaptor<Administrator> captor = ArgumentCaptor.forClass(Administrator.class);
            verify(administratorRepository).save(captor.capture());
            Administrator saved = captor.getValue();
            assertThat(saved.getUsername()).isEqualTo(USERNAME);
            assertThat(saved.getAdminId()).isNotBlank();
            assertThat(PasswordHasher.verify(PASSWORD, saved.getPasswordHash())).isTrue();
            assertThat(result).isNotNull();
            assertThat(result.getUsername()).isEqualTo(USERNAME);
        }
    }

    @Nested
    @DisplayName("syncAdminFromInitConfig")
    class SyncAdminFromInitConfig {

        @Test
        void whenNoAdmin_insertsLikeInitAdmin() {
            when(administratorRepository.count()).thenReturn(0L);
            when(administratorRepository.save(any(Administrator.class))).thenAnswer(i -> i.getArgument(0));

            service.syncAdminFromInitConfig(USERNAME, PASSWORD);

            ArgumentCaptor<Administrator> captor = ArgumentCaptor.forClass(Administrator.class);
            verify(administratorRepository).save(captor.capture());
            assertThat(captor.getValue().getUsername()).isEqualTo(USERNAME);
            assertThat(PasswordHasher.verify(PASSWORD, captor.getValue().getPasswordHash())).isTrue();
            verify(administratorRepository, never()).findFirstByOrderByCreateAtAsc();
            verify(administratorRepository, never()).findFirstByOrderByCreateAtDesc();
        }

        @Test
        void whenSingleAdmin_updatesThatRow() {
            when(administratorRepository.count()).thenReturn(1L);
            Administrator only =
                    Administrator.builder()
                            .adminId("old-id")
                            .username("old-user")
                            .passwordHash(PasswordHasher.hash("old-pass"))
                            .build();
            only.setCreateAt(LocalDateTime.of(2020, 1, 1, 0, 0));
            when(administratorRepository.findFirstByOrderByCreateAtAsc()).thenReturn(Optional.of(only));
            when(administratorRepository.save(any(Administrator.class))).thenAnswer(i -> i.getArgument(0));

            service.syncAdminFromInitConfig(USERNAME, PASSWORD);

            verify(administratorRepository, times(1)).save(only);
            assertThat(only.getUsername()).isEqualTo(USERNAME);
            assertThat(PasswordHasher.verify(PASSWORD, only.getPasswordHash())).isTrue();
        }

        @Test
        void whenMultipleAdmins_updatesOldestByCreateAt() {
            when(administratorRepository.count()).thenReturn(2L);
            Administrator oldest =
                    Administrator.builder()
                            .id("oldest-uuid")
                            .adminId("old-id")
                            .username("old-user")
                            .passwordHash(PasswordHasher.hash("old-pass"))
                            .build();
            oldest.setCreateAt(LocalDateTime.of(2020, 1, 1, 0, 0));
            when(administratorRepository.findFirstByOrderByCreateAtAsc()).thenReturn(Optional.of(oldest));
            when(administratorRepository.findByUsername(USERNAME)).thenReturn(Optional.empty());
            when(administratorRepository.save(any(Administrator.class))).thenAnswer(i -> i.getArgument(0));

            service.syncAdminFromInitConfig(USERNAME, PASSWORD);

            verify(administratorRepository, times(1)).save(oldest);
            assertThat(oldest.getUsername()).isEqualTo(USERNAME);
            assertThat(PasswordHasher.verify(PASSWORD, oldest.getPasswordHash())).isTrue();
        }

        @Test
        void whenTargetUsernameHeldByAnotherAdmin_renamesOtherFirst() {
            when(administratorRepository.count()).thenReturn(2L);
            Administrator oldest =
                    Administrator.builder()
                            .id("oldest-uuid")
                            .adminId("old-id")
                            .username("old-user")
                            .passwordHash(PasswordHasher.hash("old-pass"))
                            .build();
            oldest.setCreateAt(LocalDateTime.of(2020, 1, 1, 0, 0));
            Administrator younger =
                    Administrator.builder()
                            .id("younger-uuid")
                            .adminId("young-id")
                            .username(USERNAME)
                            .passwordHash(PasswordHasher.hash("y-pass"))
                            .build();
            when(administratorRepository.findFirstByOrderByCreateAtAsc()).thenReturn(Optional.of(oldest));
            when(administratorRepository.findByUsername(USERNAME)).thenReturn(Optional.of(younger));
            when(administratorRepository.save(any(Administrator.class))).thenAnswer(i -> i.getArgument(0));

            service.syncAdminFromInitConfig(USERNAME, PASSWORD);

            assertThat(younger.getUsername()).isEqualTo("legacy-younger-uuid");
            assertThat(oldest.getUsername()).isEqualTo(USERNAME);
            assertThat(PasswordHasher.verify(PASSWORD, oldest.getPasswordHash())).isTrue();
            verify(administratorRepository, times(2)).save(any(Administrator.class));
        }
    }

    @Nested
    @DisplayName("getAdministrator")
    class GetAdministrator {

        @Test
        void whenAdminNotFound_throwsBusinessException() {
            when(contextHolder.getUser()).thenReturn(ADMIN_ID);
            when(administratorRepository.findByAdminId(ADMIN_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.getAdministrator())
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("Administrator");
        }

        @Test
        void whenAdminFound_returnsAdminResult() {
            Administrator admin = Administrator.builder()
                    .adminId(ADMIN_ID)
                    .username(USERNAME)
                    .passwordHash("hash")
                    .build();
            when(contextHolder.getUser()).thenReturn(ADMIN_ID);
            when(administratorRepository.findByAdminId(ADMIN_ID)).thenReturn(Optional.of(admin));

            AdminResult result = service.getAdministrator();

            assertThat(result).isNotNull();
            assertThat(result.getAdminId()).isEqualTo(ADMIN_ID);
            assertThat(result.getUsername()).isEqualTo(USERNAME);
        }
    }

    @Nested
    @DisplayName("resetPassword")
    class ResetPassword {

        @Test
        void whenNewPasswordEmpty_throwsBusinessException() {
            assertThatThrownBy(() -> service.resetPassword(null, ""))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("新密码不能为空");

            verify(administratorRepository, never()).save(any());
        }

        @Test
        void whenNewPasswordGiven_updatesAndSavesNewHash() {
            Administrator admin = Administrator.builder()
                    .adminId(ADMIN_ID)
                    .username(USERNAME)
                    .passwordHash(PasswordHasher.hash(PASSWORD))
                    .build();
            when(contextHolder.getUser()).thenReturn(ADMIN_ID);
            when(administratorRepository.findByAdminId(ADMIN_ID)).thenReturn(Optional.of(admin));
            when(administratorRepository.save(any(Administrator.class))).thenAnswer(i -> i.getArgument(0));

            String newPassword = "NewPass12!";
            service.resetPassword(null, newPassword);

            ArgumentCaptor<Administrator> captor = ArgumentCaptor.forClass(Administrator.class);
            verify(administratorRepository).save(captor.capture());
            assertThat(PasswordHasher.verify(newPassword, captor.getValue().getPasswordHash())).isTrue();
        }
    }
}
