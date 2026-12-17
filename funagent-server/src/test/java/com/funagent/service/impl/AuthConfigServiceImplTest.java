package com.funagent.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.funagent.core.constant.SsoProtocolType;
import com.funagent.dto.params.authconfig.UpdateAllowRegistrationParam;
import com.funagent.dto.params.authconfig.UpdateSsoConfigParam;
import com.funagent.dto.params.authconfig.UpdateFeishuConfigParam;
import com.funagent.dto.params.authconfig.UpdateWecomConfigParam;
import com.funagent.dto.result.authconfig.AllowRegistrationResult;
import com.funagent.dto.result.authconfig.AuthConfigResult;
import com.funagent.dto.result.authconfig.SsoConfigResult;
import com.funagent.dto.result.authconfig.FeishuConfigResult;
import com.funagent.dto.result.authconfig.WecomConfigResult;
import com.funagent.entity.AuthConfig;
import com.funagent.repository.AuthConfigRepository;
import com.funagent.service.WecomTrustedDomainVerificationService;
import java.util.Optional;
import org.mockito.ArgumentMatchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuthConfigServiceImplTest {

    @Mock
    private AuthConfigRepository authConfigRepository;

    @Mock
    private WecomTrustedDomainVerificationService wecomTrustedDomainVerificationService;

    private AuthConfigServiceImpl service;

    @BeforeEach
    void setUp() {
        org.mockito.Mockito.lenient()
                .when(wecomTrustedDomainVerificationService.getCurrentVerificationFileName())
                .thenReturn(null);
        org.mockito.Mockito.lenient()
                .when(authConfigRepository.findFirstBySsoProtocolTypeOrderByIdAsc(SsoProtocolType.FEISHU_SSO))
                .thenReturn(Optional.empty());
        org.mockito.Mockito.lenient()
                .when(authConfigRepository.findFirstBySsoProtocolTypeOrderByIdAsc(SsoProtocolType.WECOM_SSO))
                .thenReturn(Optional.empty());
        service = new AuthConfigServiceImpl(authConfigRepository, wecomTrustedDomainVerificationService);
    }

    @Test
    void getAuthConfig_whenNoEntity_returnsDefaultResult() {
        when(authConfigRepository.findFirstByOrderByIdAsc()).thenReturn(Optional.empty());

        AuthConfigResult result = service.getAuthConfig();

        assertThat(result).isNotNull();
        assertThat(result.getAllowUserRegistration()).isTrue();
        assertThat(result.getUseSso()).isFalse();
    }

    @Test
    void getAuthConfig_whenEntityExists_returnsMappedResult() {
        AuthConfig entity = AuthConfig.builder()
                .allowUserRegistration(false)
                .useSso(true)
                .build();
        when(authConfigRepository.findFirstByOrderByIdAsc()).thenReturn(Optional.of(entity));

        AuthConfigResult result = service.getAuthConfig();

        assertThat(result).isNotNull();
        assertThat(result.getAllowUserRegistration()).isFalse();
        assertThat(result.getUseSso()).isTrue();
    }

    @Test
    void getAllowUserRegistration_returnsFromAuthConfig() {
        when(authConfigRepository.findFirstByOrderByIdAsc()).thenReturn(Optional.empty());
        AllowRegistrationResult result = service.getAllowUserRegistration();
        assertThat(result).isNotNull();
        assertThat(result.getAllowUserRegistration()).isTrue();
    }

    @Test
    void updateAllowUserRegistration_savesAndReturns() {
        when(authConfigRepository.findFirstByOrderByIdAsc()).thenReturn(Optional.empty());
        when(authConfigRepository.save(org.mockito.ArgumentMatchers.any(AuthConfig.class))).thenAnswer(i -> i.getArgument(0));

        UpdateAllowRegistrationParam param = new UpdateAllowRegistrationParam();
        param.setAllowUserRegistration(false);

        AllowRegistrationResult result = service.updateAllowUserRegistration(param);
        assertThat(result).isNotNull();
        assertThat(result.getAllowUserRegistration()).isFalse();
    }

    @Test
    void getSsoConfig_returnsFromAuthConfig() {
        when(authConfigRepository.findFirstByOrderByIdAsc()).thenReturn(Optional.empty());
        SsoConfigResult result = service.getSsoConfig();
        assertThat(result).isNotNull();
        assertThat(result.getUseSso()).isFalse();
    }

    @Test
    void updateSsoConfig_savesAndReturns() {
        when(authConfigRepository.findFirstByOrderByIdAsc()).thenReturn(Optional.empty());
        when(authConfigRepository.save(org.mockito.ArgumentMatchers.any(AuthConfig.class))).thenAnswer(i -> i.getArgument(0));

        UpdateSsoConfigParam param = new UpdateSsoConfigParam();
        param.setUseSso(true);

        SsoConfigResult result = service.updateSsoConfig(param);
        assertThat(result).isNotNull();
        assertThat(result.getUseSso()).isTrue();
    }

    @Test
    void getWecomConfig_whenNoWecomRow_returnsDisabled() {
        when(authConfigRepository.findFirstBySsoProtocolTypeOrderByIdAsc(SsoProtocolType.WECOM_SSO))
                .thenReturn(Optional.empty());

        WecomConfigResult result = service.getWecomConfig();

        assertThat(result.getWecomEnabled()).isFalse();
    }

    @Test
    void updateWecomConfig_whenNoRow_savesWithWecomSsoProtocol() {
        when(authConfigRepository.findFirstBySsoProtocolTypeOrderByIdAsc(SsoProtocolType.WECOM_SSO))
                .thenReturn(Optional.empty());
        when(authConfigRepository.save(ArgumentMatchers.any(AuthConfig.class)))
                .thenAnswer(i -> i.getArgument(0));

        UpdateWecomConfigParam param = new UpdateWecomConfigParam();
        param.setWecomEnabled(true);
        param.setWecomCorpId("corp-1");
        param.setWecomAgentId("agent-1");
        param.setWecomSecret("secret-1");
        param.setRedirectUri("https://app.example.com/cb");

        WecomConfigResult result = service.updateWecomConfig(param);

        assertThat(result.getWecomEnabled()).isTrue();
        assertThat(result.getWecomCorpId()).isEqualTo("corp-1");
        assertThat(result.getWecomAgentId()).isEqualTo("agent-1");
        assertThat(result.getWecomSecret()).isEqualTo("********");
        assertThat(result.getRedirectUri()).isEqualTo("https://app.example.com/cb");
        org.mockito.Mockito.verify(authConfigRepository)
                .save(
                        ArgumentMatchers.argThat(
                                c -> SsoProtocolType.WECOM_SSO.equals(c.getSsoProtocolType())
                                        && Boolean.TRUE.equals(c.getUseSso())
                                        && "corp-1".equals(c.getCorpId())
                                        && "agent-1".equals(c.getClientId())
                                        && "secret-1".equals(c.getClientSecret())));
    }

    @Test
    void getFeishuConfig_whenNoRow_returnsDisabled() {
        when(authConfigRepository.findFirstBySsoProtocolTypeOrderByIdAsc(SsoProtocolType.FEISHU_SSO))
                .thenReturn(Optional.empty());

        FeishuConfigResult result = service.getFeishuConfig();

        assertThat(result.getFeishuEnabled()).isFalse();
    }

    @Test
    void updateFeishuConfig_whenNoRow_savesWithFeishuSsoProtocol() {
        when(authConfigRepository.findFirstBySsoProtocolTypeOrderByIdAsc(SsoProtocolType.FEISHU_SSO))
                .thenReturn(Optional.empty());
        when(authConfigRepository.save(ArgumentMatchers.any(AuthConfig.class)))
                .thenAnswer(i -> i.getArgument(0));

        UpdateFeishuConfigParam param = new UpdateFeishuConfigParam();
        param.setFeishuEnabled(true);
        param.setFeishuAppId("cli_abc");
        param.setFeishuAppSecret("sec-1");
        param.setRedirectUri("https://app.example.com/user");

        FeishuConfigResult result = service.updateFeishuConfig(param);

        assertThat(result.getFeishuEnabled()).isTrue();
        assertThat(result.getFeishuAppId()).isEqualTo("cli_abc");
        assertThat(result.getFeishuAppSecret()).isEqualTo("********");
        assertThat(result.getRedirectUri()).isEqualTo("https://app.example.com/user");
        org.mockito.Mockito.verify(authConfigRepository)
                .save(
                        ArgumentMatchers.argThat(
                                c -> SsoProtocolType.FEISHU_SSO.equals(c.getSsoProtocolType())
                                        && Boolean.TRUE.equals(c.getUseSso())
                                        && "cli_abc".equals(c.getClientId())
                                        && "sec-1".equals(c.getClientSecret())
                                        && "https://app.example.com/user".equals(c.getRedirectUri())));
    }
}
