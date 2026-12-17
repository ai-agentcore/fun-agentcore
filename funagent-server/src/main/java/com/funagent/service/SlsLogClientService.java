package com.funagent.service;

import com.funagent.dto.result.adminsettings.SlsProjectItemResult;
import java.util.List;

/** Read-only SLS project and Logstore selectors. Does not provision logging resources. */
public interface SlsLogClientService {
    List<SlsProjectItemResult> listProjects();
    List<String> listLogstores(String projectName);
}
