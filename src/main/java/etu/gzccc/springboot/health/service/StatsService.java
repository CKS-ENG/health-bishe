package etu.gzccc.springboot.health.service;

import etu.gzccc.springboot.health.common.vo.StatsCategoryVO;
import etu.gzccc.springboot.health.common.vo.StatsDailyVO;
import etu.gzccc.springboot.health.common.vo.StatsOverviewVO;
import etu.gzccc.springboot.health.common.vo.StatsTrendVO;

import java.util.List;

/**
 * 运动数据统计业务接口
 */
public interface StatsService {

    /** 总览：总运动次数、总时长、总距离、总消耗 */
    StatsOverviewVO overview(Long userId);

    /** 运动趋势（type = week / month），返回最近 limit 个周期 */
    List<StatsTrendVO> trend(Long userId, String type, int limit);

    /** 运动项目分布 */
    List<StatsCategoryVO> categoryDistribution(Long userId);

    /** 按天聚合的运动记录（仅返回有记录的日期），用于日历热力图 */
    List<StatsDailyVO> daily(Long userId, int days);
}