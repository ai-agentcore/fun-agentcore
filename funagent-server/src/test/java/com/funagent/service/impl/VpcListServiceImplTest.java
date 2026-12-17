package com.funagent.service.impl;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.aliyun.tea.TeaException;
import com.aliyun.tea.TeaModel;
import com.aliyun.vpc20160428.models.*;
import com.aliyun.ecs20140526.models.DescribeSecurityGroupsRequest;
import com.aliyun.ecs20140526.models.DescribeSecurityGroupsResponse;
import com.aliyun.nas20170626.models.*;
import com.funagent.client.InfrastructureClientFactory;
import com.funagent.core.exception.BusinessException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class VpcListServiceImplTest {
    VpcListServiceImpl service;
    InfrastructureClientFactory clients;
    com.aliyun.vpc20160428.Client vpc;
    com.aliyun.ecs20140526.Client ecs;
    com.aliyun.nas20170626.Client nas;

    @BeforeEach void setup() {
        clients = mock(InfrastructureClientFactory.class);
        vpc = mock(com.aliyun.vpc20160428.Client.class);
        ecs = mock(com.aliyun.ecs20140526.Client.class);
        nas = mock(com.aliyun.nas20170626.Client.class);
        when(clients.vpc()).thenReturn(vpc);
        when(clients.ecs()).thenReturn(ecs);
        when(clients.nas()).thenReturn(nas);
        when(clients.regionId()).thenReturn("cn-hangzhou");
        service = new VpcListServiceImpl(clients);
    }

    @Test void vpcPagesAdvanceEvenWhenUpstreamReturnsLessThanRequested() throws Exception {
        when(vpc.describeVpcsWithOptions(any(), any())).thenAnswer(call -> {
            var query = call.getArgument(0, DescribeVpcsRequest.class);
            assertThat(query.getPageSize()).isEqualTo(50);
            assertThat(query.getRegionId()).isEqualTo("cn-hangzhou");
            return response(Map.of("TotalCount", 2, "Vpcs", Map.of("Vpc", List.of(
                    Map.of("VpcId", query.getPageNumber() == 1 ? "a" : "b", "VpcName", "name", "CidrBlock", "10.0.0.0/8", "Status", "Available")))), new DescribeVpcsResponse());
        });
        var result = service.listVpcs();
        assertThat(result).extracting("vpcId").containsExactly("a", "b");
        assertThat(result.get(0).getVpcName()).isEqualTo("name");
        verify(vpc, times(2)).describeVpcsWithOptions(any(), any());
    }

    @Test void repeatedUpstreamPageIsRejectedRatherThanReturningDuplicatesOrLooping() throws Exception {
        when(vpc.describeVpcsWithOptions(any(), any())).thenReturn(response(
                Map.of("TotalCount", 2, "Vpcs", Map.of("Vpc", List.of(Map.of("VpcId", "a")))), new DescribeVpcsResponse()));
        assertThatThrownBy(service::listVpcs).isInstanceOf(BusinessException.class).hasMessageContaining("分页");
    }

    @Test void noTotalCountUsesShortPageTermination() throws Exception {
        when(vpc.describeVpcsWithOptions(any(), any())).thenReturn(response(
                Map.of("Vpcs", Map.of("Vpc", List.of(Map.of("VpcId", "a")))), new DescribeVpcsResponse()));
        assertThat(service.listVpcs()).hasSize(1);
        verify(vpc).describeVpcsWithOptions(any(), any());
    }

    @Test void vSwitchAndSecurityGroupFiltersAndFieldsSurviveSdkMapping() throws Exception {
        when(vpc.describeVSwitchesWithOptions(any(), any())).thenAnswer(call -> {
            var query = call.getArgument(0, DescribeVSwitchesRequest.class);
            assertThat(query.getVpcId()).isEqualTo("vpc");
            assertThat(query.getRegionId()).isEqualTo("cn-hangzhou");
            assertThat(query.getPageNumber()).isEqualTo(1);
            assertThat(query.getPageSize()).isEqualTo(50);
            return response(Map.of("TotalCount", 1, "VSwitches", Map.of("VSwitch", List.of(Map.of(
                    "VSwitchId", "switch", "VSwitchName", "switch-name", "VpcId", "vpc", "ZoneId", "zone", "AvailableIpAddressCount", 42)))), new DescribeVSwitchesResponse());
        });
        when(ecs.describeSecurityGroupsWithOptions(any(), any())).thenAnswer(call -> {
            var query = call.getArgument(0, DescribeSecurityGroupsRequest.class);
            assertThat(query.getVpcId()).isEqualTo("vpc");
            assertThat(query.getRegionId()).isEqualTo("cn-hangzhou");
            assertThat(query.getPageSize()).isEqualTo(50);
            return response(Map.of("TotalCount", 1, "SecurityGroups", Map.of("SecurityGroup", List.of(Map.of(
                    "SecurityGroupId", "sg", "SecurityGroupName", "sg-name", "VpcId", "vpc", "ServiceManaged", false)))), new DescribeSecurityGroupsResponse());
        });
        assertThat(service.listVSwitches(" vpc ").get(0).getAvailableIpAddressCount()).isEqualTo(42L);
        assertThat(service.listSecurityGroups("vpc").get(0).getServiceManaged()).isFalse();
    }

    @Test void natRequiresAvailableInternetGateway() throws Exception {
        when(vpc.describeNatGatewaysWithOptions(any(), any())).thenAnswer(call -> {
            assertThat(call.getArgument(0, DescribeNatGatewaysRequest.class).getVpcId()).isEqualTo("vpc");
            return response(Map.of("TotalCount", 2, "NatGateways", Map.of("NatGateway", List.of(
                    Map.of("NatGatewayId", "private", "Status", "Available", "NetworkType", "intranet"),
                    Map.of("NatGatewayId", "public", "Status", "Available", "NetworkType", "internet")))), new DescribeNatGatewaysResponse());
        });
        assertThat(service.checkPublicNat("vpc").getHasPublicNat()).isTrue();
    }

    @Test void agenticFsSelectorFiltersStorageTypeAndRegion() throws Exception {
        when(nas.describeFileSystemsWithOptions(any(), any())).thenAnswer(call -> {
            var query = call.getArgument(0, DescribeFileSystemsRequest.class);
            assertThat(query.getFileSystemType()).isEqualTo("standard");
            assertThat(query.getPageSize()).isEqualTo(100);
            return response(Map.of("TotalCount", 3, "FileSystems", Map.of("FileSystem", List.of(
                    Map.of("FileSystemId", "agentic", "StorageType", "Agentic", "RegionId", "cn-hangzhou"),
                    Map.of("FileSystemId", "normal", "StorageType", "Capacity"),
                    Map.of("FileSystemId", "other-region", "StorageType", "Agentic", "RegionId", "cn-beijing")))), new DescribeFileSystemsResponse());
        });
        assertThat(service.listAgenticFsFileSystems()).extracting("fileSystemId").containsExactly("agentic");
    }

    private Map<String, Object> accessPoint(String id, String vpc, boolean ram, String status) {
        return Map.of("AccessPointId", id, "FileSystemId", "fs", "AgenticSpaceId", "space",
                "DomainName", id + ".nas.example.com", "VpcId", vpc, "EnabledRam", ram, "Status", status);
    }

    @Test void accessPointsUseTokenPagingAndExposeWhyCandidatesCannotBeSelected() throws Exception {
        when(nas.listAccessPointsWithOptions(any(), any())).thenAnswer(call -> {
            var query = call.getArgument(0, ListAccessPointsRequest.class);
            assertThat(query.getFileSystemId()).isEqualTo("fs");
            assertThat(query.getMaxResults()).isEqualTo(100);
            return response(query.getNextToken() == null
                    ? Map.of("AccessPoints", List.of(accessPoint("ok", "vpc", true, "active")), "NextToken", "next")
                    : Map.of("AccessPoints", List.of(accessPoint("wrong-vpc", "other", true, "active"),
                            accessPoint("no-ram", "vpc", false, "active"), accessPoint("pending", "vpc", true, "pending"))), new ListAccessPointsResponse());
        });
        var result = service.listAgenticFsAccessPoints("fs", "vpc");
        assertThat(result).hasSize(4);
        assertThat(result).extracting("selectable").containsExactly(true, false, false, false);
        assertThat(result.get(1).getUnavailableReason()).contains("VPC");
        assertThat(result.get(2).getUnavailableReason()).contains("RAM");
        verify(nas, times(2)).listAccessPointsWithOptions(any(), any());
    }

    @Test void ordinaryNasMountsAreNotPresentedAsAgenticSpaceAccessPoints() throws Exception {
        when(nas.listAccessPointsWithOptions(any(), any())).thenReturn(response(
                Map.of("AccessPoints", List.of(Map.of("AccessPointId", "ordinary", "FileSystemId", "fs", "DomainName", "normal.nas.example.com"))), new ListAccessPointsResponse()));
        assertThat(service.listAgenticFsAccessPoints("fs", "vpc")).isEmpty();
    }

    @Test void accessPointRepeatedTokenIsRejected() throws Exception {
        when(nas.listAccessPointsWithOptions(any(), any())).thenReturn(response(
                Map.of("AccessPoints", List.of(), "NextToken", "same"), new ListAccessPointsResponse()));
        assertThatThrownBy(() -> service.listAgenticFsAccessPoints("fs", "vpc")).isInstanceOf(BusinessException.class);
        verify(nas, times(2)).listAccessPointsWithOptions(any(), any());
    }

    @Test void nasMountsFilterVpcAndPermitFileSystemsWithoutOrdinaryMounts() throws Exception {
        when(nas.describeFileSystemsWithOptions(any(), any())).thenReturn(response(
                Map.of("TotalCount", 2, "FileSystems", Map.of("FileSystem", List.of(Map.of("FileSystemId", "empty"),
                        Map.of("FileSystemId", "mounted", "MountTargets", Map.of("MountTarget", List.of(
                                Map.of("VpcId", "vpc", "MountTargetDomain", "matched"),
                                Map.of("VpcId", "other", "MountTargetDomain", "foreign"))))))), new DescribeFileSystemsResponse()));
        assertThat(service.listNasMountTargets("vpc")).extracting("mountTargetDomain").containsExactly("matched");
    }

    @Test void blankFiltersAreRejectedBeforeNetwork() {
        assertThatThrownBy(() -> service.listVSwitches(" ")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.listSecurityGroups(" ")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.listNasMountTargets(" ")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.listAgenticFsAccessPoints("fs", " ")).isInstanceOf(BusinessException.class);
        verifyNoInteractions(clients);
    }

    @Test void upstreamErrorRemainsTheOriginalException() throws Exception {
        var error = new TeaException(Map.of("code", "Forbidden.RAM", "message", "original permission detail", "data", Map.of("statusCode", 403, "RequestId", "request-id")));
        when(vpc.describeVpcsWithOptions(any(), any())).thenThrow(error);
        assertThatThrownBy(service::listVpcs).isSameAs(error);
    }

    private static <T extends TeaModel> T response(Map<String, ?> body, T response) throws Exception {
        return TeaModel.build(Map.of("statusCode", 200, "body", body), response);
    }
}
