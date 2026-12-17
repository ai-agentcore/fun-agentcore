package com.funagent.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.funagent.core.exception.BusinessException;
import com.funagent.dto.params.adminsettings.UpdateAgentAdvancedSettingsParam;
import com.funagent.dto.result.adminsettings.AgentNetworkOption;
import com.funagent.dto.result.adminsettings.AgentOssMountOption;
import com.funagent.dto.result.adminsettings.AgentOssMountPoint;
import com.funagent.dto.result.adminsettings.AgentSlsLoggingOption;
import com.funagent.dto.result.adminsettings.AgenticFsMountOption;
import com.funagent.dto.result.adminsettings.AgenticFsMountPoint;
import com.funagent.entity.WebProperties;
import com.funagent.repository.WebPropertiesRepository;
import com.funagent.support.enums.AgentAdvancedSettingType;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AgentAdvancedSettingsServiceImplTest {

    private final WebPropertiesRepository repository = mock(WebPropertiesRepository.class);
    private final Map<String, WebProperties> store = new HashMap<>();
    private AgentAdvancedSettingsServiceImpl service;

    @BeforeEach
    void setUp() {
        when(repository.findById(any(String.class)))
                .thenAnswer(invocation -> Optional.ofNullable(store.get(invocation.getArgument(0))));
        when(repository.save(any(WebProperties.class))).thenAnswer(invocation -> {
            WebProperties entity = invocation.getArgument(0);
            store.put(entity.getProK(), entity);
            return entity;
        });
        service = new AgentAdvancedSettingsServiceImpl(repository, new ObjectMapper());
    }

    @Test
    void updateAndGet_shouldKeepSettingsIsolatedByWorkspaceAndAgentType() {
        UpdateAgentAdvancedSettingsParam custom = new UpdateAgentAdvancedSettingsParam();
        custom.setNetworkOptions(List.of(AgentNetworkOption.builder()
                .name("内外网")
                .accessInternet(true)
                .accessVpc(true)
                .build()));
        custom.setLoggingOptions(List.of(AgentSlsLoggingOption.builder()
                .name("应用日志")
                .project("project-a")
                .logstore("agent-log")
                .build()));
        custom.setOssMountOptions(List.of(AgentOssMountOption.builder()
                .name("数据目录")
                .mounts(List.of(AgentOssMountPoint.builder()
                        .bucketName("bucket-a")
                        .path("data")
                        .mountPath("/mnt/data")
                        .readOnly(true)
                        .build()))
                .build()));
        custom.setAgenticFsMountOptions(List.of(AgenticFsMountOption.builder()
                .name("共享目录")
                .mounts(List.of(AgenticFsMountPoint.builder()
                        .server("agenticfs.example")
                        .path("shared")
                        .mountPath("/mnt/shared")
                        .readOnly(false)
                        .build()))
                .build()));

        var updated = service.updateSettings(
                "ws-1", AgentAdvancedSettingType.CUSTOM_AGENT, custom);

        assertThat(updated.getWorkspaceId()).isEqualTo("ws-1");
        assertThat(updated.getAgentType()).isEqualTo("CustomAgent");
        assertThat(updated.getNetworkOptions()).singleElement().satisfies(option -> {
            assertThat(option.getId()).isNotBlank();
            assertThat(option.getAccessInternet()).isTrue();
            assertThat(option.getAccessVpc()).isTrue();
        });
        assertThat(updated.getLoggingOptions()).singleElement().satisfies(option ->
                assertThat(option.getProject()).isEqualTo("project-a"));
        assertThat(updated.getOssMountOptions()).singleElement().satisfies(option ->
                assertThat(option.getMounts()).singleElement().satisfies(mount ->
                        assertThat(mount.getPath()).isEqualTo("data")));
        assertThat(updated.getAgenticFsMountOptions()).hasSize(1);

        assertThat(service.getSettings("ws-1", AgentAdvancedSettingType.CUSTOM_AGENT))
                .usingRecursiveComparison()
                .isEqualTo(updated);
        assertThat(service.getSettings("ws-2", AgentAdvancedSettingType.CUSTOM_AGENT)
                        .getNetworkOptions())
                .isEmpty();
        assertThat(service.getSettings("ws-1", AgentAdvancedSettingType.MANAGED_AGENT)
                        .getNetworkOptions())
                .isEmpty();
    }

    @Test
    void updateManagedAgent_shouldRejectLoggingOptions() {
        UpdateAgentAdvancedSettingsParam param = new UpdateAgentAdvancedSettingsParam();
        param.setLoggingOptions(List.of(AgentSlsLoggingOption.builder()
                .name("日志")
                .project("project")
                .logstore("logstore")
                .build()));

        assertThatThrownBy(() -> service.updateSettings(
                        "ws-1", AgentAdvancedSettingType.MANAGED_AGENT, param))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("ManagedAgent");
    }
}
