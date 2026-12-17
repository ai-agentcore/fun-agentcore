package com.funagent.service;

/** Resolves FunAgent-managed execution roles from deployment-level account settings. */
public interface AgentCoreExecutionRoleService {

    /** AgentCore console default role used by code-based CustomAgent runtimes. */
    String resolveDefaultCustomAgentRoleArn();

    /** AgentCore console default role used by managed MCP templates. */
    String resolveDefaultMcpRoleArn();
}
