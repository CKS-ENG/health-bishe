package etu.gzccc.springboot.health.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import etu.gzccc.springboot.health.common.vo.StatsCategoryVO;
import etu.gzccc.springboot.health.common.vo.StatsDailyVO;
import etu.gzccc.springboot.health.common.vo.StatsOverviewVO;
import etu.gzccc.springboot.health.common.vo.StatsTrendVO;
import etu.gzccc.springboot.health.entity.SportRecord;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 运动记录表 Mapper（含统计查询）
 */
public interface SportRecordMapper extends BaseMapper<SportRecord> {

    /** 总次数 / 总时长 / 总距离 / 总消耗 */
    @Select("""
            SELECT COUNT(*)                        AS total_count,
                   COALESCE(SUM(duration_min), 0)  AS total_duration_min,
                   COALESCE(SUM(distance_km), 0)   AS total_distance_km,
                   COALESCE(SUM(calories), 0)      AS total_calories
            FROM sport_record
            WHERE user_id = #{userId}
            """)
    StatsOverviewVO selectOverview(@Param("userId") Long userId);

    /** 按月聚合的运动趋势，如 2026-10 */
    @Select("""
            SELECT DATE_FORMAT(record_date, '%Y-%m') AS period,
                   COUNT(*)                          AS record_count,
                   COALESCE(SUM(duration_min), 0)    AS total_duration_min,
                   COALESCE(SUM(distance_km), 0)     AS total_distance_km,
                   COALESCE(SUM(calories), 0)        AS total_calories
            FROM sport_record
            WHERE user_id = #{userId}
            GROUP BY period
            ORDER BY period ASC
            """)
    List<StatsTrendVO> selectTrendByMonth(@Param("userId") Long userId);

    /** 按周聚合的运动趋势（ISO 周），如 2026-W41 */
    @Select("""
            SELECT DATE_FORMAT(record_date, '%x-W%v') AS period,
                   COUNT(*)                           AS record_count,
                   COALESCE(SUM(duration_min), 0)     AS total_duration_min,
                   COALESCE(SUM(distance_km), 0)      AS total_distance_km,
                   COALESCE(SUM(calories), 0)         AS total_calories
            FROM sport_record
            WHERE user_id = #{userId}
            GROUP BY period
            ORDER BY period ASC
            """)
    List<StatsTrendVO> selectTrendByWeek(@Param("userId") Long userId);

    /** 运动项目分布 */
    @Select("""
            SELECT category_id                      AS category_id,
                   sport_name                       AS sport_name,
                   COUNT(*)                         AS record_count,
                   COALESCE(SUM(duration_min), 0)   AS total_duration_min,
                   COALESCE(SUM(distance_km), 0)    AS total_distance_km,
                   COALESCE(SUM(calories), 0)       AS total_calories
            FROM sport_record
            WHERE user_id = #{userId}
            GROUP BY category_id, sport_name
            ORDER BY record_count DESC
            """)
    List<StatsCategoryVO> selectCategoryStats(@Param("userId") Long userId);

    /** 按天聚合的运动记录（仅返回有记录的日期），用于日历热力图 */
    @Select("""
            SELECT DATE_FORMAT(record_date, '%Y-%m-%d') AS record_date,
                   COUNT(*)                             AS record_count,
                   COALESCE(SUM(duration_min), 0)       AS total_duration_min,
                   COALESCE(SUM(calories), 0)           AS total_calories
            FROM sport_record
            WHERE user_id = #{userId}
              AND record_date >= DATE_SUB(CURDATE(), INTERVAL #{days} DAY)
            GROUP BY record_date
            ORDER BY record_date ASC
            """)
    List<StatsDailyVO> selectDailyStats(@Param("userId") Long userId, @Param("days") int days);
}