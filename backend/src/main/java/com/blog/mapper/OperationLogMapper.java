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

    /** 支持关键词过滤的合并日志分页查询（按用户名/动作/目标/IP 模糊匹配） */
    @Select("<script>SELECT username, action, target, ip_address, status, created_at FROM ("
            + "SELECT username, action, target, ip_address, status, created_at FROM operation_logs "
            + "UNION ALL "
            + "SELECT username, 'POST /api/auth/login' AS action, "
            + "IF(success = 1, '登录成功', CONCAT('登录失败', IFNULL(CONCAT('：', fail_reason), ''))) AS target, "
            + "ip_address, IF(success = 1, 200, 401) AS status, created_at FROM login_logs"
            + ") t "
            + "<where><if test=\"keyword != null and keyword != ''\">"
            + "username LIKE CONCAT('%', #{keyword}, '%') OR action LIKE CONCAT('%', #{keyword}, '%') "
            + "OR target LIKE CONCAT('%', #{keyword}, '%') OR ip_address LIKE CONCAT('%', #{keyword}, '%')"
            + "</if></where> "
            + "ORDER BY created_at DESC LIMIT #{offset}, #{size}</script>")
    List<OperationLog> selectCombinedLogsFiltered(@Param("offset") long offset,
                                                  @Param("size") int size,
                                                  @Param("keyword") String keyword);

    /** 支持关键词与成功/失败状态过滤的合并日志查询 */
    @Select("<script>SELECT username, action, target, ip_address, status, created_at FROM ("
            + "SELECT username, action, target, ip_address, status, created_at FROM operation_logs "
            + "UNION ALL "
            + "SELECT username, 'POST /api/auth/login' AS action, "
            + "IF(success = 1, '登录成功', CONCAT('登录失败', IFNULL(CONCAT('：', fail_reason), ''))) AS target, "
            + "ip_address, IF(success = 1, 200, 401) AS status, created_at FROM login_logs"
            + ") t "
            + "<where><if test=\"keyword != null and keyword != ''\">"
            + "username LIKE CONCAT('%', #{keyword}, '%') OR action LIKE CONCAT('%', #{keyword}, '%') "
            + "OR target LIKE CONCAT('%', #{keyword}, '%') OR ip_address LIKE CONCAT('%', #{keyword}, '%')"
            + "</if><if test=\"onlyFailed != null and onlyFailed\">AND status &gt;= 400</if>"
            + "<if test=\"onlyFailed != null and !onlyFailed\">AND status &lt; 400</if></where> "
            + "ORDER BY created_at DESC LIMIT #{offset}, #{size}</script>")
    List<OperationLog> selectCombinedLogsByStatus(@Param("offset") long offset,
                                                 @Param("size") int size,
                                                 @Param("keyword") String keyword,
                                                 @Param("onlyFailed") Boolean onlyFailed);

    @Select("<script>SELECT COUNT(*) FROM ("
            + "SELECT username, action, target, ip_address, created_at FROM operation_logs "
            + "UNION ALL "
            + "SELECT username, 'POST /api/auth/login' AS action, "
            + "IF(success = 1, '登录成功', CONCAT('登录失败', IFNULL(CONCAT('：', fail_reason), ''))) AS target, "
            + "ip_address, created_at FROM login_logs"
            + ") t "
            + "<where><if test=\"keyword != null and keyword != ''\">"
            + "username LIKE CONCAT('%', #{keyword}, '%') OR action LIKE CONCAT('%', #{keyword}, '%') "
            + "OR target LIKE CONCAT('%', #{keyword}, '%') OR ip_address LIKE CONCAT('%', #{keyword}, '%')"
            + "</if></where></script>")
    long countCombinedLogs(@Param("keyword") String keyword);

    @Select("<script>SELECT COUNT(*) FROM ("
            + "SELECT username, action, target, ip_address, status, created_at FROM operation_logs "
            + "UNION ALL "
            + "SELECT username, 'POST /api/auth/login' AS action, "
            + "IF(success = 1, '登录成功', CONCAT('登录失败', IFNULL(CONCAT('：', fail_reason), ''))) AS target, "
            + "ip_address, IF(success = 1, 200, 401) AS status, created_at FROM login_logs"
            + ") t "
            + "<where><if test=\"keyword != null and keyword != ''\">"
            + "username LIKE CONCAT('%', #{keyword}, '%') OR action LIKE CONCAT('%', #{keyword}, '%') "
            + "OR target LIKE CONCAT('%', #{keyword}, '%') OR ip_address LIKE CONCAT('%', #{keyword}, '%')"
            + "</if><if test=\"onlyFailed != null and onlyFailed\">AND status &gt;= 400</if>"
            + "<if test=\"onlyFailed != null and !onlyFailed\">AND status &lt; 400</if></where></script>")
    long countCombinedLogsByStatus(@Param("keyword") String keyword,
                                   @Param("onlyFailed") Boolean onlyFailed);
}
