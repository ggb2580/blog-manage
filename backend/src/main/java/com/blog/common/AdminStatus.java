package com.blog.common;

import java.util.Set;

/** 后台审核状态枚举与筛选校验，避免非法 status 参数静默返回空列表 */
public final class AdminStatus {

    public static final Set<String> REVIEW = Set.of("pending", "approved", "rejected");

    private AdminStatus() {}

    /** 空值表示不过滤；其余值必须是合法审核状态 */
    public static String validateReview(String status) {
        if (status == null || status.isEmpty()) return null;
        if (!REVIEW.contains(status)) {
            throw new IllegalArgumentException("无效的状态筛选：" + status);
        }
        return status;
    }
}
