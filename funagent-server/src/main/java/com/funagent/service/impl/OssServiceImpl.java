package com.funagent.service.impl;

import com.aliyun.sdk.service.oss2.OSSClient;
import com.aliyun.sdk.service.oss2.models.ListBucketsRequest;
import com.aliyun.sdk.service.oss2.models.ListBucketsResult;
import com.funagent.client.OssClientFactory;
import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import com.funagent.service.OssService;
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
public class OssServiceImpl implements OssService {
    private final OssClientFactory clientFactory;

    @Override
    public List<String> listBucketNames() {
        OSSClient client = clientFactory.getClient();
        if (client == null) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "请先在系统设置中配置访问密钥");
        }
        String location = "oss-" + clientFactory.resolveRegionId();
        List<String> names = new ArrayList<>();
        Set<String> markers = new HashSet<>();
        String marker = null;
        try {
            do {
                var request = ListBucketsRequest.newBuilder().maxKeys(500L);
                if (marker != null) request.marker(marker);
                ListBucketsResult page = client.listBuckets(request.build());
                if (page == null || page.buckets() == null) {
                    throw new IllegalStateException("Invalid OSS bucket response");
                }
                page.buckets().stream()
                        .filter(bucket -> location.equals(bucket.location()))
                        .map(bucket -> bucket.name())
                        .filter(StringUtils::hasText)
                        .forEach(names::add);
                if (!Boolean.TRUE.equals(page.isTruncated())) break;
                marker = page.nextMarker();
                if (!StringUtils.hasText(marker) || !markers.add(marker)) {
                    throw new IllegalStateException("OSS bucket pagination did not advance");
                }
            } while (true);
            return names.stream().distinct().sorted().toList();
        } catch (Exception e) {
            log.warn("OSS bucket listing failed", e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "查询 OSS Bucket 列表失败，请检查访问权限和地域配置");
        }
    }
}
