package com.funagent.service.impl;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.aliyun.sdk.service.oss2.OSSClient;
import com.aliyun.sdk.service.oss2.models.*;
import com.aliyun.openservices.log.Client;
import com.aliyun.openservices.log.common.Project;
import com.aliyun.openservices.log.response.ListLogStoresResponse;
import com.aliyun.openservices.log.response.ListProjectResponse;
import com.funagent.client.OssClientFactory;
import com.funagent.client.SlsLogClientFactory;
import com.funagent.core.exception.BusinessException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class InfrastructureCatalogServiceTest {
    private ListBucketsResult bucketPage(List<BucketSummary> buckets, boolean truncated, String next) {
        ListBucketsResult result = mock(ListBucketsResult.class);
        when(result.buckets()).thenReturn(buckets);
        when(result.isTruncated()).thenReturn(truncated);
        when(result.nextMarker()).thenReturn(next);
        return result;
    }

    @Test
    void ossReadsAllPagesAndOnlyExposesCurrentRegion() {
        OssClientFactory factory = mock(OssClientFactory.class);
        OSSClient client = mock(OSSClient.class);
        when(factory.getClient()).thenReturn(client);
        when(factory.resolveRegionId()).thenReturn("cn-hangzhou");
        var foreign = bucketPage(List.of(BucketSummary.newBuilder().name("foreign").location("oss-cn-beijing").build()), true, "next");
        var local = bucketPage(List.of(BucketSummary.newBuilder().name("local").location("oss-cn-hangzhou").build()), false, null);
        when(client.listBuckets(any())).thenReturn(foreign, local);
        assertThat(new OssServiceImpl(factory).listBucketNames()).containsExactly("local");
        var requests = ArgumentCaptor.forClass(ListBucketsRequest.class);
        verify(client, times(2)).listBuckets(requests.capture());
        assertThat(requests.getAllValues().get(1).marker()).isEqualTo("next");
    }

    @Test
    void ossRepeatedMarkerIsAnErrorNotAPartialSuccess() {
        OssClientFactory factory = mock(OssClientFactory.class);
        OSSClient client = mock(OSSClient.class);
        when(factory.getClient()).thenReturn(client);
        when(factory.resolveRegionId()).thenReturn("cn-hangzhou");
        var page = bucketPage(List.of(), true, "same");
        when(client.listBuckets(any())).thenReturn(page);
        assertThatThrownBy(() -> new OssServiceImpl(factory).listBucketNames()).isInstanceOf(BusinessException.class);
        verify(client, times(2)).listBuckets(any());
    }

    @Test
    void unconfiguredOssDoesNotPretendTheAccountIsEmpty() {
        assertThatThrownBy(() -> new OssServiceImpl(mock(OssClientFactory.class)).listBucketNames())
                .isInstanceOf(BusinessException.class).hasMessageContaining("访问密钥");
    }

    @Test
    void slsContinuesPastForeignProjectsAndPastAShortPageWhenTotalSaysMore() throws Exception {
        SlsLogClientFactory factory = mock(SlsLogClientFactory.class);
        Client client = mock(Client.class);
        when(factory.getClient(null)).thenReturn(client);
        when(factory.resolveRegionId()).thenReturn("cn-hangzhou");
        Project foreign = new Project(); foreign.setProjectName("foreign"); foreign.setRegion("cn-beijing");
        Project local = new Project(); local.setProjectName("local"); local.setRegion("cn-hangzhou");
        when(client.ListProject("", 0, 100)).thenReturn(new ListProjectResponse(Map.of(), 2, 1, List.of(foreign)));
        when(client.ListProject("", 1, 100)).thenReturn(new ListProjectResponse(Map.of(), 2, 1, List.of(local)));
        assertThat(new SlsLogClientServiceImpl(factory).listProjects())
                .extracting("projectName").containsExactly("local");
    }

    @Test
    void slsLogstoresUseTheRequestedProjectAndAllOffsets() throws Exception {
        SlsLogClientFactory factory = mock(SlsLogClientFactory.class);
        Client client = mock(Client.class);
        when(factory.getClient(null)).thenReturn(client);
        var first = new ListLogStoresResponse(Map.of()); first.SetLogStores(List.of("a")); first.SetTotal(2);
        var second = new ListLogStoresResponse(Map.of()); second.SetLogStores(List.of("b")); second.SetTotal(2);
        when(client.ListLogStores("logs", 0, 100)).thenReturn(first);
        when(client.ListLogStores("logs", 1, 100)).thenReturn(second);
        assertThat(new SlsLogClientServiceImpl(factory).listLogstores(" logs ")).containsExactly("a", "b");
    }

    @Test
    void slsRejectsBlankProjectsBeforeCallingCloud() {
        SlsLogClientFactory factory = mock(SlsLogClientFactory.class);
        assertThatThrownBy(() -> new SlsLogClientServiceImpl(factory).listLogstores(" "))
                .isInstanceOf(BusinessException.class).hasMessageContaining("project");
        verifyNoInteractions(factory);
    }
}
