package com.funagent.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import com.funagent.core.security.ContextHolder;
import com.funagent.core.advice.ExceptionAdvice;
import com.funagent.core.advice.ResponseWrapAdvice;
import com.funagent.controller.admin.ManageUserController;
import com.funagent.controller.admin.UserGroupController;
import com.funagent.dto.params.agentcore.access.SelectedResourceDetail;
import com.funagent.dto.params.agentcore.access.SelectedWorkspaceResources;
import com.funagent.dto.params.agentcore.access.UpdateResourceGrantsParam;
import com.funagent.dto.params.agentcore.access.UpdateUserWorkspaceQuotaParam;
import com.funagent.dto.params.agentcore.access.UpdateWorkspaceGrantsParam;
import com.funagent.dto.result.agentcore.access.UserWorkspaceQuotaResult;
import com.funagent.entity.SystemResourceQuotaDefault;
import com.funagent.entity.User;
import com.funagent.entity.UserExtraWorkspace;
import com.funagent.entity.UserGroup;
import com.funagent.entity.UserGroupResource;
import com.funagent.entity.UserGroupWorkspace;
import com.funagent.entity.UserGroupWorkspaceQuota;
import com.funagent.entity.UserWorkspaceQuota;
import com.funagent.repository.AgentCoreResourceOwnershipRepository;
import com.funagent.repository.SystemResourceQuotaDefaultRepository;
import com.funagent.repository.UserExtraResourceRepository;
import com.funagent.repository.UserExtraWorkspaceRepository;
import com.funagent.repository.UserGroupRepository;
import com.funagent.repository.UserGroupResourceRepository;
import com.funagent.repository.UserGroupWorkspaceQuotaRepository;
import com.funagent.repository.UserGroupWorkspaceRepository;
import com.funagent.repository.UserRepository;
import com.funagent.repository.UserWorkspaceQuotaRepository;
import com.funagent.service.AgentCoreApiService;
import com.funagent.service.UserManagerService;
import com.funagent.service.UserGroupService;
import com.funagent.service.CsvUserImportJobRunner;
import com.funagent.support.enums.AgentCoreResourceType;
import java.util.Collections;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;
import java.util.stream.StreamSupport;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.InOrder;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class AgentCoreAccessControlServiceImplTest {

    @Mock private ContextHolder contextHolder;
    @Mock private UserRepository userRepository;
    @Mock private UserGroupRepository userGroupRepository;
    @Mock private UserExtraWorkspaceRepository userExtraWorkspaceRepository;
    @Mock private UserGroupWorkspaceRepository userGroupWorkspaceRepository;
    @Mock private UserExtraResourceRepository userExtraResourceRepository;
    @Mock private UserGroupResourceRepository userGroupResourceRepository;
    @Mock private UserWorkspaceQuotaRepository userWorkspaceQuotaRepository;
    @Mock private UserGroupWorkspaceQuotaRepository userGroupWorkspaceQuotaRepository;
    @Mock private SystemResourceQuotaDefaultRepository systemQuotaRepository;
    @Mock private AgentCoreResourceOwnershipRepository ownershipRepository;
    @Mock private AgentCoreApiService agentCoreApiService;
    @Mock private AgentCoreResourceRegistrationService resourceRegistrationService;

    @InjectMocks private AgentCoreAccessControlServiceImpl service;

    private User user;

    @BeforeEach
    void setUp() {
        user = User.builder().id("user-1").userGroupId("group-1").status(1).build();
        lenient().when(contextHolder.getUser()).thenReturn("user-1");
        lenient().when(userRepository.findById("user-1")).thenReturn(Optional.of(user));
    }

    @Test
    void inheritedAllMakesEffectiveWorkspaceAll() {
        when(userExtraWorkspaceRepository.findFirstByUserIdAndWorkspaceId("user-1", "ws-1"))
                .thenReturn(Optional.of(workspace("SELECTED")));
        when(userGroupWorkspaceRepository.findFirstByUserGroupIdAndWorkspaceId("group-1", "ws-1"))
                .thenReturn(Optional.of(groupWorkspace("ALL")));

        assertThat(service.hasCurrentUserAllResourceAccess("ws-1")).isTrue();
    }

    @Test
    void ungrantedWorkspaceIsForbiddenForCurrentUserRuntimeAccess() {
        when(userExtraWorkspaceRepository.findFirstByUserIdAndWorkspaceId("user-1", "ws-2"))
                .thenReturn(Optional.empty());
        when(userGroupWorkspaceRepository.findFirstByUserGroupIdAndWorkspaceId("group-1", "ws-2"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.hasCurrentUserAllResourceAccess("ws-2"))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getCode()).isEqualTo(ErrorCode.FORBIDDEN.name());
                    assertThat(exception.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
                });
    }

    @Test
    void selectedWorkspaceRejectsUnassignedResource() {
        when(userExtraWorkspaceRepository.findFirstByUserIdAndWorkspaceId("user-1", "ws-1"))
                .thenReturn(Optional.of(workspace("SELECTED")));
        when(userGroupWorkspaceRepository.findFirstByUserGroupIdAndWorkspaceId("group-1", "ws-1"))
                .thenReturn(Optional.empty());
        when(userExtraResourceRepository
                        .existsByUserIdAndWorkspaceIdAndResourceKindAndResourceId(
                                "user-1", "ws-1", "ManagedAgent", "agent-1"))
                .thenReturn(false);
        when(userGroupResourceRepository
                        .existsByUserGroupIdAndWorkspaceIdAndResourceKindAndResourceId(
                                "group-1", "ws-1", "ManagedAgent", "agent-1"))
                .thenReturn(false);

        assertThatThrownBy(() -> service.assertCurrentUserResourceAccess(
                        "ws-1", AgentCoreResourceType.MANAGED_AGENT, "agent-1"))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void userQuotaOverridesGroupAndSystemAndCountsOnlyOwnership() {
        when(userExtraWorkspaceRepository.findFirstByUserIdAndWorkspaceId("user-1", "ws-1"))
                .thenReturn(Optional.of(workspace("SELECTED")));
        when(userGroupWorkspaceRepository.findFirstByUserGroupIdAndWorkspaceId("group-1", "ws-1"))
                .thenReturn(Optional.of(groupWorkspace("SELECTED")));
        when(userGroupWorkspaceRepository.existsByUserGroupIdAndWorkspaceId("group-1", "ws-1"))
                .thenReturn(true);
        when(userWorkspaceQuotaRepository.findByUserIdAndWorkspaceIdOrderByResourceTypeAsc(
                        "user-1", "ws-1"))
                .thenReturn(List.of(UserWorkspaceQuota.builder()
                        .resourceType("ManagedAgent")
                        .limitValue(5L)
                        .build()));
        when(userGroupWorkspaceQuotaRepository
                        .findByUserGroupIdAndWorkspaceIdOrderByResourceTypeAsc("group-1", "ws-1"))
                .thenReturn(List.of(UserGroupWorkspaceQuota.builder()
                        .resourceType("ManagedAgent")
                        .limitValue(3L)
                        .build()));
        when(systemQuotaRepository.findAllByOrderByResourceTypeAsc())
                .thenReturn(List.of(SystemResourceQuotaDefault.builder()
                        .resourceType("ManagedAgent")
                        .limitValue(1L)
                        .build()));
        when(ownershipRepository.countByUserIdAndWorkspaceIdAndResourceType(
                        "user-1", "ws-1", "ManagedAgent"))
                .thenReturn(2L);

        UserWorkspaceQuotaResult.ResourceQuota quota = service.getUserWorkspaceQuota("user-1", "ws-1")
                .getItems()
                .stream()
                .filter(item -> "ManagedAgent".equals(item.getResourceType()))
                .findFirst()
                .orElseThrow();

        assertThat(quota.getDirectLimit()).isEqualTo(5L);
        assertThat(quota.getGroupLimit()).isEqualTo(3L);
        assertThat(quota.getSystemDefaultLimit()).isEqualTo(1L);
        assertThat(quota.getLimit()).isEqualTo(5L);
        assertThat(quota.getSource()).isEqualTo("USER");
        assertThat(quota.getUsed()).isEqualTo(2L);
        assertThat(quota.getRemaining()).isEqualTo(3L);
    }

    @Test
    void createdResourceOnSelectedWorkspaceCreatesOwnershipAndDirectGrant() {
        when(userExtraWorkspaceRepository.findFirstByUserIdAndWorkspaceId("user-1", "ws-1"))
                .thenReturn(Optional.of(workspace("SELECTED")));
        when(userGroupWorkspaceRepository.findFirstByUserGroupIdAndWorkspaceId("group-1", "ws-1"))
                .thenReturn(Optional.empty());
        service.recordCurrentUserCreatedResource(
                "ws-1", AgentCoreResourceType.MANAGED_AGENT, "agent-1", "Agent 1");

        verify(resourceRegistrationService).recordCreatedResource(
                "user-1",
                "ws-1",
                "ws-1",
                AgentCoreResourceType.MANAGED_AGENT,
                "agent-1",
                "Agent 1",
                true);
    }

    @Test
    void createdResourceOnAllWorkspaceDoesNotCreateRedundantGrant() {
        when(userExtraWorkspaceRepository.findFirstByUserIdAndWorkspaceId("user-1", "ws-1"))
                .thenReturn(Optional.of(workspace("ALL")));
        when(userGroupWorkspaceRepository.findFirstByUserGroupIdAndWorkspaceId("group-1", "ws-1"))
                .thenReturn(Optional.empty());
        service.recordCurrentUserCreatedResource(
                "ws-1", AgentCoreResourceType.MANAGED_AGENT, "agent-1", "Agent 1");

        verify(resourceRegistrationService).recordCreatedResource(
                "user-1",
                "ws-1",
                "ws-1",
                AgentCoreResourceType.MANAGED_AGENT,
                "agent-1",
                "Agent 1",
                false);
    }

    @ParameterizedTest
    @EnumSource(value = AgentCoreResourceType.class, names = {"MANAGED_AGENT", "KNOWLEDGE_BASE"})
    void createResourceChecksQuotaThenCallsRemoteThenRecordsLocally(AgentCoreResourceType resourceType) {
        List<String> steps = new ArrayList<>();
        when(userExtraWorkspaceRepository.findFirstByUserIdAndWorkspaceId("user-1", "ws-1"))
                .thenReturn(Optional.of(workspace("SELECTED")));
        when(userGroupWorkspaceRepository.findFirstByUserGroupIdAndWorkspaceId("group-1", "ws-1"))
                .thenReturn(Optional.empty());
        when(userGroupWorkspaceRepository.existsByUserGroupIdAndWorkspaceId("group-1", "ws-1"))
                .thenReturn(false);
        when(userWorkspaceQuotaRepository.findByUserIdAndWorkspaceIdOrderByResourceTypeAsc(
                        "user-1", "ws-1"))
                .thenReturn(Collections.emptyList());
        when(systemQuotaRepository.findAllByOrderByResourceTypeAsc())
                .thenReturn(List.of(SystemResourceQuotaDefault.builder()
                        .resourceType(resourceType.value())
                        .limitValue(1L)
                        .build()));
        when(ownershipRepository.countByUserIdAndWorkspaceIdAndResourceType(
                        eq("user-1"), eq("ws-1"), Mockito.anyString()))
                .thenAnswer(invocation -> {
                    if (resourceType.value().equals(invocation.getArgument(2))) steps.add("quota");
                    return 0L;
                });
        Mockito.doAnswer(invocation -> {
                    steps.add("local");
                    return null;
                })
                .when(resourceRegistrationService)
                .recordCreatedResource(
                        eq("user-1"),
                        eq("ws-1"),
                        eq("ws-1"),
                        eq(resourceType),
                        eq("agent-2"),
                        eq("Agent 2"),
                        eq(true));

        String created = service.createCurrentUserResource(
                "ws-1",
                resourceType,
                () -> {
                    steps.add("remote");
                    return "agent-2";
                },
                value -> value,
                value -> "Agent 2");

        assertThat(created).isEqualTo("agent-2");
        assertThat(steps).containsExactly("quota", "remote", "local");
    }

    @Test
    void replacingUserQuotaFlushesDeleteBeforeInsert() {
        when(userExtraWorkspaceRepository.findFirstByUserIdAndWorkspaceId("user-1", "ws-1"))
                .thenReturn(Optional.of(workspace("SELECTED")));
        when(userGroupWorkspaceRepository.findFirstByUserGroupIdAndWorkspaceId("group-1", "ws-1"))
                .thenReturn(Optional.empty());
        when(userWorkspaceQuotaRepository.findByUserIdAndWorkspaceIdOrderByResourceTypeAsc(
                        "user-1", "ws-1"))
                .thenReturn(Collections.emptyList());
        when(systemQuotaRepository.findAllByOrderByResourceTypeAsc())
                .thenReturn(Collections.emptyList());

        service.replaceUserWorkspaceQuota("user-1", "ws-1", quotaParam(5L));

        InOrder order = Mockito.inOrder(userWorkspaceQuotaRepository);
        order.verify(userWorkspaceQuotaRepository).deleteByUserIdAndWorkspaceId("user-1", "ws-1");
        order.verify(userWorkspaceQuotaRepository).flush();
        order.verify(userWorkspaceQuotaRepository).saveAll(any());
    }

    @Test
    void replacingGroupQuotaFlushesDeleteBeforeInsert() {
        when(userGroupRepository.findById("group-1"))
                .thenReturn(Optional.of(UserGroup.builder().id("group-1").build()));
        when(userGroupWorkspaceRepository.findFirstByUserGroupIdAndWorkspaceId("group-1", "ws-1"))
                .thenReturn(Optional.of(groupWorkspace("SELECTED")));
        when(userGroupWorkspaceQuotaRepository
                        .findByUserGroupIdAndWorkspaceIdOrderByResourceTypeAsc("group-1", "ws-1"))
                .thenReturn(Collections.emptyList());
        when(systemQuotaRepository.findAllByOrderByResourceTypeAsc())
                .thenReturn(Collections.emptyList());

        service.replaceUserGroupWorkspaceQuota("group-1", "ws-1", quotaParam(5L));

        InOrder order = Mockito.inOrder(userGroupWorkspaceQuotaRepository);
        order.verify(userGroupWorkspaceQuotaRepository)
                .deleteByUserGroupIdAndWorkspaceId("group-1", "ws-1");
        order.verify(userGroupWorkspaceQuotaRepository).flush();
        order.verify(userGroupWorkspaceQuotaRepository).saveAll(any());
    }

    @Test
    void replacingUserWorkspacesUpdatesExistingRowWithoutRecreatingItOrCallingAgentCore() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 11, 1, 10, 0);
        UserExtraWorkspace existing = UserExtraWorkspace.builder()
                .id("grant-1")
                .userId("user-1")
                .workspaceId("ws-1")
                .workspaceName("旧名称")
                .accessMode("SELECTED")
                .createdAt(createdAt)
                .build();
        when(userExtraWorkspaceRepository.findByUserIdOrderByIdAsc("user-1"))
                .thenReturn(List.of(existing));

        UpdateWorkspaceGrantsParam param = new UpdateWorkspaceGrantsParam();
        UpdateWorkspaceGrantsParam.WorkspaceItem item =
                new UpdateWorkspaceGrantsParam.WorkspaceItem();
        item.setWorkspaceId("ws-1");
        item.setWorkspaceName("新名称");
        item.setAccessMode("ALL");
        param.setWorkspaces(List.of(item));

        service.replaceUserWorkspaces("user-1", param);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Iterable<UserExtraWorkspace>> captor =
                ArgumentCaptor.forClass(Iterable.class);
        verify(userExtraWorkspaceRepository).saveAll(captor.capture());
        UserExtraWorkspace saved = StreamSupport.stream(
                        captor.getValue().spliterator(), false)
                .findFirst()
                .orElseThrow();
        assertThat(saved.getId()).isEqualTo("grant-1");
        assertThat(saved.getCreatedAt()).isEqualTo(createdAt);
        assertThat(saved.getWorkspaceName()).isEqualTo("新名称");
        assertThat(saved.getAccessMode()).isEqualTo("ALL");
        verifyNoInteractions(agentCoreApiService);
    }

    @Test
    void newGroupWorkspaceGrantsAcceptMissingEmptyAndWhitespaceDisplayNames() {
        when(userGroupRepository.findById("group-1"))
                .thenReturn(Optional.of(UserGroup.builder().id("group-1").build()));
        for (String name : new String[] {null, "", " \t "}) {
            service.replaceUserGroupWorkspaces("group-1", workspaceGrantParam(name));
        }
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Iterable<UserGroupWorkspace>> rows = ArgumentCaptor.forClass(Iterable.class);
        Mockito.verify(userGroupWorkspaceRepository, Mockito.times(3)).saveAll(rows.capture());
        for (Iterable<UserGroupWorkspace> saved : rows.getAllValues()) {
            UserGroupWorkspace row = saved.iterator().next();
            assertThat(row.getWorkspaceId()).isEqualTo("ws-new");
            assertThat(row.getWorkspaceName()).isEqualTo("ws-new");
            assertThat(row.getAccessMode()).isEqualTo("SELECTED");
        }
        verifyNoInteractions(agentCoreApiService);
    }

    @Test
    void newUserWorkspaceGrantsAcceptMissingEmptyAndWhitespaceDisplayNames() {
        for (String name : new String[] {null, "", " \t "}) {
            service.replaceUserWorkspaces("user-1", workspaceGrantParam(name));
        }
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Iterable<UserExtraWorkspace>> rows = ArgumentCaptor.forClass(Iterable.class);
        Mockito.verify(userExtraWorkspaceRepository, Mockito.times(3)).saveAll(rows.capture());
        for (Iterable<UserExtraWorkspace> saved : rows.getAllValues()) {
            UserExtraWorkspace row = saved.iterator().next();
            assertThat(row.getWorkspaceId()).isEqualTo("ws-new");
            assertThat(row.getWorkspaceName()).isEqualTo("ws-new");
            assertThat(row.getAccessMode()).isEqualTo("SELECTED");
        }
        verifyNoInteractions(agentCoreApiService);
    }

    @Test
    void namedNewWorkspaceGrantPreservesTheSubmittedDisplayName() {
        when(userGroupRepository.findById("group-1"))
                .thenReturn(Optional.of(UserGroup.builder().id("group-1").build()));
        service.replaceUserGroupWorkspaces("group-1", workspaceGrantParam("  hmt  "));
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Iterable<UserGroupWorkspace>> rows = ArgumentCaptor.forClass(Iterable.class);
        verify(userGroupWorkspaceRepository).saveAll(rows.capture());
        assertThat(rows.getValue().iterator().next().getWorkspaceName()).isEqualTo("hmt");
    }

    @Test
    void omittedNameOnExistingGroupGrantRetainsTheStoredName() {
        when(userGroupRepository.findById("group-1"))
                .thenReturn(Optional.of(UserGroup.builder().id("group-1").build()));
        UserGroupWorkspace existing = UserGroupWorkspace.builder().id("grant-existing")
                .userGroupId("group-1").workspaceId("ws-new").workspaceName("hmt")
                .accessMode("ALL").createdAt(LocalDateTime.now()).build();
        when(userGroupWorkspaceRepository.findByUserGroupId("group-1")).thenReturn(List.of(existing));
        service.replaceUserGroupWorkspaces("group-1", workspaceGrantParam(null));
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Iterable<UserGroupWorkspace>> rows = ArgumentCaptor.forClass(Iterable.class);
        verify(userGroupWorkspaceRepository).saveAll(rows.capture());
        assertThat(rows.getValue().iterator().next().getWorkspaceName()).isEqualTo("hmt");
        assertThat(rows.getValue().iterator().next().getId()).isEqualTo("grant-existing");
        verifyNoInteractions(agentCoreApiService);
    }

    private static UpdateWorkspaceGrantsParam workspaceGrantParam(String name) {
        var item = new UpdateWorkspaceGrantsParam.WorkspaceItem();
        item.setWorkspaceId("ws-new"); item.setWorkspaceName(name); item.setAccessMode("SELECTED");
        var param = new UpdateWorkspaceGrantsParam(); param.setWorkspaces(List.of(item)); return param;
    }

    @Test
    void oldPageHttpPayloadWithoutWorkspaceNameWorksForBothUserAndGroupGrants() throws Exception {
        when(userGroupRepository.findById("group-1"))
                .thenReturn(Optional.of(UserGroup.builder().id("group-1").build()));
        var mvc = MockMvcBuilders.standaloneSetup(
                new UserGroupController(Mockito.mock(UserGroupService.class), service),
                new ManageUserController(Mockito.mock(UserManagerService.class),
                        Mockito.mock(CsvUserImportJobRunner.class), service))
                .setControllerAdvice(new ResponseWrapAdvice(), new ExceptionAdvice()).build();
        for (String path : List.of("/user-groups/group-1/workspaces", "/manage/users/user-1/workspaces")) {
            mvc.perform(put(path)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"workspaces\":[{\"workspaceId\":\"ws-new\",\"accessMode\":\"ALL\"}]}"))
                    .andExpect(status().isOk());
        }
        verify(userGroupWorkspaceRepository).saveAll(any());
        verify(userExtraWorkspaceRepository).saveAll(any());
        verifyNoInteractions(agentCoreApiService);
    }

    @Test
    void replacingGroupResourcesStoresSubmittedIdAndNameWithoutCallingAgentCore() {
        when(userGroupRepository.findById("group-1"))
                .thenReturn(Optional.of(UserGroup.builder().id("group-1").build()));
        when(userGroupWorkspaceRepository.findFirstByUserGroupIdAndWorkspaceId("group-1", "ws-1"))
                .thenReturn(Optional.of(UserGroupWorkspace.builder()
                        .userGroupId("group-1")
                        .workspaceId("ws-1")
                        .workspaceName("工作空间一")
                        .accessMode("SELECTED")
                        .build()));
        when(userGroupResourceRepository
                        .findByUserGroupIdAndWorkspaceIdOrderByResourceKindAscResourceIdAsc(
                                "group-1", "ws-1"))
                .thenReturn(List.of());

        SelectedWorkspaceResources selected = new SelectedWorkspaceResources();
        selected.setManagedAgentIds(List.of("agent-1"));
        selected.setMemoryStoreNames(List.of("memory-one"));
        selected.setKnowledgeBaseIds(List.of("kb-1"));
        SelectedResourceDetail detail = new SelectedResourceDetail();
        detail.setResourceType("ManagedAgent");
        detail.setResourceId("agent-1");
        detail.setResourceName("Agent One");
        SelectedResourceDetail memoryDetail = new SelectedResourceDetail();
        memoryDetail.setResourceType("MemoryStore");
        memoryDetail.setResourceId("memory-id-1");
        memoryDetail.setResourceName("memory-one");
        SelectedResourceDetail kbDetail = new SelectedResourceDetail();
        kbDetail.setResourceType("KnowledgeBase");
        kbDetail.setResourceId("kb-1");
        kbDetail.setResourceName("Native Knowledge Base");
        UpdateResourceGrantsParam param = new UpdateResourceGrantsParam();
        param.setWorkspaceId("ws-1");
        param.setSelectedResources(selected);
        param.setResourceDetails(List.of(detail, memoryDetail, kbDetail));

        service.replaceUserGroupResources("group-1", param);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Iterable<UserGroupResource>> captor =
                ArgumentCaptor.forClass(Iterable.class);
        verify(userGroupResourceRepository).saveAll(captor.capture());
        List<UserGroupResource> saved = StreamSupport.stream(
                        captor.getValue().spliterator(), false)
                .collect(Collectors.toList());
        assertThat(saved).allSatisfy(row -> {
            assertThat(row.getWorkspaceId()).isEqualTo("ws-1");
            assertThat(row.getWorkspaceName()).isEqualTo("工作空间一");
        });
        assertThat(saved)
                .filteredOn(row -> "ManagedAgent".equals(row.getResourceKind()))
                .extracting(UserGroupResource::getResourceId, UserGroupResource::getResourceName)
                .containsExactly(org.assertj.core.groups.Tuple.tuple("agent-1", "Agent One"));
        assertThat(saved)
                .filteredOn(row -> "MemoryStore".equals(row.getResourceKind()))
                .extracting(UserGroupResource::getResourceId, UserGroupResource::getResourceName)
                .containsExactly(org.assertj.core.groups.Tuple.tuple("memory-id-1", "memory-one"));
        assertThat(saved)
                .filteredOn(row -> "KnowledgeBase".equals(row.getResourceKind()))
                .extracting(UserGroupResource::getResourceId, UserGroupResource::getResourceName)
                .containsExactly(org.assertj.core.groups.Tuple.tuple("kb-1", "Native Knowledge Base"));
        when(userGroupResourceRepository.findByUserGroupIdAndWorkspaceIdOrderByResourceKindAscResourceIdAsc("group-1", "ws-1"))
                .thenReturn(saved);
        assertThat(service.getUserGroupResources("group-1", "ws-1").getEffective()
                .getSelectedResources().getKnowledgeBaseIds()).containsExactly("kb-1");
        verifyNoInteractions(agentCoreApiService);
    }

    private static UpdateUserWorkspaceQuotaParam quotaParam(long limit) {
        UpdateUserWorkspaceQuotaParam param = new UpdateUserWorkspaceQuotaParam();
        UpdateUserWorkspaceQuotaParam.ResourceQuotaItem item =
                new UpdateUserWorkspaceQuotaParam.ResourceQuotaItem();
        item.setResourceType("ManagedAgent");
        item.setLimit(limit);
        param.setItems(List.of(item));
        return param;
    }

    private static UserExtraWorkspace workspace(String mode) {
        return UserExtraWorkspace.builder()
                .userId("user-1")
                .workspaceId("ws-1")
                .accessMode(mode)
                .build();
    }

    private static UserGroupWorkspace groupWorkspace(String mode) {
        return UserGroupWorkspace.builder()
                .userGroupId("group-1")
                .workspaceId("ws-1")
                .accessMode(mode)
                .build();
    }
}
