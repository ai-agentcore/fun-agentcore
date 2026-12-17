package com.funagent.service.impl;

import com.funagent.entity.WebProperties;
import com.funagent.repository.WebPropertiesRepository;
import com.funagent.service.AgentCoreExecutionRoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class AgentCoreExecutionRoleServiceImpl implements AgentCoreExecutionRoleService {

    private static final String WEB_PROP_ALIYUN_UID = "ALIYUN_UID";
    private static final String DEFAULT_CUSTOM_AGENT_ROLE_NAME =
            "aliyunagentcoredefaultrole";

    private final WebPropertiesRepository webPropertiesRepository;

    @Override
    public String resolveDefaultCustomAgentRoleArn() {
        return resolveRoleArn(DEFAULT_CUSTOM_AGENT_ROLE_NAME);
    }

    @Override
    public String resolveDefaultMcpRoleArn() {
        return resolveRoleArn("AliyunAgentCoreMcpServerDefaultRole");
    }

    private String resolveRoleArn(String roleName) {
        String aliyunUid = webPropertiesRepository.findById(WEB_PROP_ALIYUN_UID)
                .map(WebProperties::getProV)
                .filter(StringUtils::hasText)
                .map(String::trim)
                .orElseThrow(() -> new IllegalStateException(
                        "系统尚未配置阿里云账号 UID，无法确定默认执行角色"));
        return "acs:ram::" + aliyunUid + ":role/" + roleName;
    }
}
