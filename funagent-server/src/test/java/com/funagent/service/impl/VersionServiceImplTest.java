package com.funagent.service.impl;

import static org.assertj.core.api.Assertions.assertThat;

import com.funagent.dto.result.admin.VersionResult;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class VersionServiceImplTest {

    private final VersionServiceImpl service = new VersionServiceImpl();

    @Test
    void getVersion_readsVersionsJsonAndReturnsListSortedByReleaseTimeDesc() {
        List<VersionResult> list = service.getVersion();

        assertThat(list).isNotEmpty();
        VersionResult first = list.get(0);
        assertThat(first.getVersion()).isEqualTo("0.0.9");
        assertThat(first.getReleaseDate()).isNotBlank();
        assertThat(first.getReleaseTime()).isEqualTo(1794268800000L);
        assertThat(first.getReleaseNotes()).containsExactly("若干 UI 优化", "若干功能增强");
    }
}
