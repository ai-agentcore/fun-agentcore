package com.funagent.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.funagent.entity.AgentCoreResourceOwnership;
import com.funagent.entity.UserExtraResource;
import com.funagent.repository.AgentCoreResourceOwnershipRepository;
import com.funagent.repository.UserExtraResourceRepository;
import com.funagent.support.enums.AgentCoreResourceType;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AgentCoreResourceRegistrationServiceTest {

    @Mock private AgentCoreResourceOwnershipRepository ownershipRepository;
    @Mock private UserExtraResourceRepository userExtraResourceRepository;

    @InjectMocks private AgentCoreResourceRegistrationService service;

    @Test
    void selectedWorkspaceRecordsOwnershipAndDirectGrantInLocalWriter() {
        when(ownershipRepository.findByWorkspaceIdAndResourceTypeAndResourceId(
                        "ws-1", "ManagedAgent", "agent-1"))
                .thenReturn(Optional.empty());
        when(userExtraResourceRepository
                        .existsByUserIdAndWorkspaceIdAndResourceKindAndResourceId(
                                "user-1", "ws-1", "ManagedAgent", "agent-1"))
                .thenReturn(false);

        service.recordCreatedResource(
                "user-1",
                "ws-1",
                "Workspace One",
                AgentCoreResourceType.MANAGED_AGENT,
                "agent-1",
                "Agent One",
                true);

        ArgumentCaptor<AgentCoreResourceOwnership> ownershipCaptor =
                ArgumentCaptor.forClass(AgentCoreResourceOwnership.class);
        verify(ownershipRepository).save(ownershipCaptor.capture());
        assertThat(ownershipCaptor.getValue().getResourceId()).isEqualTo("agent-1");
        assertThat(ownershipCaptor.getValue().getResourceName()).isEqualTo("Agent One");

        ArgumentCaptor<UserExtraResource> grantCaptor =
                ArgumentCaptor.forClass(UserExtraResource.class);
        verify(userExtraResourceRepository).save(grantCaptor.capture());
        assertThat(grantCaptor.getValue().getWorkspaceName()).isEqualTo("Workspace One");
        assertThat(grantCaptor.getValue().getResourceId()).isEqualTo("agent-1");
    }

    @Test
    void allWorkspaceDoesNotCreateRedundantDirectGrant() {
        when(ownershipRepository.findByWorkspaceIdAndResourceTypeAndResourceId(
                        "ws-1", "ManagedAgent", "agent-1"))
                .thenReturn(Optional.empty());

        service.recordCreatedResource(
                "user-1",
                "ws-1",
                "Workspace One",
                AgentCoreResourceType.MANAGED_AGENT,
                "agent-1",
                "Agent One",
                false);

        verify(ownershipRepository).save(any(AgentCoreResourceOwnership.class));
        verify(userExtraResourceRepository, never()).save(any(UserExtraResource.class));
    }
}
