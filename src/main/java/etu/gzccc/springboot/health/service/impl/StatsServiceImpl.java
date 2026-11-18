package etu.gzccc.springboot.health.service.impl;

import etu.gzccc.springboot.health.common.vo.StatsCategoryVO;
import etu.gzccc.springboot.health.common.vo.StatsDailyVO;
import etu.gzccc.springboot.health.common.vo.StatsOverviewVO;
import etu.gzccc.springboot.health.common.vo.StatsTrendVO;
import etu.gzccc.springboot.health.mapper.SportRecordMapper;
import etu.gzccc.springboot.health.service.StatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 运动数据统计业务实现
 */
@Service
@RequiredArgsConstructor
public class StatsServiceImpl implements StatsService {

    private static final String TYPE_MONTH = "month";
    private static final int DEFAULT_TREND_LIMIT = 12;
    private static final int MAX_TREND_LIMIT = 52;
    private static final int DEFAULT_DAILY_DAYS = 90;
    private static final int MIN_DAILY_DAYS = 7;
    private static final int MAX_DAILY_DAYS = 365;

    private final SportRecordMapper sportRecordMapper;

    @Override
    public StatsOverviewVO overview(Long userId) {
        return sportRecordMapper.selectOverview(userId);
    }

    @Override
    public List<StatsTrendVO> trend(Long userId, String type, int limit) {
        List<StatsTrendVO> all = TYPE_MONTH.equalsIgnoreCase(type)
                ? sportRecordMapper.selectTrendByMonth(userId)
                : sportRecordMapper.selectTrendByWeek(userId);

        int size = limit <= 0 ? DEFAULT_TREND_LIMIT : Math.min(limit, MAX_TREND_LIMIT);
        if (all.size() <= size) {
            return all;
        }
        // 趋势按周期升序返回，这里只取最近的 size 个周期
        return new ArrayList<>(all.subList(all.size() - size, all.size()));
    }

    @Override
    public List<StatsCategoryVO> categoryDistribution(Long userId) {
        return sportRecordMapper.selectCategoryStats(userId);
    }

    @Override
    public List<StatsDailyVO> daily(Long userId, int days) {
        int span = days <= 0 ? DEFAULT_DAILY_DAYS : Math.min(Math.max(days, MIN_DAILY_DAYS), MAX_DAILY_DAYS);
        return sportRecordMapper.selectDailyStats(userId, span);
    }
}