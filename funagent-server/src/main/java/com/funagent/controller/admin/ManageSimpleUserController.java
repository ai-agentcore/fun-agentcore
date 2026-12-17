package com.funagent.controller.admin;

import com.funagent.core.annotation.AdminAuth;
import com.funagent.core.utils.PageableUtils;
import com.funagent.dto.result.common.PageResult;
import com.funagent.dto.result.usermanager.SimpleUserItemResult;
import com.funagent.service.UserManagerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "简要用户列表", description = "供添加成员等场景使用，仅返回 id、username、email、userGroupId、status、lastLoginAt")
@RestController
@RequestMapping("/manage/simple-users")
@RequiredArgsConstructor
@AdminAuth
public class ManageSimpleUserController {

    private final UserManagerService userManagerService;

    @Operation(summary = "简要用户列表", description = "分页返回简要用户信息，不含配额与资源")
    @GetMapping
    public PageResult<SimpleUserItemResult> listSimpleUsers(
            @Parameter(description = "页码，从 1 开始") @RequestParam(name = "pageNumber", required = false, defaultValue = "1") Integer pageNumber,
            @Parameter(description = "每页条数") @RequestParam(name = "pageSize", required = false, defaultValue = "10") Integer pageSize) {
        return userManagerService.listSimpleUsers(PageableUtils.of(pageNumber, pageSize));
    }
}
