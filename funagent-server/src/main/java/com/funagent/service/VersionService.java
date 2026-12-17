package com.funagent.service;

import com.funagent.dto.result.admin.VersionResult;
import java.util.List;

public interface VersionService {

    /**
     * 读取 versions.json，按 releaseTime 倒序返回版本列表。
     */
    List<VersionResult> getVersion();
}
