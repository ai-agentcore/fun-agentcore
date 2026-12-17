package com.funagent.controller.developer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.aliyun.agentcore20260804.models.*;
import com.funagent.core.advice.ExceptionAdvice;
import com.funagent.core.advice.ResponseWrapAdvice;
import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import com.funagent.dto.params.agentcore.skill.*;
import com.funagent.dto.result.agentcore.skill.SkillUploadPrecheckResult;
import com.funagent.service.AgentCoreAccessControlService;
import com.funagent.service.AgentCoreApiService;
import com.funagent.service.AgentCoreSkillService;
import com.funagent.support.enums.AgentCoreResourceType;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.web.accept.ContentNegotiationManagerFactoryBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/** HTTP binding and the production response advice; no raw SDK types at the public boundary. */
class DeveloperAgentCoreSkillControllerTest {
    private static final String WS = "ws-skill";
    private static final String SKILLS = "/developer/workspaces/" + WS + "/skills";
    private static final String ACTIONS = "/developer/workspaces/" + WS + "/skill-actions";
    private static final String VERSION = SKILLS + "/my-skill/versions/1.0.0/actions/";
    private final AgentCoreApiService api = mock(AgentCoreApiService.class);
    private final AgentCoreAccessControlService access = mock(AgentCoreAccessControlService.class);
    private final AgentCoreSkillService skills = mock(AgentCoreSkillService.class);
    private MockMvc mvc;

    @BeforeEach
    void setup() {
        // Match WebMvcConfig: OSS uses XML internally, while FunAgent defaults to JSON.
        var negotiation = new ContentNegotiationManagerFactoryBean();
        negotiation.setDefaultContentType(MediaType.APPLICATION_JSON);
        negotiation.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(
                        new DeveloperAgentCoreSkillController(api, access, skills),
                        new DeveloperAgentCoreSkillActionController(api, access, skills, mock(com.funagent.service.SkillFileUploadService.class)))
                .setControllerAdvice(new ResponseWrapAdvice(), new ExceptionAdvice())
                .setContentNegotiationManager(negotiation.getObject()).build();
    }

    @Test
    void createUsesOwnedRequestDtoAndSerializesScalarWithoutStringConverterFailure() throws Exception {
        when(skills.createDraft(eq(WS), any())).thenReturn("my-skill");
        mvc.perform(post(SKILLS).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skillName\":\"my-skill\",\"skillCard\":\"{\\\"skillMd\\\":\\\"# 技能\\\"}\",\"targetVersion\":\"1.0.0\"}"))
                .andExpect(status().isOk()).andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.data").value("my-skill"))
                .andExpect(jsonPath("$.successResponse").value(true));
        var body = ArgumentCaptor.forClass(CreateSkillDraftParam.class);
        verify(skills).createDraft(eq(WS), body.capture());
        assertThat(body.getValue().getTargetVersion()).isEqualTo("1.0.0");
        assertThat(body.getValue().getSkillCard()).contains("# 技能");
    }

    @Test
    void uploadPreparationBindsQueryAndReturnsOwnedResultWithoutCaching() throws Exception {
        when(api.getSkillImportFileUrl(eq(WS), any())).thenReturn(new GetSkillImportFileUrlResponse()
                .setBody(new GetSkillImportFileUrlResponseBody().setData(
                        new GetSkillImportFileUrlResponseBody.GetSkillImportFileUrlResponseBodyData()
                                .setUploadUrl("https://upload.example.com/skill.zip?signature=test-only")
                                .setOssObjectName("imports/skill.zip").setContentType("application/zip").setMaxSize("10485760"))));
        mvc.perform(get(ACTIONS + "/get-import-file-url").param("contentType", "application/zip"))
                .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.data.ossObjectName").value("imports/skill.zip"))
                .andExpect(jsonPath("$.data.maxSize").value("10485760"));
        var request = ArgumentCaptor.forClass(GetSkillImportFileUrlRequest.class);
        verify(api).getSkillImportFileUrl(eq(WS), request.capture());
        assertThat(request.getValue().getContentType()).isEqualTo("application/zip");
        verify(access).assertCurrentUserWorkspaceAccess(WS);
    }

    @Test
    void precheckAndImportExposeArrayAndScalarInTheSameStandardEnvelope() throws Exception {
        var item = new SkillUploadPrecheckResult();
        item.setSkillName("my-skill"); item.setPrecheckCode("NEW_SKILL"); item.setExists(false);
        when(skills.precheckUpload(eq(WS), any())).thenReturn(List.of(item));
        when(skills.upload(eq(WS), any())).thenReturn("my-skill");
        mvc.perform(post(ACTIONS + "/precheck-upload-via-oss").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ossObjectName\":\"imports/skill.zip\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data[0].skillName").value("my-skill"))
                .andExpect(jsonPath("$.data[0].exists").value(false));
        mvc.perform(post(ACTIONS + "/upload-via-oss").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ossObjectName\":\"imports/skill.zip\",\"overwrite\":true,\"commitMsg\":\"edit\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").value("my-skill"));
        var input = ArgumentCaptor.forClass(UploadSkillViaOssParam.class);
        verify(skills).upload(eq(WS), input.capture());
        assertThat(input.getValue().getOverwrite()).isTrue();
        assertThat(input.getValue().getCommitMsg()).isEqualTo("edit");
    }

    @Test
    void submitSupportsEmptyBodyAndKeepsTheNativeVersionResult() throws Exception {
        when(api.submitSkillVersion(eq(WS), eq("my-skill"), eq("1.0.0"), any()))
                .thenReturn(new SubmitSkillVersionResponse().setBody(new SubmitSkillVersionResponseBody().setData("1.0.0")));
        mvc.perform(post(VERSION + "submit")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value("1.0.0"));
        verify(access).assertCurrentUserResourceAccess(WS, AgentCoreResourceType.SKILL, "my-skill");
        var input = ArgumentCaptor.forClass(SubmitSkillVersionRequest.class);
        verify(api).submitSkillVersion(eq(WS), eq("my-skill"), eq("1.0.0"), input.capture());
        assertThat(input.getValue().getBody()).isNotNull();
    }

    @Test
    void publishAndRedraftBindVersionAndBody() throws Exception {
        mvc.perform(post(VERSION + "publish").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"commitMsg\":\"release\",\"updateLatestLabel\":false}"))
                .andExpect(status().isOk());
        mvc.perform(post(VERSION + "redraft")).andExpect(status().isOk());
        var input = ArgumentCaptor.forClass(PublishSkillVersionRequest.class);
        verify(api).publishSkillVersion(eq(WS), eq("my-skill"), eq("1.0.0"), input.capture());
        assertThat(input.getValue().getBody().getCommitMsg()).isEqualTo("release");
        assertThat(input.getValue().getBody().getUpdateLatestLabel()).isFalse();
        verify(api).redraftSkillVersion(eq(WS), eq("my-skill"), eq("1.0.0"), any());
    }

    @Test
    void resourceDenialStopsEveryVersionMutation() throws Exception {
        doThrow(new BusinessException(ErrorCode.FORBIDDEN, "resource denied"))
                .when(access).assertCurrentUserResourceAccess(WS, AgentCoreResourceType.SKILL, "my-skill");
        for (String action : List.of("submit", "publish", "redraft")) {
            mvc.perform(post(VERSION + action).contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isForbidden()).andExpect(jsonPath("$.successResponse").value(false));
        }
        verifyNoInteractions(api);
    }

    @Test
    void skillAndDraftDeletionAreDistinctRoutes() throws Exception {
        mvc.perform(delete(SKILLS + "/my-skill")).andExpect(status().isOk());
        mvc.perform(delete(SKILLS + "/my-skill/draft")).andExpect(status().isOk());
        verify(skills).deleteSkill(WS, "my-skill");
        verify(skills).deleteDraft(WS, "my-skill");
    }

    @Test
    void malformedJsonFailsBeforeMutation() throws Exception {
        mvc.perform(post(SKILLS).contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(skills);
    }
}
