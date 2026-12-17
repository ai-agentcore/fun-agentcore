package com.funagent.service.impl;

import com.aliyun.openservices.log.Client;
import com.aliyun.openservices.log.common.Project;
import com.funagent.client.SlsLogClientFactory;
import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import com.funagent.dto.result.adminsettings.SlsProjectItemResult;
import com.funagent.service.SlsLogClientService;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
@Slf4j
public class SlsLogClientServiceImpl implements SlsLogClientService {
    private static final int PAGE_SIZE = 100;
    private final SlsLogClientFactory clientFactory;

    @Override
    public List<SlsProjectItemResult> listProjects() {
        Client client = requireClient();
        String region = clientFactory.resolveRegionId();
        List<SlsProjectItemResult> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        int offset = 0;
        try {
            while (true) {
                var response = client.ListProject("", offset, PAGE_SIZE);
                List<Project> page = response.getProjects();
                if (page == null) throw new IllegalStateException("Invalid SLS project response");
                for (Project project : page) {
                    if (!seen.add(project.getProjectName())) {
                        throw new IllegalStateException("SLS project pagination did not advance");
                    }
                    if (region.equals(project.getRegion())) {
                        result.add(SlsProjectItemResult.builder()
                                .projectName(project.getProjectName())
                                .description(project.getProjectDesc())
                                .region(project.getRegion()).build());
                    }
                }
                offset += page.size();
                if (offset >= response.getTotal()) break;
                if (page.isEmpty()) throw new IllegalStateException("Incomplete SLS project response");
            }
            return result;
        } catch (Exception e) {
            log.warn("SLS project listing failed", e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "查询 SLS 项目失败，请检查访问权限和地域配置");
        }
    }

    @Override
    public List<String> listLogstores(String projectName) {
        if (!StringUtils.hasText(projectName)) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "project 不能为空");
        }
        Client client = requireClient();
        List<String> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        int offset = 0;
        try {
            while (true) {
                var response = client.ListLogStores(projectName.trim(), offset, PAGE_SIZE);
                List<String> page = response.GetLogStores();
                if (page == null) throw new IllegalStateException("Invalid SLS Logstore response");
                for (String name : page) {
                    if (!seen.add(name)) throw new IllegalStateException("SLS Logstore pagination did not advance");
                    result.add(name);
                }
                offset += page.size();
                if (offset >= response.GetTotal()) break;
                if (page.isEmpty()) throw new IllegalStateException("Incomplete SLS Logstore response");
            }
            return result;
        } catch (Exception e) {
            log.warn("SLS Logstore listing failed", e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "查询 Logstore 失败，请检查项目名称和访问权限");
        }
    }

    private Client requireClient() {
        Client client = clientFactory.getClient(null);
        if (client == null) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "请先在系统设置中配置访问密钥");
        }
        return client;
    }
}
