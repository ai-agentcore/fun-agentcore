package com.funagent.service;

import com.funagent.dto.params.usergroup.CreateUserGroupParam;
import com.funagent.dto.params.usergroup.QueryUserGroupParam;
import com.funagent.dto.params.usergroup.UpdateUserGroupBasicParam;
import com.funagent.dto.result.common.PageResult;
import com.funagent.dto.result.usergroup.UserGroupListItemResult;
import com.funagent.dto.result.usergroup.UserGroupResult;
import org.springframework.data.domain.Pageable;

/** Local user-group management. Workspace, resource and quota grants are managed separately. */
public interface UserGroupService {

    UserGroupResult createUserGroup(CreateUserGroupParam param);

    PageResult<UserGroupListItemResult> listUserGroups(QueryUserGroupParam param, Pageable pageable);

    UserGroupResult getUserGroup(String id);

    UserGroupResult getUserGroupByName(String name);

    UserGroupResult updateUserGroupBasic(String id, UpdateUserGroupBasicParam param);

    void deleteUserGroup(String id);
}
