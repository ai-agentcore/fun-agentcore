package com.funagent.controller.developer;

import com.funagent.core.annotation.DeveloperAuth;
import com.funagent.core.response.Response;
import com.funagent.dto.params.agentcore.skill.*;
import com.funagent.dto.result.agentcore.skill.SkillPageResult;
import com.funagent.dto.result.agentcore.skill.SkillResult;
import com.funagent.dto.result.agentcore.skill.SkillVersionResult;
import com.funagent.mapper.agentcore.AgentCoreDtoMapper;
import com.funagent.service.AgentCoreAccessControlService;
import com.funagent.service.AgentCoreApiService;
import com.funagent.service.AgentCoreSkillService;
import com.funagent.support.enums.AgentCoreResourceType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import javax.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** Workspace-scoped Skill catalog, drafts and version publication APIs. */
@Tag(name = "AgentCore Skill", description = "AgentCore Skill 资源 API")
@RestController
@RequestMapping("/developer/workspaces/{workspaceId}/skills")
@RequiredArgsConstructor
@DeveloperAuth
public class DeveloperAgentCoreSkillController {

    private final AgentCoreApiService agentCoreApiService;
    private final AgentCoreAccessControlService accessControlService;
    private final AgentCoreSkillService skillService;

    @Operation(operationId = "createSkillDraft", summary = "创建 Skill 或版本草稿",
            description = "请求字段对齐 CreateSkillDraft。新 Skill 消耗创建配额并自动授权；已有 Skill 的新草稿不重复计数。")
    @PostMapping
    public Response<String> createSkillDraft(@PathVariable String workspaceId, @RequestBody @Valid CreateSkillDraftParam body) {
        return Response.ok(skillService.createDraft(workspaceId, body));
    }

    @Operation(operationId = "deleteSkill", summary = "删除 Skill",
            description = "AgentCore 删除成功后清理本地归属、授权和创建配额占用。")
    @DeleteMapping("/{skillName}")
    public void deleteSkill(@PathVariable String workspaceId, @PathVariable String skillName) {
        skillService.deleteSkill(workspaceId, skillName);
    }

    @Operation(operationId = "deleteSkillDraft", summary = "删除 Skill 草稿",
            description = "保留已有正式版本的资源归属和配额；仅当 Skill 已不存在时清理本地记录。")
    @DeleteMapping("/{skillName}/draft")
    public void deleteSkillDraft(@PathVariable String workspaceId, @PathVariable String skillName) {
        skillService.deleteDraft(workspaceId, skillName);
    }

    @Operation(operationId = "submitSkillVersion", summary = "提交 Skill 版本",
            description = "按 AgentCore SubmitSkillVersion 的语义提交指定版本，不创建 FunAgent 审核工单。状态通过详情接口查询。")
    @PostMapping("/{skillName}/versions/{skillVersion}/actions/submit")
    public Response<String> submitSkillVersion(@PathVariable String workspaceId, @PathVariable String skillName,
            @PathVariable String skillVersion, @RequestBody(required = false) @Valid SubmitSkillVersionParam body) {
        assertSkillAccess(workspaceId, skillName);
        return Response.ok(AgentCoreDtoMapper.result(agentCoreApiService.submitSkillVersion(workspaceId, skillName, skillVersion,
                AgentCoreDtoMapper.toSdk(body == null ? new SubmitSkillVersionParam() : body)), String.class));
    }

    @Operation(operationId = "publishSkillVersion", summary = "发布 Skill 版本",
            description = "调用 AgentCore PublishSkillVersion，平台的发布策略、状态和错误保持原样。")
    @PostMapping("/{skillName}/versions/{skillVersion}/actions/publish")
    public void publishSkillVersion(@PathVariable String workspaceId, @PathVariable String skillName,
            @PathVariable String skillVersion, @RequestBody(required = false) @Valid PublishSkillVersionParam body) {
        assertSkillAccess(workspaceId, skillName);
        agentCoreApiService.publishSkillVersion(workspaceId, skillName, skillVersion,
                AgentCoreDtoMapper.toSdk(body == null ? new PublishSkillVersionParam() : body));
    }

    @Operation(operationId = "redraftSkillVersion", summary = "将 Skill 版本重新转为草稿")
    @PostMapping("/{skillName}/versions/{skillVersion}/actions/redraft")
    public void redraftSkillVersion(@PathVariable String workspaceId, @PathVariable String skillName,
            @PathVariable String skillVersion, @RequestBody(required = false) @Valid RedraftSkillVersionParam body) {
        assertSkillAccess(workspaceId, skillName);
        agentCoreApiService.redraftSkillVersion(workspaceId, skillName, skillVersion,
                AgentCoreDtoMapper.toSdk(body == null ? new RedraftSkillVersionParam() : body));
    }

    @Operation(operationId = "listSkills", summary = "查询 Skill")
    @GetMapping
    public SkillPageResult listSkills(
            @PathVariable String workspaceId, @Valid ListSkillsParam request) {
        boolean allAccess = accessControlService.hasCurrentUserAllResourceAccess(workspaceId);
        Set<String> allowedIds = accessControlService.getCurrentUserEffectiveResourceIds(
                workspaceId, AgentCoreResourceType.SKILL);
        SkillPageResult page = AgentCoreDtoMapper.result(
                agentCoreApiService.listSkills(workspaceId, AgentCoreDtoMapper.toSdk(request)),
                SkillPageResult.class);
        List<SkillPageResult.PageItems> items = page.getPageItems() == null
                ? List.of()
                : page.getPageItems().stream()
                        .filter(item -> allAccess || allowedIds.contains(item.getName()))
                        .collect(Collectors.toList());
        page.setPageItems(items);
        if (!allAccess) {
            page.setTotalCount(null);
        }
        return page;
    }

    @Operation(operationId = "getSkill", summary = "查询 Skill 详情")
    @GetMapping("/{skillName}")
    public SkillResult getSkill(
            @PathVariable String workspaceId, @PathVariable String skillName) {
        assertSkillAccess(workspaceId, skillName);
        return AgentCoreDtoMapper.result(
                agentCoreApiService.getSkillDetail(workspaceId, skillName), SkillResult.class);
    }

    @Operation(operationId = "getSkillVersion", summary = "查询 Skill 版本详情")
    @GetMapping("/{skillName}/versions/{skillVersion}")
    public SkillVersionResult getSkillVersion(
            @PathVariable String workspaceId,
            @PathVariable String skillName,
            @PathVariable String skillVersion) {
        assertSkillAccess(workspaceId, skillName);
        return AgentCoreDtoMapper.result(
                agentCoreApiService.getSkillVersionDetail(
                        workspaceId, skillName, skillVersion),
                SkillVersionResult.class);
    }

    private void assertSkillAccess(String workspaceId, String skillName) {
        accessControlService.assertCurrentUserResourceAccess(
                workspaceId, AgentCoreResourceType.SKILL, skillName);
    }
}
