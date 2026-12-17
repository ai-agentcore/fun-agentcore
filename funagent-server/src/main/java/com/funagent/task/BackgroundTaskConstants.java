package com.funagent.task;

/** Discriminators and statuses for {@link com.funagent.entity.BackgroundTask}. */
public final class BackgroundTaskConstants {

    private BackgroundTaskConstants() {}

    public static final String TYPE_CSV_USER_IMPORT = "CSV_USER_IMPORT";

    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_RUNNING = "RUNNING";
    public static final String STATUS_SUCCEEDED = "SUCCEEDED";
    public static final String STATUS_FAILED = "FAILED";

    public static final String PHASE_QUEUED = "QUEUED";
    public static final String PHASE_PARSING = "PARSING";
    public static final String PHASE_IMPORTING_USERS = "IMPORTING_USERS";
    public static final String PHASE_DONE = "DONE";
}
