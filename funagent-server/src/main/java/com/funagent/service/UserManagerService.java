package com.funagent.service;

import com.funagent.dto.params.manageuser.BatchCreateUserParam;
import com.funagent.dto.params.manageuser.CreateUserParam;
import com.funagent.dto.params.manageuser.UpdateUserBasicParam;
import com.funagent.dto.result.common.PageResult;
import com.funagent.dto.result.usermanager.BatchCreateUserResult;
import com.funagent.dto.result.usermanager.SimpleUserItemResult;
import com.funagent.dto.result.usermanager.UserDetailResult;
import com.funagent.dto.result.usermanager.UserListItemResult;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

/** Local user management. AgentCore authorization and quota APIs are exposed separately. */
public interface UserManagerService {

    UserDetailResult createUser(CreateUserParam param);

    BatchCreateUserResult batchCreateUsers(BatchCreateUserParam param);

    String enqueueCsvUserImport(MultipartFile file);

    void runBatchImportJob(String jobId);

    PageResult<UserListItemResult> listUsers(
            String username, String email, Pageable pageable, Boolean includeResourcePermissions);

    PageResult<SimpleUserItemResult> listSimpleUsers(Pageable pageable);

    UserDetailResult getUserDetail(String id);

    UserDetailResult getUserByUsername(String username);

    UserDetailResult updateUserBasic(String id, UpdateUserBasicParam param);

    void disableUser(String id);

    void enableUser(String id);

    void deleteUser(String id);
}
