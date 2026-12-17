package com.funagent.service.impl;

import com.funagent.dto.result.admin.AnnouncementItemResult;
import com.funagent.service.AnnouncementService;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class AnnouncementServiceImpl implements AnnouncementService {

    @Value("${funagent.announcement.external-url:}")
    private String externalAnnouncementUrl;

    @Override
    public List<AnnouncementItemResult> getAnnouncements() {
        // TODO: 调用外部接口获取公告；暂无则返回示例数据
        if (externalAnnouncementUrl != null && !externalAnnouncementUrl.trim().isEmpty()) {
            // 可在此使用 RestTemplate/WebClient 调用 externalAnnouncementUrl
        }
        return Arrays.asList(
                AnnouncementItemResult.builder()
                        .title("系统维护通知")
                        .message("系统将于本周六凌晨2:00-4:00进行例行维护，期间服务可能短暂中断。")
                        .publishTime("2025-02-24")
                        .build());
    }
}
