package com.funagent.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.aliyun.agentcore20260804.models.*;
import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import com.funagent.dto.params.agentcore.skill.CreateSkillDraftParam;
import com.funagent.dto.params.agentcore.skill.PrecheckSkillUploadViaOssParam;
import com.funagent.dto.params.agentcore.skill.UploadSkillViaOssParam;
import com.funagent.support.enums.AgentCoreResourceType;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class AgentCoreSkillServiceTest {
    private static final String WS = "ws-skill";
    private static final String NAME = "my-skill";
    private final AgentCoreApiService api = mock(AgentCoreApiService.class);
    private final AgentCoreAccessControlService access = mock(AgentCoreAccessControlService.class);
    private final AgentCoreSkillService service = new AgentCoreSkillService(api, access);

    @Test
    void newSkillChecksQuotaBeforeMutationAndRecordsOwnershipAfterSuccess() {
        missingSkill();
        when(api.createSkillDraft(eq(WS), any())).thenReturn(new CreateSkillDraftResponse()
                .setBody(new CreateSkillDraftResponseBody().setData("HEAD")));
        var input = draft();
        input.setSkillCard("{\"name\":\"my-skill\",\"skillMd\":\"# 技能\"}");
        input.setTargetVersion("1.0.0");
        input.setCommitMsg("first");

        assertThat(service.createDraft(WS, input)).isEqualTo("HEAD");

        var order = inOrder(access, api);
        order.verify(access).assertCurrentUserWorkspaceAccess(WS);
        order.verify(api).getSkillDetail(WS, NAME);
        order.verify(access).assertCurrentUserCreateQuota(WS, AgentCoreResourceType.SKILL);
        var request = ArgumentCaptor.forClass(CreateSkillDraftRequest.class);
        order.verify(api).createSkillDraft(eq(WS), request.capture());
        order.verify(access).recordCurrentUserCreatedResource(WS, AgentCoreResourceType.SKILL, NAME, NAME);
        assertThat(request.getValue().getBody().getSkillCard()).isEqualTo(input.getSkillCard());
        assertThat(request.getValue().getBody().getTargetVersion()).isEqualTo("1.0.0");
        assertThat(request.getValue().getBody().getCommitMsg()).isEqualTo("first");
    }

    @Test
    void anotherVersionOfAnExistingSkillUsesResourceGrantWithoutNewQuotaOrOwnership() {
        existingSkill();
        var input = draft();
        input.setBasedOnVersion("1.0.0");
        input.setTargetVersion("1.0.1");
        when(api.createSkillDraft(eq(WS), any())).thenReturn(new CreateSkillDraftResponse()
                .setBody(new CreateSkillDraftResponseBody().setData("1.0.1")));
        service.createDraft(WS, input);
        verify(access).assertCurrentUserResourceAccess(WS, AgentCoreResourceType.SKILL, NAME);
        verify(access, never()).assertCurrentUserCreateQuota(anyString(), any());
        verify(access, never()).recordCurrentUserCreatedResource(anyString(), any(), anyString(), anyString());
    }

    @Test
    void quotaDenialPreventsCreation() {
        missingSkill();
        doThrow(new BusinessException(ErrorCode.CONFLICT, "quota exhausted"))
                .when(access).assertCurrentUserCreateQuota(WS, AgentCoreResourceType.SKILL);
        assertThatThrownBy(() -> service.createDraft(WS, draft())).isInstanceOf(BusinessException.class);
        verify(api, never()).createSkillDraft(anyString(), any());
    }

    @Test
    void workspaceDenialPreventsEvenResourceLookup() {
        doThrow(new BusinessException(ErrorCode.FORBIDDEN, "workspace denied"))
                .when(access).assertCurrentUserWorkspaceAccess(WS);
        assertThatThrownBy(() -> service.createDraft(WS, draft())).isInstanceOf(BusinessException.class);
        verifyNoInteractions(api);
    }

    @Test
    void unassignedExistingSkillCannotBeModifiedByCreatingANewDraft() {
        existingSkill();
        denySkill();
        assertThatThrownBy(() -> service.createDraft(WS, draft())).isInstanceOf(BusinessException.class);
        verify(api, never()).createSkillDraft(anyString(), any());
    }

    @Test
    void lookupFailureIsNotMistakenForANewResource() {
        when(api.getSkillDetail(WS, NAME)).thenThrow(new BusinessException(ErrorCode.INTERNAL_ERROR, "upstream failure"));
        assertThatThrownBy(() -> service.createDraft(WS, draft())).isInstanceOf(BusinessException.class);
        verify(api, never()).createSkillDraft(anyString(), any());
        verify(access, never()).assertCurrentUserCreateQuota(anyString(), any());
    }

    @Test
    void failedCreationDoesNotRecordQuotaUsageOrAuthorization() {
        missingSkill();
        when(api.createSkillDraft(eq(WS), any())).thenThrow(new BusinessException(ErrorCode.INVALID_REQUEST, "bad draft"));
        assertThatThrownBy(() -> service.createDraft(WS, draft())).isInstanceOf(BusinessException.class);
        verify(access, never()).recordCurrentUserCreatedResource(anyString(), any(), anyString(), anyString());
    }

    @Test
    void importDeterminesTheSkillIdentityFromTheServerPrecheck() {
        prechecked(NAME);
        missingSkill();
        when(api.uploadSkillViaOss(eq(WS), any())).thenReturn(new UploadSkillViaOssResponse()
                .setBody(new UploadSkillViaOssResponseBody().setData(NAME)));
        var input = archive();
        input.setOverwrite(false);
        input.setTargetVersion("1.0.0");
        input.setCommitMsg("import");
        assertThat(service.upload(WS, input)).isEqualTo(NAME);
        var order = inOrder(access, api);
        order.verify(access).assertCurrentUserWorkspaceAccess(WS);
        order.verify(api).precheckSkillUploadViaOss(eq(WS), any());
        order.verify(api).getSkillDetail(WS, NAME);
        order.verify(access).assertCurrentUserCreateQuota(WS, AgentCoreResourceType.SKILL);
        var request = ArgumentCaptor.forClass(UploadSkillViaOssRequest.class);
        order.verify(api).uploadSkillViaOss(eq(WS), request.capture());
        order.verify(access).recordCurrentUserCreatedResource(WS, AgentCoreResourceType.SKILL, NAME, NAME);
        assertThat(request.getValue().getBody().getOssObjectName()).isEqualTo("imports/skill.zip");
        assertThat(request.getValue().getBody().getOverwrite()).isFalse();
        assertThat(request.getValue().getBody().getTargetVersion()).isEqualTo("1.0.0");
    }

    @Test
    void overwriteOfAnExistingDraftDoesNotConsumeAnotherCreationQuota() {
        prechecked(NAME);
        existingSkill();
        var input = archive();
        input.setOverwrite(true);
        service.upload(WS, input);
        verify(access).assertCurrentUserResourceAccess(WS, AgentCoreResourceType.SKILL, NAME);
        verify(access, never()).assertCurrentUserCreateQuota(anyString(), any());
        verify(access, never()).recordCurrentUserCreatedResource(anyString(), any(), anyString(), anyString());
    }

    @Test
    void overwriteFlagCannotBypassAuthorizationOrQuota() {
        prechecked(NAME);
        existingSkill();
        denySkill();
        var input = archive();
        input.setOverwrite(true);
        assertThatThrownBy(() -> service.upload(WS, input)).isInstanceOf(BusinessException.class);
        verify(api, never()).uploadSkillViaOss(anyString(), any());
    }

    @Test
    void multiSkillArchiveIsNotPartiallyImportedWithOnlyOnePermissionCheck() {
        prechecked(NAME, "other-skill");
        assertThatThrownBy(() -> service.upload(WS, archive())).isInstanceOf(BusinessException.class);
        verify(api, never()).uploadSkillViaOss(anyString(), any());
    }

    @Test
    void precheckUsesFunAgentDtoAndRetainsAllPlatformFields() {
        prechecked(NAME);
        var input = new PrecheckSkillUploadViaOssParam();
        input.setOssObjectName("imports/skill.zip");
        var result = service.precheckUpload(WS, input);
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getSkillName()).isEqualTo(NAME);
        assertThat(result.get(0).getPrecheckCode()).isEqualTo("NEW_SKILL");
        assertThat(result.get(0).getWorkspaceId()).isEqualTo(WS);
        verify(api, never()).uploadSkillViaOss(anyString(), any());
    }

    @Test
    void failedImportDoesNotRecordLocalOwnership() {
        prechecked(NAME);
        missingSkill();
        when(api.uploadSkillViaOss(eq(WS), any())).thenThrow(new BusinessException(ErrorCode.INVALID_REQUEST, "bad archive"));
        assertThatThrownBy(() -> service.upload(WS, archive())).isInstanceOf(BusinessException.class);
        verify(access, never()).recordCurrentUserCreatedResource(anyString(), any(), anyString(), anyString());
    }

    @Test
    void deletionReleasesLocalBookkeepingOnlyAfterPlatformSuccess() {
        service.deleteSkill(WS, NAME);
        var order = inOrder(access, api);
        order.verify(access).assertCurrentUserResourceAccess(WS, AgentCoreResourceType.SKILL, NAME);
        order.verify(api).deleteSkill(WS, NAME);
        order.verify(access).removeResource(WS, AgentCoreResourceType.SKILL, NAME);
    }

    @Test
    void failedDeletionKeepsLocalBookkeeping() {
        when(api.deleteSkill(WS, NAME)).thenThrow(new BusinessException(ErrorCode.CONFLICT, "Skill in use"));
        assertThatThrownBy(() -> service.deleteSkill(WS, NAME)).isInstanceOf(BusinessException.class);
        verify(access, never()).removeResource(anyString(), any(), anyString());
    }

    @Test
    void deletingADraftKeepsAPublishedSkillOwnershipAndQuota() {
        existingSkill();
        service.deleteDraft(WS, NAME);
        verify(api).deleteSkillDraft(WS, NAME);
        verify(access, never()).removeResource(anyString(), any(), anyString());
    }

    @Test
    void deletingTheLastDraftReleasesOwnershipWhenTheSkillNoLongerExists() {
        missingSkill();
        service.deleteDraft(WS, NAME);
        verify(access).removeResource(WS, AgentCoreResourceType.SKILL, NAME);
    }

    private CreateSkillDraftParam draft() {
        var input = new CreateSkillDraftParam(); input.setSkillName(NAME); return input;
    }
    private UploadSkillViaOssParam archive() {
        var input = new UploadSkillViaOssParam(); input.setOssObjectName("imports/skill.zip"); return input;
    }
    private void missingSkill() {
        when(api.getSkillDetail(WS, NAME)).thenThrow(new BusinessException(ErrorCode.NOT_FOUND, "Skill", NAME));
    }
    private void existingSkill() {
        when(api.getSkillDetail(WS, NAME)).thenReturn(new GetSkillDetailResponse()
                .setBody(new GetSkillDetailResponseBody().setData(new GetSkillDetailResponseBody.GetSkillDetailResponseBodyData().setName(NAME))));
    }
    private void denySkill() {
        doThrow(new BusinessException(ErrorCode.FORBIDDEN, "resource denied"))
                .when(access).assertCurrentUserResourceAccess(WS, AgentCoreResourceType.SKILL, NAME);
    }
    private void prechecked(String... names) {
        var items = java.util.Arrays.stream(names).map(name -> new PrecheckSkillUploadViaOssResponseBody.PrecheckSkillUploadViaOssResponseBodyData()
                .setSkillName(name).setWorkspaceId(WS).setExists(false).setPrecheckCode("NEW_SKILL")).toList();
        when(api.precheckSkillUploadViaOss(eq(WS), any())).thenReturn(new PrecheckSkillUploadViaOssResponse()
                .setBody(new PrecheckSkillUploadViaOssResponseBody().setData(items)));
    }
}
