package com.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.blog.entity.OperationLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface OperationLogMapper extends BaseMapper<OperationLog> {

    /** 数据库层合并写操作审计与登录日志并分页，避免将所有历史记录加载到内存 */
    @Select("SELECT username, action, target, ip_address, status, created_at FROM ("
            + "SELECT username, action, target, ip_address, status, created_at FROM operation_logs "
            + "UNION ALL "
            + "SELECT username, 'POST /api/auth/login' AS action, "
            + "IF(success = 1, '登录成功', CONCAT('登录失败', IFNULL(CONCAT('：', fail_reason), ''))) AS target, "
            + "ip_address, IF(success = 1, 200, 401) AS status, created_at FROM login_logs"
            + ") t ORDER BY created_at DESC LIMIT #{offset}, #{size}")
    List<OperationLog> selectCombinedLogs(@Param("offset") long offset, @Param("size") int size);
}
