package com.funagent.service;

import com.funagent.dto.params.authconfig.UpdateAllowRegistrationParam;
import com.funagent.dto.params.authconfig.UpdateSsoConfigParam;
import com.funagent.dto.params.authconfig.UpdateDingtalkConfigParam;
import com.funagent.dto.params.authconfig.UpdateFeishuConfigParam;
import com.funagent.dto.params.authconfig.UpdateWecomConfigParam;
import com.funagent.dto.result.authconfig.AllowRegistrationResult;
import com.funagent.dto.result.authconfig.AuthConfigResult;
import com.funagent.dto.result.authconfig.SsoConfigResult;
import com.funagent.dto.result.authconfig.DingtalkConfigResult;
import com.funagent.dto.result.authconfig.FeishuConfigResult;
import com.funagent.dto.result.authconfig.WecomConfigResult;
import com.funagent.dto.result.authconfig.WecomTrustedDomainUploadResult;
import org.springframework.web.multipart.MultipartFile;

public interface AuthConfigService {

    AuthConfigResult getAuthConfig();

    AllowRegistrationResult getAllowUserRegistration();

    AllowRegistrationResult updateAllowUserRegistration(UpdateAllowRegistrationParam param);

    SsoConfigResult getSsoConfig();

    SsoConfigResult updateSsoConfig(UpdateSsoConfigParam param);

    WecomConfigResult getWecomConfig();

    WecomConfigResult updateWecomConfig(UpdateWecomConfigParam param);

    WecomTrustedDomainUploadResult uploadWecomTrustedDomainVerificationFile(MultipartFile file);

    FeishuConfigResult getFeishuConfig();

    FeishuConfigResult updateFeishuConfig(UpdateFeishuConfigParam param);

    DingtalkConfigResult getDingtalkConfig();

    DingtalkConfigResult updateDingtalkConfig(UpdateDingtalkConfigParam param);
}
