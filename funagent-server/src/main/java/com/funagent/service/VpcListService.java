package com.funagent.service;

import com.funagent.dto.result.adminsettings.*;
import java.util.List;

/** Read-only VPC/ECS/NAS catalogs, using the system credentials and region. */
public interface VpcListService {
    List<VpcItemResult> listVpcs();
    List<VSwitchItemResult> listVSwitches(String vpcId);
    List<SecurityGroupItemResult> listSecurityGroups(String vpcId);
    PublicNatCheckResult checkPublicNat(String vpcId);
    List<NasMountTargetResult> listNasMountTargets(String vpcId);
    List<AgenticFsFileSystemResult> listAgenticFsFileSystems();
    List<AgenticFsAccessPointResult> listAgenticFsAccessPoints(String fileSystemId, String vpcId);
}
