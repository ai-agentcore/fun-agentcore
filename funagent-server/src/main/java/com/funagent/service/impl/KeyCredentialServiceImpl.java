package com.funagent.service.impl;

import com.funagent.core.util.Aes256Util;
import com.funagent.dto.KeyCredentialDto;
import com.funagent.dto.params.adminsettings.UpdateCredentialsParam;
import com.funagent.entity.KeyCredential;
import com.funagent.repository.KeyCredentialRepository;
import com.funagent.service.KeyCredentialService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class KeyCredentialServiceImpl implements KeyCredentialService {

    private final KeyCredentialRepository keyCredentialRepository;
    private final Aes256Util aes256Util;

    @Override
    @Transactional
    public void saveEncrypted(UpdateCredentialsParam param) {
        String encryptedAccessKey = aes256Util.encrypt(param.getAccessKey());
        String encryptedSecretKey = aes256Util.encrypt(param.getAccessSecret());
        String stsToken = StringUtils.hasText(param.getStsToken()) ? param.getStsToken() : null;
        KeyCredential entity = keyCredentialRepository.findFirstByOrderByIdAsc().orElse(null);
        if (entity == null) {
            entity = KeyCredential.builder()
                    .accessKey(encryptedAccessKey)
                    .secretKey(encryptedSecretKey)
                    .stsToken(stsToken)
                    .build();
        } else {
            entity.setAccessKey(encryptedAccessKey);
            entity.setSecretKey(encryptedSecretKey);
            entity.setStsToken(stsToken);
        }
        keyCredentialRepository.save(entity);
    }

    @Override
    public KeyCredentialDto getDecrypted() {
        return keyCredentialRepository.findFirstByOrderByIdAsc()
                .map(e -> KeyCredentialDto.builder()
                        .accessKey(aes256Util.decrypt(e.getAccessKey()))
                        .accessSecret(aes256Util.decrypt(e.getSecretKey()))
                        .stsToken(e.getStsToken())
                        .build())
                .orElse(null);
    }
}
