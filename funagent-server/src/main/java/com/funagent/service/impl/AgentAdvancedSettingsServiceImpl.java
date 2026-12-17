package com.funagent.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import com.funagent.dto.params.adminsettings.UpdateAgentAdvancedSettingsParam;
import com.funagent.dto.result.adminsettings.AgentAdvancedSettingsResult;
import com.funagent.dto.result.adminsettings.AgentNetworkOption;
import com.funagent.dto.result.adminsettings.AgentOssMountOption;
import com.funagent.dto.result.adminsettings.AgentOssMountPoint;
import com.funagent.dto.result.adminsettings.AgentSlsLoggingOption;
import com.funagent.dto.result.adminsettings.AgenticFsMountOption;
import com.funagent.dto.result.adminsettings.AgenticFsMountPoint;
import com.funagent.entity.WebProperties;
import com.funagent.repository.WebPropertiesRepository;
import com.funagent.service.AgentAdvancedSettingsService;
import com.funagent.support.enums.AgentAdvancedSettingType;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Slf4j
@Service
@RequiredArgsConstructor
public class AgentAdvancedSettingsServiceImpl implements AgentAdvancedSettingsService {

    static final String PROPERTY_PREFIX = "AGENTCORE_AGENT_SETTINGS:";
    private static final int MAX_WORKSPACE_ID_LENGTH = 128;

    private final WebPropertiesRepository webPropertiesRepository;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional(readOnly = true)
    public AgentAdvancedSettingsResult getSettings(
            String workspaceId, AgentAdvancedSettingType agentType) {
        String normalizedWorkspaceId = requireWorkspaceId(workspaceId);
        AgentAdvancedSettingsResult stored = webPropertiesRepository
                .findById(propertyKey(normalizedWorkspaceId, agentType))
                .map(WebProperties::getProV)
                .filter(StringUtils::hasText)
                .map(value -> deserialize(value, normalizedWorkspaceId, agentType))
                .orElseGet(() -> emptySettings(normalizedWorkspaceId, agentType));
        return normalizeResult(normalizedWorkspaceId, agentType, stored);
    }

    @Override
    @Transactional
    public AgentAdvancedSettingsResult updateSettings(
            String workspaceId,
            AgentAdvancedSettingType agentType,
            UpdateAgentAdvancedSettingsParam param) {
        String normalizedWorkspaceId = requireWorkspaceId(workspaceId);
        if (param == null) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "请求体不能为空");
        }
        if (!agentType.loggingSupported()
                && param.getLoggingOptions() != null
                && !param.getLoggingOptions().isEmpty()) {
            throw new BusinessException(
                    ErrorCode.INVALID_PARAMETER, "ManagedAgent 当前不支持 SLS 日志预配置");
        }

        AgentAdvancedSettingsResult normalized = normalizeResult(
                normalizedWorkspaceId,
                agentType,
                AgentAdvancedSettingsResult.builder()
                        .networkOptions(param.getNetworkOptions())
                        .loggingOptions(param.getLoggingOptions())
                        .ossMountOptions(param.getOssMountOptions())
                        .agenticFsMountOptions(param.getAgenticFsMountOptions())
                        .build());
        save(propertyKey(normalizedWorkspaceId, agentType), normalized);
        return normalized;
    }

    private AgentAdvancedSettingsResult deserialize(
            String value, String workspaceId, AgentAdvancedSettingType agentType) {
        try {
            return objectMapper.readValue(value, AgentAdvancedSettingsResult.class);
        } catch (Exception e) {
            log.warn(
                    "Failed to parse AgentCore agent settings for workspaceId={}, agentType={}",
                    workspaceId,
                    agentType.value(),
                    e);
            return emptySettings(workspaceId, agentType);
        }
    }

    private void save(String key, AgentAdvancedSettingsResult settings) {
        try {
            saveOrDeleteProperty(key, objectMapper.writeValueAsString(settings));
        } catch (Exception e) {
            log.error("Failed to serialize AgentCore agent settings key={}", key, e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "保存 Agent 高级配置失败");
        }
    }

    private AgentAdvancedSettingsResult normalizeResult(
            String workspaceId,
            AgentAdvancedSettingType agentType,
            AgentAdvancedSettingsResult source) {
        return AgentAdvancedSettingsResult.builder()
                .workspaceId(workspaceId)
                .agentType(agentType.value())
                .networkOptions(normalizeOptions(
                        source == null ? null : source.getNetworkOptions(),
                        "networkOptions",
                        this::normalizeNetworkOption))
                .loggingOptions(agentType.loggingSupported()
                        ? normalizeOptions(
                                source == null ? null : source.getLoggingOptions(),
                                "loggingOptions",
                                this::normalizeLoggingOption)
                        : Collections.emptyList())
                .ossMountOptions(normalizeOptions(
                        source == null ? null : source.getOssMountOptions(),
                        "ossMountOptions",
                        this::normalizeOssMountOption))
                .agenticFsMountOptions(normalizeOptions(
                        source == null ? null : source.getAgenticFsMountOptions(),
                        "agenticFsMountOptions",
                        this::normalizeAgenticFsMountOption))
                .build();
    }

    private <T> List<T> normalizeOptions(
            List<T> options, String fieldName, Function<T, T> normalizer) {
        if (options == null || options.isEmpty()) {
            return Collections.emptyList();
        }
        List<T> normalized = new ArrayList<>(options.size());
        Set<String> ids = new HashSet<>();
        for (T option : options) {
            if (option == null) {
                throw new BusinessException(ErrorCode.INVALID_PARAMETER, fieldName + " 不能包含空项");
            }
            T item = normalizer.apply(option);
            String id = optionId(item);
            if (!ids.add(id)) {
                throw new BusinessException(
                        ErrorCode.INVALID_PARAMETER, fieldName + " 包含重复 ID：" + id);
            }
            normalized.add(item);
        }
        return normalized;
    }

    private AgentNetworkOption normalizeNetworkOption(AgentNetworkOption option) {
        return AgentNetworkOption.builder()
                .id(normalizeId(option.getId()))
                .name(requireText(option.getName(), "networkOptions.name"))
                .accessInternet(Boolean.TRUE.equals(option.getAccessInternet()))
                .accessVpc(Boolean.TRUE.equals(option.getAccessVpc()))
                .build();
    }

    private AgentSlsLoggingOption normalizeLoggingOption(AgentSlsLoggingOption option) {
        return AgentSlsLoggingOption.builder()
                .id(normalizeId(option.getId()))
                .name(requireText(option.getName(), "loggingOptions.name"))
                .project(requireText(option.getProject(), "loggingOptions.project"))
                .logstore(requireText(option.getLogstore(), "loggingOptions.logstore"))
                .build();
    }

    private AgentOssMountOption normalizeOssMountOption(AgentOssMountOption option) {
        List<AgentOssMountPoint> mounts = option.getMounts();
        if (mounts == null || mounts.isEmpty()) {
            throw new BusinessException(
                    ErrorCode.INVALID_PARAMETER, "ossMountOptions.mounts 至少包含一个挂载点");
        }
        List<AgentOssMountPoint> normalizedMounts = new ArrayList<>(mounts.size());
        for (AgentOssMountPoint mount : mounts) {
            if (mount == null) {
                throw new BusinessException(
                        ErrorCode.INVALID_PARAMETER, "ossMountOptions.mounts 不能包含空项");
            }
            normalizedMounts.add(AgentOssMountPoint.builder()
                    .bucketName(requireText(mount.getBucketName(), "ossMountOptions.mounts.bucketName"))
                    .path(normalizePath(mount.getPath()))
                    .mountPath(requireText(mount.getMountPath(), "ossMountOptions.mounts.mountPath"))
                    .readOnly(Boolean.TRUE.equals(mount.getReadOnly()))
                    .build());
        }
        return AgentOssMountOption.builder()
                .id(normalizeId(option.getId()))
                .name(requireText(option.getName(), "ossMountOptions.name"))
                .mounts(normalizedMounts)
                .build();
    }

    private AgenticFsMountOption normalizeAgenticFsMountOption(AgenticFsMountOption option) {
        List<AgenticFsMountPoint> mounts = option.getMounts();
        if (mounts == null || mounts.isEmpty()) {
            throw new BusinessException(
                    ErrorCode.INVALID_PARAMETER, "agenticFsMountOptions.mounts 至少包含一个挂载点");
        }
        List<AgenticFsMountPoint> normalizedMounts = new ArrayList<>(mounts.size());
        for (AgenticFsMountPoint mount : mounts) {
            if (mount == null) {
                throw new BusinessException(
                        ErrorCode.INVALID_PARAMETER, "agenticFsMountOptions.mounts 不能包含空项");
            }
            normalizedMounts.add(AgenticFsMountPoint.builder()
                    .server(requireText(mount.getServer(), "agenticFsMountOptions.mounts.server"))
                    .path(normalizePath(mount.getPath()))
                    .mountPath(requireText(mount.getMountPath(), "agenticFsMountOptions.mounts.mountPath"))
                    .readOnly(Boolean.TRUE.equals(mount.getReadOnly()))
                    .build());
        }
        return AgenticFsMountOption.builder()
                .id(normalizeId(option.getId()))
                .name(requireText(option.getName(), "agenticFsMountOptions.name"))
                .mounts(normalizedMounts)
                .build();
    }

    private String optionId(Object option) {
        if (option instanceof AgentNetworkOption) {
            return ((AgentNetworkOption) option).getId();
        }
        if (option instanceof AgentSlsLoggingOption) {
            return ((AgentSlsLoggingOption) option).getId();
        }
        if (option instanceof AgentOssMountOption) {
            return ((AgentOssMountOption) option).getId();
        }
        return ((AgenticFsMountOption) option).getId();
    }

    private AgentAdvancedSettingsResult emptySettings(
            String workspaceId, AgentAdvancedSettingType agentType) {
        return AgentAdvancedSettingsResult.builder()
                .workspaceId(workspaceId)
                .agentType(agentType.value())
                .networkOptions(Collections.emptyList())
                .loggingOptions(Collections.emptyList())
                .ossMountOptions(Collections.emptyList())
                .agenticFsMountOptions(Collections.emptyList())
                .build();
    }

    private String propertyKey(String workspaceId, AgentAdvancedSettingType agentType) {
        return PROPERTY_PREFIX + workspaceId + ":" + agentType.value();
    }

    private String requireWorkspaceId(String workspaceId) {
        String normalized = requireText(workspaceId, "workspaceId");
        if (normalized.length() > MAX_WORKSPACE_ID_LENGTH) {
            throw new BusinessException(
                    ErrorCode.INVALID_PARAMETER,
                    "workspaceId 长度不能超过 " + MAX_WORKSPACE_ID_LENGTH);
        }
        return normalized;
    }

    private String requireText(String value, String fieldName) {
        if (!StringUtils.hasText(value)) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, fieldName + " 不能为空");
        }
        return value.trim();
    }

    private String normalizeId(String id) {
        return StringUtils.hasText(id) ? id.trim() : UUID.randomUUID().toString();
    }

    private String normalizePath(String path) {
        return StringUtils.hasText(path) ? path.trim() : "/";
    }

    private void saveOrDeleteProperty(String key, String value) {
        if (!StringUtils.hasText(value)) {
            webPropertiesRepository.findById(key)
                    .ifPresent(existing -> webPropertiesRepository.deleteById(existing.getProK()));
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        webPropertiesRepository.findById(key)
                .map(existing -> {
                    existing.setProV(value);
                    existing.setUpdatedAt(now);
                    return webPropertiesRepository.save(existing);
                })
                .orElseGet(() -> webPropertiesRepository.save(WebProperties.builder()
                        .proK(key).proV(value).createdAt(now).updatedAt(now).build()));
    }
}
