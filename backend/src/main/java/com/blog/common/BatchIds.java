package com.blog.common;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 批量操作 ID 列表归一化：拒绝空列表与超过 100 条的请求，过滤 null 并去重（保持原顺序）。
 * 避免 null 进入 SQL 的 IN (...)，也避免重复 ID 导致同一条记录被反复更新/删除。
 */
public final class BatchIds {

    public static final int MAX_SIZE = 100;

    private BatchIds() {
    }

    public static List<Long> normalize(List<Long> ids, String noun) {
        if (ids == null || ids.isEmpty()) {
            throw new IllegalArgumentException("请选择要处理的" + noun);
        }
        if (ids.size() > MAX_SIZE) {
            throw new IllegalArgumentException("单次最多处理 " + MAX_SIZE + " 条" + noun);
        }
        Set<Long> unique = new LinkedHashSet<>();
        for (Long id : ids) {
            if (id != null) unique.add(id);
        }
        if (unique.isEmpty()) {
            throw new IllegalArgumentException("请选择要处理的" + noun);
        }
        return new ArrayList<>(unique);
    }
}
