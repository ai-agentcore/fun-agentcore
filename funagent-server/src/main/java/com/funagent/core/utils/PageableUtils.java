package com.funagent.core.utils;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * 分页工具。统一约定：请求参数为 pageNumber（从 1 开始）、pageSize；内部与 Spring Data 的 0-based 页码转换。
 */
public final class PageableUtils {

    private PageableUtils() {}

    /**
     * 使用 1-based 的 pageNumber 和 pageSize 创建 Pageable。
     *
     * @param pageNumber 页码，从 1 开始
     * @param pageSize   每页条数
     */
    public static Pageable of(int pageNumber, int pageSize) {
        int safePage = pageNumber < 1 ? 1 : pageNumber;
        int safeSize = pageSize < 1 ? 10 : pageSize;
        return PageRequest.of(safePage - 1, safeSize);
    }

    /**
     * 使用 1-based 的 pageNumber、pageSize 和排序创建 Pageable。
     */
    public static Pageable of(int pageNumber, int pageSize, Sort sort) {
        int safePage = pageNumber < 1 ? 1 : pageNumber;
        int safeSize = pageSize < 1 ? 10 : pageSize;
        return PageRequest.of(safePage - 1, safeSize, sort);
    }
}
