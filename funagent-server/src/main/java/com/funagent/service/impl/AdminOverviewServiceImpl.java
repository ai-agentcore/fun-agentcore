package com.funagent.service.impl;

import com.aliyun.agentcore20260804.models.ListWorkspacesRequest;
import com.aliyun.agentcore20260804.models.ListWorkspacesResponseBody;
import com.funagent.dto.result.admin.AdminOverviewResult;
import com.funagent.repository.UserGroupRepository;
import com.funagent.repository.UserRepository;
import com.funagent.service.AgentCoreApiService;
import com.funagent.service.AdminOverviewService;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class AdminOverviewServiceImpl implements AdminOverviewService {

    private static final int WORKSPACE_PAGE_SIZE = 100;
    private static final String ENABLED_WORKSPACE_STATUS = "Initialized";

    private final UserGroupRepository userGroupRepository;
    private final UserRepository userRepository;
    private final AgentCoreApiService agentCoreApiService;

    @Override
    public AdminOverviewResult getOverview() {
        long totalUsers = userRepository.count();
        long activeUsers = userRepository.countByStatus(1);
        long totalUserGroups = userGroupRepository.count();
        WorkspaceStats workspaceStats = queryWorkspaceStats();
        return AdminOverviewResult.builder()
                .totalUsers(totalUsers)
                .activeUsers(activeUsers)
                .totalWorkspaces(workspaceStats.total)
                .enabledWorkspaces(workspaceStats.enabled)
                .totalUserGroups(totalUserGroups)
                .build();
    }

    private WorkspaceStats queryWorkspaceStats() {
        long fetchedCount = 0L;
        long enabledCount = 0L;
        Long reportedTotal = null;
        String nextToken = null;
        Set<String> consumedTokens = new HashSet<>();

        do {
            ListWorkspacesRequest request = new ListWorkspacesRequest()
                    .setMaxResults(WORKSPACE_PAGE_SIZE)
                    .setNextToken(nextToken);
            ListWorkspacesResponseBody body = agentCoreApiService.listWorkspaces(request).getBody();
            if (body == null) {
                break;
            }
            if (reportedTotal == null && body.getTotalCount() != null) {
                reportedTotal = body.getTotalCount().longValue();
            }
            List<ListWorkspacesResponseBody.ListWorkspacesResponseBodyItems> items = body.getItems();
            if (items != null) {
                fetchedCount += items.size();
                enabledCount += items.stream()
                        .filter(item -> item != null
                                && ENABLED_WORKSPACE_STATUS.equalsIgnoreCase(item.getStatus()))
                        .count();
            }
            nextToken = body.getNextToken();
            if (StringUtils.hasText(nextToken) && !consumedTokens.add(nextToken)) {
                break;
            }
        } while (StringUtils.hasText(nextToken));

        return new WorkspaceStats(reportedTotal != null ? reportedTotal : fetchedCount, enabledCount);
    }

    private static final class WorkspaceStats {
        private final long total;
        private final long enabled;

        private WorkspaceStats(long total, long enabled) {
            this.total = total;
            this.enabled = enabled;
        }
    }
}
