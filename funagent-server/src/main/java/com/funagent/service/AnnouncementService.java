package com.funagent.service;

import com.funagent.dto.result.admin.AnnouncementItemResult;
import java.util.List;

public interface AnnouncementService {

    /**
     * 从外部接口获取最新公告列表
     */
    List<AnnouncementItemResult> getAnnouncements();
}
