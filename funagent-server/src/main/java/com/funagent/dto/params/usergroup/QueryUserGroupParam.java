package com.funagent.dto.params.usergroup;

import lombok.Data;

@Data
public class QueryUserGroupParam {

    /** 按名称模糊查询 */
    private String name;

    /** 按描述模糊查询 */
    private String description;

}
