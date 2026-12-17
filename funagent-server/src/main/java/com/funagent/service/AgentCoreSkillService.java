package com.funagent.service;

import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import com.funagent.dto.params.agentcore.skill.CreateSkillDraftParam;
import com.funagent.dto.params.agentcore.skill.PrecheckSkillUploadViaOssParam;
import com.funagent.dto.params.agentcore.skill.UploadSkillViaOssParam;
import com.funagent.dto.result.agentcore.skill.SkillResult;
import com.funagent.dto.result.agentcore.skill.SkillUploadPrecheckResult;
import com.funagent.mapper.agentcore.AgentCoreDtoMapper;
import com.funagent.support.enums.AgentCoreResourceType;
import java.util.List;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/** Skill mutations with the same workspace, resource-grant and creation-quota rules as other resources. */
@Service
@RequiredArgsConstructor
public class AgentCoreSkillService {

    private final AgentCoreApiService api;
    private final AgentCoreAccessControlService access;

    public String createDraft(String workspaceId, CreateSkillDraftParam body) {
        access.assertCurrentUserWorkspaceAccess(workspaceId);
        String skillName = requireText(body.getSkillName(), "skillName");
        return writeSkill(workspaceId, skillName, () -> {
            var request = AgentCoreDtoMapper.toSdk(body);
            request.getBody().setSkillName(skillName);
            return AgentCoreDtoMapper.result(api.createSkillDraft(workspaceId, request), String.class);
        });
    }

    public List<SkillUploadPrecheckResult> precheckUpload(
            String workspaceId, PrecheckSkillUploadViaOssParam body) {
        access.assertCurrentUserWorkspaceAccess(workspaceId);
        requireText(body.getOssObjectName(), "ossObjectName");
        return AgentCoreDtoMapper.resultList(
                api.precheckSkillUploadViaOss(workspaceId, AgentCoreDtoMapper.toSdk(body)),
                SkillUploadPrecheckResult.class);
    }

    public String upload(String workspaceId, UploadSkillViaOssParam body) {
        // The Skill name comes from the archive, not from a caller-supplied grant identifier.
        var precheck = new PrecheckSkillUploadViaOssParam();
        precheck.setOssObjectName(body.getOssObjectName());
        List<SkillUploadPrecheckResult> items = precheckUpload(workspaceId, precheck);
        if (items.size() != 1) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "请上传仅包含一个 Skill 的代码包");
        }
        String skillName = requireText(items.get(0).getSkillName(), "代码包中的 skillName");
        return writeSkill(workspaceId, skillName, () -> AgentCoreDtoMapper.result(
                api.uploadSkillViaOss(workspaceId, AgentCoreDtoMapper.toSdk(body)), String.class));
    }

    public void deleteSkill(String workspaceId, String skillName) {
        access.assertCurrentUserResourceAccess(workspaceId, AgentCoreResourceType.SKILL, skillName);
        api.deleteSkill(workspaceId, skillName);
        access.removeResource(workspaceId, AgentCoreResourceType.SKILL, skillName);
    }

    public void deleteDraft(String workspaceId, String skillName) {
        access.assertCurrentUserResourceAccess(workspaceId, AgentCoreResourceType.SKILL, skillName);
        api.deleteSkillDraft(workspaceId, skillName);
        // Deleting a draft must not release a published Skill's quota or authorization.
        if (!skillExists(workspaceId, skillName)) {
            access.removeResource(workspaceId, AgentCoreResourceType.SKILL, skillName);
        }
    }

    private String writeSkill(String workspaceId, String skillName, Supplier<String> writer) {
        boolean existing = skillExists(workspaceId, skillName);
        if (existing) {
            access.assertCurrentUserResourceAccess(workspaceId, AgentCoreResourceType.SKILL, skillName);
        } else {
            access.assertCurrentUserCreateQuota(workspaceId, AgentCoreResourceType.SKILL);
        }
        String result = writer.get();
        if (!existing) {
            access.recordCurrentUserCreatedResource(workspaceId, AgentCoreResourceType.SKILL, skillName, skillName);
        }
        return result;
    }

    private boolean skillExists(String workspaceId, String skillName) {
        try {
            return AgentCoreDtoMapper.result(api.getSkillDetail(workspaceId, skillName), SkillResult.class) != null;
        } catch (BusinessException exception) {
            if (ErrorCode.NOT_FOUND.name().equals(exception.getCode())) return false;
            throw exception;
        }
    }

    private static String requireText(String value, String field) {
        if (!StringUtils.hasText(value)) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, field + " 不能为空");
        }
        return value.trim();
    }
}
