package com.funagent.core.utils;

import cn.hutool.core.lang.ObjectId;

public class IdGenerator {

    private static final String ADMINISTRATOR_PREFIX = "admin-";

    public static String genAdministratorId() {
        return ADMINISTRATOR_PREFIX + ObjectId.next();
    }
}
