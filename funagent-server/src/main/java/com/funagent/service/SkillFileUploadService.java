package com.funagent.service;

import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import com.funagent.dto.params.agentcore.skill.GetSkillImportFileUrlParam;
import com.funagent.dto.params.agentcore.skill.PrecheckSkillUploadViaOssParam;
import com.funagent.dto.result.agentcore.skill.SkillFileUploadResult;
import com.funagent.dto.result.agentcore.skill.SkillImportFileUrlResult;
import com.funagent.mapper.agentcore.AgentCoreDtoMapper;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class SkillFileUploadService {
    private final AgentCoreApiService api;
    private final AgentCoreSkillService skills;
    private final SignedOssFileUploadService files;

    public SkillFileUploadResult upload(String workspaceId, MultipartFile file) {
        var params = new GetSkillImportFileUrlParam();
        params.setContentType("application/zip");
        var ticket = AgentCoreDtoMapper.result(api.getSkillImportFileUrl(workspaceId,
                AgentCoreDtoMapper.toSdk(params)), SkillImportFileUrlResult.class);
        if (StringUtils.hasText(ticket.getMaxSize())
                && file.getSize() > DataSize.parse(ticket.getMaxSize().toUpperCase(Locale.ROOT)).toBytes()) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "代码包超过大小限制（" + ticket.getMaxSize() + "）");
        }
        files.transfer(ticket.getUploadUrl(), Map.of("Content-Type", ticket.getContentType()), file);
        var precheck = new PrecheckSkillUploadViaOssParam();
        precheck.setOssObjectName(ticket.getOssObjectName());
        return new SkillFileUploadResult(ticket.getOssObjectName(), skills.precheckUpload(workspaceId, precheck));
    }
}
