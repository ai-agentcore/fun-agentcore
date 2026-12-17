package com.funagent.controller.admin;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.funagent.config.SecurityConfig;
import com.funagent.config.WebMvcConfig;
import com.funagent.core.advice.ExceptionAdvice;
import com.funagent.core.advice.ResponseWrapAdvice;
import com.funagent.dto.result.adminsettings.*;
import com.funagent.service.AdminApiKeyService;
import com.funagent.service.OssService;
import com.funagent.service.SlsLogClientService;
import com.funagent.service.VpcListService;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AdminInfrastructureResourceController.class)
@Import({SecurityConfig.class, WebMvcConfig.class, AdminInfrastructureResourceController.class,
        ExceptionAdvice.class, ResponseWrapAdvice.class})
class AdminInfrastructureResourceControllerTest {
    private static final String BASE = "/api/system/settings/agent-advanced";
    @Autowired MockMvc mvc;
    @MockBean OssService oss;
    @MockBean SlsLogClientService sls;
    @MockBean VpcListService vpc;
    @MockBean AdminApiKeyService keys;

    static Stream<String> routes() {
        return Stream.of("/oss-buckets", "/sls-projects", "/sls-logstores?project=logs",
                "/vpcs", "/vswitches?vpcId=vpc-test", "/security-groups?vpcId=vpc-test",
                "/public-nat?vpcId=vpc-test", "/nas-mount-targets?vpcId=vpc-test",
                "/agenticfs-file-systems", "/agenticfs-access-points?fileSystemId=fs-test&vpcId=vpc-test");
    }

    @BeforeEach
    void responses() {
        when(oss.listBucketNames()).thenReturn(List.of("bucket-test"));
        when(sls.listProjects()).thenReturn(List.of(SlsProjectItemResult.builder().projectName("logs").build()));
        when(sls.listLogstores("logs")).thenReturn(List.of("agents"));
        when(vpc.listVpcs()).thenReturn(List.of(VpcItemResult.builder().vpcId("vpc-test").build()));
        when(vpc.listVSwitches("vpc-test")).thenReturn(List.of(VSwitchItemResult.builder().vswitchId("vsw-test").build()));
        when(vpc.listSecurityGroups("vpc-test")).thenReturn(List.of(SecurityGroupItemResult.builder().securityGroupId("sg-test").build()));
        when(vpc.checkPublicNat("vpc-test")).thenReturn(PublicNatCheckResult.builder().hasPublicNat(true).build());
        when(vpc.listNasMountTargets("vpc-test")).thenReturn(List.of(NasMountTargetResult.builder().fileSystemId("fs-test").build()));
        when(vpc.listAgenticFsFileSystems()).thenReturn(List.of(AgenticFsFileSystemResult.builder().fileSystemId("fs-test").build()));
        when(vpc.listAgenticFsAccessPoints("fs-test", "vpc-test")).thenReturn(List.of(
                AgenticFsAccessPointResult.builder().accessPointId("ap-test").selectable(true).build()));
    }

    @ParameterizedTest
    @MethodSource("routes")
    void administratorsCanReadEveryCatalogInTheStandardEnvelope(String route) throws Exception {
        mvc.perform(get(BASE + route).with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.successResponse").value(true))
                .andExpect(jsonPath("$.code").value("200")).andExpect(jsonPath("$.data").exists());
    }

    @ParameterizedTest
    @MethodSource("routes")
    void anonymousCannotReadAnyCatalog(String route) throws Exception {
        mvc.perform(get(BASE + route)).andExpect(status().isUnauthorized());
        verifyNoInteractions(oss, sls, vpc);
    }

    @ParameterizedTest
    @MethodSource("routes")
    void developerCannotReadAccountWideCatalogs(String route) throws Exception {
        mvc.perform(get(BASE + route).with(user("developer").roles("DEVELOPER")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(oss, sls, vpc);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/sls-logstores", "/vswitches", "/security-groups", "/public-nat", "/nas-mount-targets",
            "/agenticfs-access-points?fileSystemId=fs-test", "/agenticfs-access-points?vpcId=vpc-test"})
    void missingSelectorParametersAreRejectedBeforeServices(String route) throws Exception {
        mvc.perform(get(BASE + route).with(user("admin").roles("ADMIN"))).andExpect(status().isBadRequest());
        verifyNoInteractions(oss, sls, vpc);
    }
}
