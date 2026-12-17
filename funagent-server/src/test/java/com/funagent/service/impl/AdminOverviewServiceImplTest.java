package com.funagent.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.aliyun.agentcore20260804.models.ListWorkspacesResponse;
import com.aliyun.agentcore20260804.models.ListWorkspacesResponseBody;
import com.funagent.dto.result.admin.AdminOverviewResult;
import com.funagent.repository.UserGroupRepository;
import com.funagent.repository.UserRepository;
import com.funagent.service.AgentCoreApiService;
import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AdminOverviewServiceImplTest {

    @Mock
    private UserGroupRepository userGroupRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AgentCoreApiService agentCoreApiService;

    private AdminOverviewServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AdminOverviewServiceImpl(userGroupRepository, userRepository, agentCoreApiService);
    }

    @Test
    @DisplayName("getOverview returns correct stats from all repositories")
    void getOverview_returnsOverviewResult() {
        when(userGroupRepository.count()).thenReturn(5L);
        when(userRepository.count()).thenReturn(10L);
        when(userRepository.countByStatus(1)).thenReturn(8L);
        when(agentCoreApiService.listWorkspaces(any())).thenReturn(
                workspaceResponse(4, "page-2", "Initialized", "Initializing"),
                workspaceResponse(4, null, "Initialized", "Deleting"));

        AdminOverviewResult result = service.getOverview();

        assertThat(result).isNotNull();
        assertThat(result.getTotalUserGroups()).isEqualTo(5L);
        assertThat(result.getTotalUsers()).isEqualTo(10L);
        assertThat(result.getActiveUsers()).isEqualTo(8L);
        assertThat(result.getTotalWorkspaces()).isEqualTo(4L);
        assertThat(result.getEnabledWorkspaces()).isEqualTo(2L);
    }

    @Test
    @DisplayName("getOverview when no groups returns zero totalUserGroups")
    void getOverview_whenNoGroups_returnsZeroUserGroups() {
        when(userGroupRepository.count()).thenReturn(0L);
        when(userRepository.count()).thenReturn(0L);
        when(userRepository.countByStatus(1)).thenReturn(0L);
        when(agentCoreApiService.listWorkspaces(any())).thenReturn(
                workspaceResponse(0, null));

        AdminOverviewResult result = service.getOverview();

        assertThat(result.getTotalUserGroups()).isEqualTo(0L);
        assertThat(result.getTotalWorkspaces()).isEqualTo(0L);
        assertThat(result.getEnabledWorkspaces()).isEqualTo(0L);
    }

    private static ListWorkspacesResponse workspaceResponse(
            int totalCount, String nextToken, String... statuses) {
        java.util.List<ListWorkspacesResponseBody.ListWorkspacesResponseBodyItems> items =
                statuses.length == 0
                        ? Collections.emptyList()
                        : Arrays.stream(statuses)
                                .map(status -> new ListWorkspacesResponseBody
                                        .ListWorkspacesResponseBodyItems()
                                        .setStatus(status))
                                .collect(java.util.stream.Collectors.toList());
        return new ListWorkspacesResponse().setBody(new ListWorkspacesResponseBody()
                .setTotalCount(totalCount)
                .setNextToken(nextToken)
                .setItems(items));
    }
}
