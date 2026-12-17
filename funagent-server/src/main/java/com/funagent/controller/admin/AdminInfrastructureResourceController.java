package com.funagent.controller.admin;

import com.funagent.core.annotation.AdminAuth;
import com.funagent.dto.result.adminsettings.*;
import com.funagent.service.OssService;
import com.funagent.service.SlsLogClientService;
import com.funagent.service.VpcListService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "高级配置资源目录", description = "管理员只读查询系统账号当前地域的云资源；不创建或修改云资源")
@RestController
@RequestMapping("/system/settings/agent-advanced")
@RequiredArgsConstructor
@AdminAuth
public class AdminInfrastructureResourceController {
    private final OssService ossService;
    private final SlsLogClientService slsLogClientService;
    private final VpcListService vpcListService;

    @Operation(operationId = "listAgentAdvancedOssBuckets", summary = "查询当前地域 OSS Bucket")
    @GetMapping("/oss-buckets")
    public List<String> listOssBuckets() { return ossService.listBucketNames(); }

    @Operation(operationId = "listAgentAdvancedSlsProjects", summary = "查询当前地域 SLS 项目")
    @GetMapping("/sls-projects")
    public List<SlsProjectItemResult> listSlsProjects() { return slsLogClientService.listProjects(); }

    @Operation(operationId = "listAgentAdvancedSlsLogstores", summary = "查询 SLS 项目下的 Logstore")
    @GetMapping("/sls-logstores")
    public List<String> listSlsLogstores(@RequestParam String project) { return slsLogClientService.listLogstores(project); }

    @Operation(operationId = "listAgentAdvancedVpcs", summary = "查询当前地域 VPC")
    @GetMapping("/vpcs")
    public List<VpcItemResult> listVpcs() { return vpcListService.listVpcs(); }

    @Operation(operationId = "listAgentAdvancedVSwitches", summary = "查询 VPC 下的交换机")
    @GetMapping("/vswitches")
    public List<VSwitchItemResult> listVSwitches(@RequestParam String vpcId) { return vpcListService.listVSwitches(vpcId); }

    @Operation(operationId = "listAgentAdvancedSecurityGroups", summary = "查询 VPC 下的安全组")
    @GetMapping("/security-groups")
    public List<SecurityGroupItemResult> listSecurityGroups(@RequestParam String vpcId) { return vpcListService.listSecurityGroups(vpcId); }

    @Operation(operationId = "checkAgentAdvancedPublicNat", summary = "检查 VPC 是否存在可用公网 NAT 网关",
            description = "仅查询网关状态，不保证 SNAT 配置或实际公网连通性。")
    @GetMapping("/public-nat")
    public PublicNatCheckResult checkPublicNat(@RequestParam String vpcId) { return vpcListService.checkPublicNat(vpcId); }

    @Operation(operationId = "listAgentAdvancedNasMountTargets", summary = "查询 VPC 下的普通 NAS 挂载点",
            description = "不是 AgenticFS 接入点；AgenticFS 使用独立文件系统和接入点查询。")
    @GetMapping("/nas-mount-targets")
    public List<NasMountTargetResult> listNasMountTargets(@RequestParam String vpcId) { return vpcListService.listNasMountTargets(vpcId); }

    @Operation(operationId = "listAgentAdvancedAgenticFsFileSystems", summary = "查询当前地域 AgenticFS 文件系统")
    @GetMapping("/agenticfs-file-systems")
    public List<AgenticFsFileSystemResult> listAgenticFsFileSystems() { return vpcListService.listAgenticFsFileSystems(); }

    @Operation(operationId = "listAgentAdvancedAgenticFsAccessPoints", summary = "查询 AgenticFS 接入点候选",
            description = "按接入点状态、RAM 开关、所选 VPC 标记 selectable；不代替工作空间挂载授权校验。")
    @GetMapping("/agenticfs-access-points")
    public List<AgenticFsAccessPointResult> listAgenticFsAccessPoints(@RequestParam String fileSystemId, @RequestParam String vpcId) {
        return vpcListService.listAgenticFsAccessPoints(fileSystemId, vpcId);
    }
}
