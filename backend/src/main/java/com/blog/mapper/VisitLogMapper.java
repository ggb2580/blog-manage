package com.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.blog.entity.VisitLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface VisitLogMapper extends BaseMapper<VisitLog> {

    @Select("SELECT DATE_FORMAT(created_at, '%Y-%m-%d') AS day, COUNT(*) AS count "
            + "FROM visit_logs WHERE created_at >= DATE_SUB(CURDATE(), INTERVAL #{offsetDays} DAY) "
            + "GROUP BY day ORDER BY day")
    List<Map<String, Object>> selectDailyVisits(@org.apache.ibatis.annotations.Param("offsetDays") int offsetDays);

    @Select("SELECT article_id, COUNT(*) AS views FROM visit_logs "
            + "WHERE article_id IS NOT NULL GROUP BY article_id ORDER BY views DESC LIMIT 10")
    List<Map<String, Object>> selectTopArticleIds();

    @Select("SELECT referer, COUNT(*) AS count FROM visit_logs "
            + "WHERE referer IS NOT NULL AND referer != '' GROUP BY referer ORDER BY count DESC LIMIT 100")
    List<Map<String, Object>> selectReferers();

    @Select("SELECT COUNT(DISTINCT ip_address) FROM visit_logs")
    long countDistinctIps();
}
