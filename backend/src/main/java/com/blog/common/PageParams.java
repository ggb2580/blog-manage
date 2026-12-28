package com.blog.common;

/**
 * 分页参数统一收敛：page 至少为 1，size 限定在 1~100。
 * MyBatis-Plus 在 size < 0 时会关闭分页把全表返回、size = 0 时返回空列表，
 * 直接透传外部参数既可能被用来一次拖走全部数据，也会让前端拿到"有总数但没记录"的异常结果。
 */
public final class PageParams {

    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;

    private PageParams() {
    }

    public static int page(Integer page) {
        return page == null || page < 1 ? 1 : page;
    }

    public static int size(Integer size) {
        if (size == null || size < 1) return DEFAULT_SIZE;
        return Math.min(size, MAX_SIZE);
    }
}
