package com.funagent.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.funagent.core.util.Aes256Util;
import com.funagent.dto.params.adminsettings.UpdateCredentialsParam;
import com.funagent.entity.KeyCredential;
import com.funagent.repository.KeyCredentialRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class KeyCredentialServiceImplTest {

    private static final byte[] TEST_KEY_32 = new byte[32];

    @Mock
    private KeyCredentialRepository keyCredentialRepository;

    private Aes256Util aes256Util;
    private KeyCredentialServiceImpl service;

    @BeforeEach
    void setUp() {
        aes256Util = new Aes256Util(TEST_KEY_32);
        service = new KeyCredentialServiceImpl(keyCredentialRepository, aes256Util);
    }

    @Test
    void saveEncrypted_whenNoExisting_savesNewEntity() {
        when(keyCredentialRepository.findFirstByOrderByIdAsc()).thenReturn(Optional.empty());
        when(keyCredentialRepository.save(any(KeyCredential.class))).thenAnswer(i -> i.getArgument(0));

        UpdateCredentialsParam param = new UpdateCredentialsParam();
        param.setAccessKey("ak");
        param.setAccessSecret("sk");

        service.saveEncrypted(param);

        verify(keyCredentialRepository).save(any(KeyCredential.class));
    }

    @Test
    void getDecrypted_whenNoEntity_returnsNull() {
        when(keyCredentialRepository.findFirstByOrderByIdAsc()).thenReturn(Optional.empty());

        assertThat(service.getDecrypted()).isNull();
    }

    @Test
    void getDecrypted_whenEntityExists_returnsDecryptedDto() {
        String encAk = aes256Util.encrypt("ak");
        String encSk = aes256Util.encrypt("sk");
        KeyCredential entity = KeyCredential.builder()
                .accessKey(encAk)
                .secretKey(encSk)
                .stsToken(null)
                .build();
        when(keyCredentialRepository.findFirstByOrderByIdAsc()).thenReturn(Optional.of(entity));

        com.funagent.dto.KeyCredentialDto result = service.getDecrypted();

        assertThat(result).isNotNull();
        assertThat(result.getAccessKey()).isEqualTo("ak");
        assertThat(result.getAccessSecret()).isEqualTo("sk");
        assertThat(result.getStsToken()).isNull();
    }
}
