package com.funagent.service;

import com.funagent.dto.params.adminsettings.UpdateEmailConfigParam;
import com.funagent.dto.result.adminsettings.EmailConfigResult;

public interface AdminEmailSettingsService {

    EmailConfigResult getEmailConfig();

    EmailConfigResult updateEmailConfig(UpdateEmailConfigParam param);

    void sendTestEmail(String toEmail);
}
