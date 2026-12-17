package com.funagent.service.impl;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import lombok.Data;

/** versions.json 单条记录，用于反序列化 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
class VersionJsonEntry {

    private String version;
    private Long releaseTime;
    private List<String> releaseNotes;
}
