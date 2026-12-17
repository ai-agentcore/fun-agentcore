package com.funagent.service.impl;

import com.aliyun.ecs20140526.models.DescribeSecurityGroupsRequest;
import com.aliyun.nas20170626.models.*;
import com.aliyun.nas20170626.models.DescribeFileSystemsResponseBody.DescribeFileSystemsResponseBodyFileSystemsFileSystem;
import com.aliyun.teautil.models.RuntimeOptions;
import com.aliyun.vpc20160428.models.*;
import com.funagent.client.InfrastructureClientFactory;
import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import com.funagent.dto.result.adminsettings.*;
import com.funagent.service.VpcListService;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class VpcListServiceImpl implements VpcListService {
    private final InfrastructureClientFactory clients;

    @Override
    public List<VpcItemResult> listVpcs() {
        var client = clients.vpc();
        return pages(page -> {
            var body = client.describeVpcsWithOptions(new DescribeVpcsRequest()
                    .setRegionId(clients.regionId()).setPageSize(50).setPageNumber(page), runtime()).getBody();
            return new ResourcePage<>(body.getVpcs().getVpc(), body.getTotalCount());
        }, DescribeVpcsResponseBody.DescribeVpcsResponseBodyVpcsVpc::getVpcId, "DescribeVpcs", 50).stream()
                .map(item -> VpcItemResult.builder().vpcId(item.getVpcId()).vpcName(item.getVpcName())
                        .cidrBlock(item.getCidrBlock()).status(item.getStatus()).build()).toList();
    }

    @Override
    public List<VSwitchItemResult> listVSwitches(String vpcId) {
        String vpc = required(vpcId, "vpcId");
        var client = clients.vpc();
        return pages(page -> {
            var body = client.describeVSwitchesWithOptions(new DescribeVSwitchesRequest().setVpcId(vpc)
                    .setRegionId(clients.regionId()).setPageSize(50).setPageNumber(page), runtime()).getBody();
            return new ResourcePage<>(body.getVSwitches().getVSwitch(), body.getTotalCount());
        }, DescribeVSwitchesResponseBody.DescribeVSwitchesResponseBodyVSwitchesVSwitch::getVSwitchId,
                "DescribeVSwitches", 50).stream()
                .map(item -> VSwitchItemResult.builder().vswitchId(item.getVSwitchId()).vswitchName(item.getVSwitchName())
                        .vpcId(item.getVpcId()).cidrBlock(item.getCidrBlock()).zoneId(item.getZoneId())
                        .status(item.getStatus()).availableIpAddressCount(item.getAvailableIpAddressCount()).build()).toList();
    }

    @Override
    public List<SecurityGroupItemResult> listSecurityGroups(String vpcId) {
        String vpc = required(vpcId, "vpcId");
        var client = clients.ecs();
        return pages(page -> {
            var body = client.describeSecurityGroupsWithOptions(new DescribeSecurityGroupsRequest().setVpcId(vpc)
                    .setRegionId(clients.regionId()).setPageSize(50).setPageNumber(page), runtime()).getBody();
            return new ResourcePage<>(body.getSecurityGroups().getSecurityGroup(), body.getTotalCount());
        }, com.aliyun.ecs20140526.models.DescribeSecurityGroupsResponseBody
                .DescribeSecurityGroupsResponseBodySecurityGroupsSecurityGroup::getSecurityGroupId,
                "DescribeSecurityGroups", 50).stream()
                .map(item -> SecurityGroupItemResult.builder().securityGroupId(item.getSecurityGroupId())
                        .securityGroupName(item.getSecurityGroupName()).description(item.getDescription())
                        .vpcId(item.getVpcId()).securityGroupType(item.getSecurityGroupType())
                        .serviceManaged(item.getServiceManaged()).build()).toList();
    }

    @Override
    public PublicNatCheckResult checkPublicNat(String vpcId) {
        String vpc = required(vpcId, "vpcId");
        var client = clients.vpc();
        boolean available = pages(page -> {
            var body = client.describeNatGatewaysWithOptions(new DescribeNatGatewaysRequest().setVpcId(vpc)
                    .setRegionId(clients.regionId()).setPageSize(50).setPageNumber(page), runtime()).getBody();
            return new ResourcePage<>(body.getNatGateways().getNatGateway(), body.getTotalCount());
        }, DescribeNatGatewaysResponseBody.DescribeNatGatewaysResponseBodyNatGatewaysNatGateway::getNatGatewayId,
                "DescribeNatGateways", 50).stream()
                .anyMatch(item -> "Available".equalsIgnoreCase(item.getStatus())
                        && "internet".equalsIgnoreCase(item.getNetworkType()));
        return PublicNatCheckResult.builder().hasPublicNat(available).build();
    }

    @Override
    public List<NasMountTargetResult> listNasMountTargets(String vpcId) {
        String vpc = required(vpcId, "vpcId");
        List<NasMountTargetResult> result = new ArrayList<>();
        for (var fs : fileSystems(null)) {
            if (fs.getMountTargets() == null) continue;
            for (var target : fs.getMountTargets().getMountTarget()) {
                if (!vpc.equals(target.getVpcId())) continue;
                result.add(NasMountTargetResult.builder().fileSystemId(fs.getFileSystemId())
                        .mountTargetDomain(target.getMountTargetDomain()).vpcId(target.getVpcId())
                        .status(target.getStatus()).networkType(target.getNetworkType()).build());
            }
        }
        return result;
    }

    @Override
    public List<AgenticFsFileSystemResult> listAgenticFsFileSystems() {
        String region = clients.regionId();
        return fileSystems("standard").stream().filter(item -> "Agentic".equals(item.getStorageType()))
                .filter(item -> !StringUtils.hasText(item.getRegionId()) || region.equals(item.getRegionId()))
                .map(item -> AgenticFsFileSystemResult.builder().fileSystemId(item.getFileSystemId())
                        .description(item.getDescription()).regionId(region).zoneId(item.getZoneId())
                        .storageType(item.getStorageType()).protocolType(item.getProtocolType())
                        .status(item.getStatus()).build()).toList();
    }

    @Override
    @SneakyThrows
    public List<AgenticFsAccessPointResult> listAgenticFsAccessPoints(String fileSystemId, String vpcId) {
        String fs = required(fileSystemId, "fileSystemId");
        String vpc = required(vpcId, "vpcId");
        var client = clients.nas();
        var query = new ListAccessPointsRequest().setFileSystemId(fs).setMaxResults(100);
        Set<String> tokens = new HashSet<>();
        Set<String> ids = new HashSet<>();
        List<AgenticFsAccessPointResult> result = new ArrayList<>();
        do {
            var body = client.listAccessPointsWithOptions(query, runtime()).getBody();
            for (var item : body.getAccessPoints()) {
                if (!fs.equals(item.getFileSystemId()) || !StringUtils.hasText(item.getAgenticSpaceId())
                        || !StringUtils.hasText(item.getDomainName())) continue;
                if (!StringUtils.hasText(item.getAccessPointId()) || !ids.add(item.getAccessPointId())) {
                    throw invalidResponse("ListAccessPoints");
                }
                boolean ram = Boolean.TRUE.equals(item.getEnabledRam());
                String reason = !"active".equalsIgnoreCase(item.getStatus()) ? "接入点状态不可用"
                        : !ram ? "接入点未开启 RAM 认证"
                        : !vpc.equals(item.getVpcId()) ? "接入点 VPC 与所选 VPC 不一致" : null;
                result.add(AgenticFsAccessPointResult.builder().accessPointId(item.getAccessPointId())
                        .accessPointName(item.getAccessPointName()).fileSystemId(fs).agenticSpaceId(item.getAgenticSpaceId())
                        .domainName(item.getDomainName()).vpcId(item.getVpcId()).vSwitchId(item.getVSwitchId())
                        .status(item.getStatus()).enabledRam(ram).selectable(reason == null).unavailableReason(reason).build());
            }
            String token = body.getNextToken();
            if (!StringUtils.hasText(token)) break;
            if (!tokens.add(token)) throw invalidResponse("ListAccessPoints");
            query.setNextToken(token);
        } while (true);
        return result;
    }

    private List<DescribeFileSystemsResponseBodyFileSystemsFileSystem> fileSystems(String type) {
        var client = clients.nas();
        return pages(page -> {
            var body = client.describeFileSystemsWithOptions(new DescribeFileSystemsRequest()
                    .setFileSystemType(type).setPageSize(100).setPageNumber(page), runtime()).getBody();
            return new ResourcePage<>(body.getFileSystems().getFileSystem(), body.getTotalCount());
        }, DescribeFileSystemsResponseBodyFileSystemsFileSystem::getFileSystemId, "DescribeFileSystems", 100);
    }

    private record ResourcePage<T>(List<T> items, Number totalCount) {}
    @FunctionalInterface
    private interface PageLoader<T> { ResourcePage<T> load(int page) throws Exception; }

    @SneakyThrows
    private static <T> List<T> pages(PageLoader<T> loader, Function<T, String> identity, String operation, int pageSize) {
        Set<String> seen = new HashSet<>();
        List<T> result = new ArrayList<>();
        for (int page = 1; ; page++) {
            var response = loader.load(page);
            var batch = response.items();
            for (T item : batch) {
                String id = identity.apply(item);
                if (!StringUtils.hasText(id) || !seen.add(id)) throw invalidResponse(operation);
                result.add(item);
            }
            Number total = response.totalCount();
            if (total != null ? result.size() >= total.longValue() : batch.size() < pageSize) break;
            if (batch.isEmpty()) throw invalidResponse(operation);
        }
        return result;
    }

    private static RuntimeOptions runtime() { return new RuntimeOptions().setAutoretry(false); }

    private static String required(String value, String name) {
        if (!StringUtils.hasText(value)) throw new BusinessException(ErrorCode.INVALID_PARAMETER, name + " 不能为空");
        return value.trim();
    }

    private static BusinessException invalidResponse(String operation) {
        return new BusinessException(ErrorCode.INTERNAL_ERROR, "云资源列表响应无效或分页未推进：" + operation);
    }
}
