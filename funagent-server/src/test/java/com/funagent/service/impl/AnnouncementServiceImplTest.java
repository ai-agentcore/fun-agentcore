package com.funagent.service.impl;

import static org.assertj.core.api.Assertions.assertThat;

import com.funagent.dto.result.admin.AnnouncementItemResult;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AnnouncementServiceImplTest {

    private AnnouncementServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AnnouncementServiceImpl();
        ReflectionTestUtils.setField(service, "externalAnnouncementUrl", "");
    }

    @Test
    void getAnnouncements_returnsNonEmptyList() {
        List<AnnouncementItemResult> result = service.getAnnouncements();

        assertThat(result).isNotNull().isNotEmpty();
        assertThat(result.get(0).getTitle()).isEqualTo("系统维护通知");
        assertThat(result.get(0).getMessage()).contains("例行维护");
        assertThat(result.get(0).getPublishTime()).isEqualTo("2025-02-24");
    }
}
