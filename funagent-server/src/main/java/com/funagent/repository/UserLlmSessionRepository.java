package com.funagent.repository;

import com.funagent.entity.UserLlmSession;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserLlmSessionRepository extends JpaRepository<UserLlmSession, String> {

    Optional<UserLlmSession> findByUserIdAndWorkspaceIdAndAgentIdAndSessionId(
            String userId, String workspaceId, String agentId, String sessionId);

    Optional<UserLlmSession> findByUserIdAndWorkspaceIdAndSessionId(
            String userId, String workspaceId, String sessionId);

    Page<UserLlmSession> findByUserIdAndWorkspaceIdAndAgentIdOrderByUpdatedAtDesc(
            String userId, String workspaceId, String agentId, Pageable pageable);

    @Query(
            value = "SELECT s.agent_id, MAX(s.agent_name), COUNT(*), MAX(s.updated_at) "
                    + "FROM user_llm_session s "
                    + "WHERE s.user_id = :userId AND s.workspace_id = :workspaceId "
                    + "GROUP BY s.agent_id ORDER BY MAX(s.updated_at) DESC",
            countQuery = "SELECT COUNT(*) FROM (SELECT s.agent_id FROM user_llm_session s "
                    + "WHERE s.user_id = :userId AND s.workspace_id = :workspaceId "
                    + "GROUP BY s.agent_id) grouped_sessions",
            nativeQuery = true)
    Page<Object[]> findAgentSessionSummaries(
            @Param("userId") String userId,
            @Param("workspaceId") String workspaceId,
            Pageable pageable);
}
