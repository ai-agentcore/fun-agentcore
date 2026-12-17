package com.funagent.service.impl;

import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import com.funagent.core.utils.PasswordHasher;
import com.funagent.dto.params.agentcore.access.UpdateResourceGrantsParam;
import com.funagent.dto.params.agentcore.access.UpdateWorkspaceGrantsParam;
import com.funagent.dto.params.manageuser.BatchCreateUserItemParam;
import com.funagent.dto.params.manageuser.BatchCreateUserParam;
import com.funagent.dto.params.manageuser.CreateUserParam;
import com.funagent.dto.params.manageuser.UpdateUserBasicParam;
import com.funagent.dto.params.usergroup.CreateUserGroupParam;
import com.funagent.dto.result.common.PageResult;
import com.funagent.dto.result.task.CsvImportTaskResultPayload;
import com.funagent.dto.result.usermanager.BatchCreateUserFailureItem;
import com.funagent.dto.result.usermanager.BatchCreateUserResult;
import com.funagent.dto.result.usermanager.SimpleUserItemResult;
import com.funagent.dto.result.usermanager.UserDetailResult;
import com.funagent.dto.result.usermanager.UserListItemResult;
import com.funagent.entity.BackgroundTask;
import com.funagent.entity.User;
import com.funagent.entity.UserGroup;
import com.funagent.repository.AgentCoreResourceOwnershipRepository;
import com.funagent.repository.UserExtraResourceRepository;
import com.funagent.repository.UserExtraWorkspaceRepository;
import com.funagent.repository.UserGroupRepository;
import com.funagent.repository.UserRepository;
import com.funagent.repository.UserWorkspaceQuotaRepository;
import com.funagent.service.AgentCoreAccessControlService;
import com.funagent.service.BackgroundTaskService;
import com.funagent.service.UserManagerService;
import com.funagent.service.UserGroupService;
import com.funagent.task.BackgroundTaskConstants;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserManagerServiceImpl implements UserManagerService {

    private static final long MAX_CSV_SIZE_BYTES = 5L * 1024L * 1024L;

    private final UserRepository userRepository;
    private final UserGroupRepository userGroupRepository;
    private final UserExtraWorkspaceRepository workspaceRepository;
    private final UserExtraResourceRepository resourceRepository;
    private final UserWorkspaceQuotaRepository quotaRepository;
    private final AgentCoreResourceOwnershipRepository ownershipRepository;
    private final AgentCoreAccessControlService accessControlService;
    private final BackgroundTaskService backgroundTaskService;
    private final UserGroupService userGroupService;

    @Override
    @Transactional
    public UserDetailResult createUser(CreateUserParam param) {
        String username = requireText(param.getUsername(), "username");
        String email = requireText(param.getEmail(), "email");
        String groupId = requireGroup(param.getUserGroupId()).getId();
        assertUserIdentityAvailable(username, email, null);

        String password = StringUtils.hasText(param.getInitialPassword())
                ? param.getInitialPassword()
                : email;
        User user = userRepository.save(User.builder()
                .username(username)
                .email(email)
                .displayName(username)
                .passwordHash(PasswordHasher.hash(password))
                .userGroupId(groupId)
                .status(1)
                .build());
        initializeAccess(user.getId(), param);
        return toDetail(user);
    }

    private void initializeAccess(String userId, CreateUserParam param) {
        if (param.getWorkspaces() != null) {
            UpdateWorkspaceGrantsParam workspaceParam = new UpdateWorkspaceGrantsParam();
            workspaceParam.setWorkspaces(param.getWorkspaces());
            accessControlService.replaceUserWorkspaces(userId, workspaceParam);
        }
        validateUniqueWorkspaceIds(
                param.getResources() == null
                        ? Collections.emptyList()
                        : param.getResources().stream()
                                .map(UpdateResourceGrantsParam::getWorkspaceId)
                                .collect(Collectors.toList()),
                "resources");
        if (param.getResources() != null) {
            param.getResources().forEach(item -> accessControlService.replaceUserResources(userId, item));
        }
        validateUniqueWorkspaceIds(
                param.getQuotas() == null
                        ? Collections.emptyList()
                        : param.getQuotas().stream().map(item -> item.getWorkspaceId()).collect(Collectors.toList()),
                "quotas");
        if (param.getQuotas() != null) {
            param.getQuotas().forEach(item -> accessControlService.replaceUserWorkspaceQuota(
                    userId, item.getWorkspaceId(), item.toUpdateParam()));
        }
    }

    private static void validateUniqueWorkspaceIds(List<String> ids, String field) {
        Set<String> seen = new LinkedHashSet<>();
        for (String id : ids) {
            if (!StringUtils.hasText(id)) {
                throw new BusinessException(ErrorCode.INVALID_PARAMETER, field + ".workspaceId 不能为空");
            }
            String normalized = id.trim();
            if (!seen.add(normalized)) {
                throw new BusinessException(
                        ErrorCode.INVALID_PARAMETER, field + " 中 workspaceId 重复：" + normalized);
            }
        }
    }

    @Override
    @Transactional
    public BatchCreateUserResult batchCreateUsers(BatchCreateUserParam param) {
        List<BatchCreateUserItemParam> items = param == null || param.getUsers() == null
                ? Collections.emptyList()
                : param.getUsers();
        List<BatchCreateUserFailureItem> failures = new ArrayList<>();
        Set<String> batchEmails = new HashSet<>();
        Set<String> batchUsernames = new HashSet<>();
        int success = 0;
        for (BatchCreateUserItemParam item : items) {
            if (item == null) {
                failures.add(failure(null, null, "用户项不能为空"));
                continue;
            }
            String email = trim(item.getEmail());
            String username = trim(item.getUsername());
            String normalizedEmail = email.toLowerCase(Locale.ROOT);
            String normalizedUsername = username.toLowerCase(Locale.ROOT);
            if (!email.contains("@")) {
                failures.add(failure(email, username, "邮箱格式不正确"));
                continue;
            }
            if (!batchEmails.add(normalizedEmail)) {
                failures.add(failure(email, username, "同批次存在重复邮箱"));
                continue;
            }
            if (!batchUsernames.add(normalizedUsername)) {
                failures.add(failure(email, username, "同批次存在重复用户名"));
                continue;
            }
            try {
                String groupId = requireGroup(item.getUserGroupId()).getId();
                assertUserIdentityAvailable(username, email, null);
                String password = StringUtils.hasText(item.getInitialPassword())
                        ? item.getInitialPassword()
                        : email;
                userRepository.save(User.builder()
                        .username(username)
                        .email(email)
                        .displayName(username)
                        .passwordHash(PasswordHasher.hash(password))
                        .userGroupId(groupId)
                        .status(1)
                        .build());
                success++;
            } catch (BusinessException e) {
                failures.add(failure(email, username, e.getMessage()));
            }
        }
        return BatchCreateUserResult.builder()
                .failedUsers(failures)
                .totalRows(items.size())
                .successCount(success)
                .build();
    }

    @Override
    public String enqueueCsvUserImport(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "请上传 CSV 文件");
        }
        if (file.getSize() > MAX_CSV_SIZE_BYTES) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "CSV 文件不能超过 5 MB");
        }
        String filename = file.getOriginalFilename();
        if (StringUtils.hasText(filename) && !filename.toLowerCase(Locale.ROOT).endsWith(".csv")) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "仅支持 .csv 文件");
        }
        try {
            String text = new String(file.getBytes(), StandardCharsets.UTF_8);
            if (text.startsWith("\uFEFF")) {
                text = text.substring(1);
            }
            text = text.replace("\r\n", "\n").replace('\r', '\n');
            if (!StringUtils.hasText(text)) {
                throw new BusinessException(ErrorCode.INVALID_PARAMETER, "CSV 内容为空");
            }
            return backgroundTaskService.createPendingCsvImport(text);
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "无法读取上传文件");
        }
    }

    @Override
    public void runBatchImportJob(String jobId) {
        Optional<BackgroundTask> task = backgroundTaskService.findById(jobId);
        if (!task.isPresent()) {
            log.warn("CSV import task not found: {}", jobId);
            return;
        }
        if (BackgroundTaskConstants.STATUS_SUCCEEDED.equals(task.get().getStatus())
                || BackgroundTaskConstants.STATUS_FAILED.equals(task.get().getStatus())) {
            return;
        }
        try {
            backgroundTaskService.mergeUpdate(jobId, row -> {
                row.setStatus(BackgroundTaskConstants.STATUS_RUNNING);
                row.setPhase(BackgroundTaskConstants.PHASE_PARSING);
                row.setProgress(10);
                row.setMessage("开始导入");
            });
            BatchCreateUserResult result = importCsv(task.get().getPayloadText());
            String resultJson = backgroundTaskService.writeResultJson(CsvImportTaskResultPayload.builder()
                    .totalRows(result.getTotalRows())
                    .successCount(result.getSuccessCount())
                    .failedUsers(result.getFailedUsers())
                    .build());
            backgroundTaskService.mergeUpdate(jobId, row -> {
                row.setStatus(BackgroundTaskConstants.STATUS_SUCCEEDED);
                row.setPhase(BackgroundTaskConstants.PHASE_DONE);
                row.setProgress(100);
                row.setMessage("完成");
                row.setResultJson(resultJson);
            });
        } catch (Exception e) {
            log.error("CSV import failed: {}", jobId, e);
            backgroundTaskService.mergeUpdate(jobId, row -> {
                row.setStatus(BackgroundTaskConstants.STATUS_FAILED);
                row.setPhase(BackgroundTaskConstants.PHASE_DONE);
                row.setProgress(100);
                row.setMessage(e.getMessage() == null ? "导入失败" : e.getMessage());
            });
        }
    }

    private BatchCreateUserResult importCsv(String text) {
        List<List<String>> rows = parseCsv(text == null ? "" : text);
        if (rows.isEmpty()) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "CSV 内容为空");
        }
        Map<String, Integer> columns = new HashMap<>();
        for (int i = 0; i < rows.get(0).size(); i++) {
            String column = csvColumn(rows.get(0).get(i));
            if (columns.putIfAbsent(column, i) != null) {
                throw new BusinessException(ErrorCode.INVALID_PARAMETER, "CSV 列重复：" + column);
            }
        }
        for (String required : new String[] {"username", "email"}) {
            if (!columns.containsKey(required)) {
                throw new BusinessException(ErrorCode.INVALID_PARAMETER, "CSV 缺少列：" + required);
            }
        }
        boolean groupByName = columns.containsKey("usergroupname");
        if (groupByName == columns.containsKey("usergroupid")) {
            throw new BusinessException(
                    ErrorCode.INVALID_PARAMETER, "CSV 必须且只能包含用户组名称或 userGroupId 中的一列");
        }
        List<BatchCreateUserItemParam> users = new ArrayList<>();
        List<BatchCreateUserFailureItem> failures = new ArrayList<>();
        Map<String, String> groupIds = new HashMap<>();
        int totalRows = 0;
        for (int i = 1; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            if (row.stream().allMatch(value -> !StringUtils.hasText(value))) {
                continue;
            }
            totalRows++;
            BatchCreateUserItemParam item = new BatchCreateUserItemParam();
            item.setUsername(cell(row, columns.get("username")));
            item.setEmail(cell(row, columns.get("email")));
            Integer passwordColumn = columns.get("initialpassword");
            if (passwordColumn != null) {
                item.setInitialPassword(cell(row, passwordColumn));
            }
            try {
                if (row.size() > columns.size()) {
                    throw new BusinessException(ErrorCode.INVALID_PARAMETER, "字段数量超过表头列数");
                }
                if (!StringUtils.hasText(item.getUsername()) || item.getUsername().length() > 128) {
                    throw new BusinessException(ErrorCode.INVALID_PARAMETER, "用户名不能为空且不能超过 128 个字符");
                }
                if (!item.getEmail().contains("@") || item.getEmail().length() > 256) {
                    throw new BusinessException(ErrorCode.INVALID_PARAMETER, "邮箱格式不正确或超过 256 个字符");
                }
                if (item.getInitialPassword() != null && item.getInitialPassword().length() > 255) {
                    throw new BusinessException(ErrorCode.INVALID_PARAMETER, "初始密码不能超过 255 个字符");
                }
                String group = cell(row, columns.get(groupByName ? "usergroupname" : "usergroupid"));
                item.setUserGroupId(groupByName ? csvGroupId(group, groupIds) : group);
                users.add(item);
            } catch (BusinessException e) {
                failures.add(failure(item.getEmail(), item.getUsername(), "第 " + (i + 1) + " 行：" + e.getMessage()));
            }
        }
        BatchCreateUserParam param = new BatchCreateUserParam();
        param.setUsers(users);
        BatchCreateUserResult result = batchCreateUsers(param);
        failures.addAll(result.getFailedUsers());
        result.setFailedUsers(failures);
        result.setTotalRows(totalRows);
        return result;
    }

    private static String csvColumn(String value) {
        String column = value.trim().toLowerCase(Locale.ROOT);
        switch (column) {
            case "用户名": case "username": return "username";
            case "邮箱地址": case "email": return "email";
            case "用户组名称": case "usergroupname": return "usergroupname";
            case "usergroupid": return "usergroupid";
            case "初始密码": case "initialpassword": return "initialpassword";
            default:
                if (column.contains("工作空间") || column.contains("用户空间") || column.contains("workspace")) {
                    throw new BusinessException(ErrorCode.INVALID_PARAMETER, "CSV 不再支持工作空间列，请在工作空间授权中配置");
                }
                throw new BusinessException(ErrorCode.INVALID_PARAMETER, "CSV 不支持列：" + value.trim());
        }
    }

    private String csvGroupId(String name, Map<String, String> groupIds) {
        if (!StringUtils.hasText(name) || name.length() > 128) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "用户组名称不能为空且不能超过 128 个字符");
        }
        return groupIds.computeIfAbsent(name, key -> userGroupRepository.findByName(key)
                .map(UserGroup::getId)
                .orElseGet(() -> {
                    CreateUserGroupParam param = new CreateUserGroupParam();
                    param.setName(key);
                    // 仅创建本地组；工作空间、资源授权和配额由管理员另外配置。
                    return userGroupService.createUserGroup(param).getId();
                }));
    }

    private static List<List<String>> parseCsv(String text) {
        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch == '"') {
                if (quoted && i + 1 < text.length() && text.charAt(i + 1) == '"') {
                    cell.append('"');
                    i++;
                } else {
                    quoted = !quoted;
                }
            } else if (ch == ',' && !quoted) {
                row.add(cell.toString());
                cell.setLength(0);
            } else if (ch == '\n' && !quoted) {
                row.add(cell.toString());
                rows.add(row);
                row = new ArrayList<>();
                cell.setLength(0);
            } else {
                cell.append(ch);
            }
        }
        if (quoted) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "CSV 引号未闭合");
        }
        if (cell.length() > 0 || !row.isEmpty()) {
            row.add(cell.toString());
            rows.add(row);
        }
        return rows;
    }

    private static String cell(List<String> row, int index) {
        return index < row.size() ? row.get(index).trim() : "";
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<UserListItemResult> listUsers(
            String username, String email, Pageable pageable, Boolean ignored) {
        Page<User> page;
        if (StringUtils.hasText(username) && StringUtils.hasText(email)) {
            page = userRepository.findByUsernameContainingAndEmailContaining(
                    username.trim(), email.trim(), pageable);
        } else if (StringUtils.hasText(username)) {
            page = userRepository.findByUsernameContaining(username.trim(), pageable);
        } else if (StringUtils.hasText(email)) {
            page = userRepository.findByEmailContaining(email.trim(), pageable);
        } else {
            page = userRepository.findAllBy(pageable);
        }
        return new PageResult<UserListItemResult>().convertFrom(page, this::toListItem);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<SimpleUserItemResult> listSimpleUsers(Pageable pageable) {
        return new PageResult<SimpleUserItemResult>().convertFrom(
                userRepository.findAllBy(pageable),
                user -> SimpleUserItemResult.builder()
                        .id(user.getId())
                        .username(user.getUsername())
                        .email(user.getEmail())
                        .userGroupId(user.getUserGroupId())
                        .status(user.getStatus())
                        .lastLoginAt(user.getLastLoginAt())
                        .build());
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetailResult getUserDetail(String id) {
        return toDetail(requireUser(id));
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetailResult getUserByUsername(String username) {
        if (!StringUtils.hasText(username)) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "username 不能为空");
        }
        return toDetail(userRepository.findByUsername(username.trim())
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "User", username.trim())));
    }

    @Override
    @Transactional
    public UserDetailResult updateUserBasic(String id, UpdateUserBasicParam param) {
        User user = requireUser(id);
        if (param.getUsername() != null) {
            String username = requireText(param.getUsername(), "username");
            assertUserIdentityAvailable(username, user.getEmail(), id);
            user.setUsername(username);
        }
        if (param.getUserGroupId() != null) {
            user.setUserGroupId(requireGroup(param.getUserGroupId()).getId());
        }
        return toDetail(userRepository.save(user));
    }

    @Override
    @Transactional
    public void disableUser(String id) {
        setStatus(id, 0);
    }

    @Override
    @Transactional
    public void enableUser(String id) {
        setStatus(id, 1);
    }

    private void setStatus(String id, int status) {
        User user = requireUser(id);
        user.setStatus(status);
        userRepository.save(user);
    }

    @Override
    @Transactional
    public void deleteUser(String id) {
        User user = requireUser(id);
        ownershipRepository.deleteByUserId(id);
        quotaRepository.deleteByUserId(id);
        resourceRepository.deleteByUserId(id);
        workspaceRepository.deleteByUserId(id);
        userRepository.delete(user);
    }

    private User requireUser(String id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "User", id));
    }

    private UserGroup requireGroup(String id) {
        if (!StringUtils.hasText(id)) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "用户组为必填项");
        }
        return userGroupRepository.findById(id.trim())
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "UserGroup", id.trim()));
    }

    private void assertUserIdentityAvailable(String username, String email, String currentUserId) {
        userRepository.findByUsername(username)
                .filter(existing -> !existing.getId().equals(currentUserId))
                .ifPresent(existing -> {
                    throw new BusinessException(ErrorCode.CONFLICT, "用户名已存在");
                });
        userRepository.findByEmail(email)
                .filter(existing -> !existing.getId().equals(currentUserId))
                .ifPresent(existing -> {
                    throw new BusinessException(ErrorCode.CONFLICT, "邮箱已存在");
                });
    }

    private UserDetailResult toDetail(User user) {
        return UserDetailResult.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .userGroupId(user.getUserGroupId())
                .userGroupName(userGroupRepository.findById(user.getUserGroupId())
                        .map(UserGroup::getName)
                        .orElse(null))
                .status(user.getStatus() != null && user.getStatus() == 0 ? "DISABLED" : "ENABLED")
                .createAt(user.getCreateAt())
                .lastLoginAt(user.getLastLoginAt())
                .build();
    }

    private UserListItemResult toListItem(User user) {
        return UserListItemResult.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .userGroupId(user.getUserGroupId())
                .userGroupName(userGroupRepository.findById(user.getUserGroupId())
                        .map(UserGroup::getName)
                        .orElse(null))
                .status(user.getStatus() != null && user.getStatus() == 0 ? "DISABLED" : "ENABLED")
                .build();
    }

    private static BatchCreateUserFailureItem failure(String email, String username, String reason) {
        return BatchCreateUserFailureItem.builder()
                .email(email)
                .username(username)
                .reason(reason)
                .build();
    }

    private static String requireText(String value, String field) {
        if (!StringUtils.hasText(value)) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, field + " 不能为空");
        }
        return value.trim();
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
