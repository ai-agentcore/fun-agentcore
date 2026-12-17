package com.funagent.service;

import java.util.List;

/** Read-only OSS catalog for administrator resource selectors. */
public interface OssService {
    List<String> listBucketNames();
}
