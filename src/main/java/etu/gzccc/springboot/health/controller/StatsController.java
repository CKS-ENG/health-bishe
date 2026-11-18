package etu.gzccc.springboot.health.controller;

import etu.gzccc.springboot.health.common.BaseContext;
import etu.gzccc.springboot.health.common.Result;
import etu.gzccc.springboot.health.common.vo.StatsCategoryVO;
import etu.gzccc.springboot.health.common.vo.StatsDailyVO;
import etu.gzccc.springboot.health.common.vo.StatsOverviewVO;
import etu.gzccc.springboot.health.common.vo.StatsTrendVO;
import etu.gzccc.springboot.health.service.StatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 运动数据统计接口（需登录，数据仅限当前用户）
 */
@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatsController {

    private final StatsService statsService;

    /** 总览：总运动次数、总时长、总距离、总消耗 */
    @GetMapping("/overview")
    public Result<StatsOverviewVO> overview() {
        return Result.success(statsService.overview(BaseContext.getUserId()));
    }

    /**
     * 运动趋势
     *
     * @param type  聚合维度：week（按周，默认）/ month（按月）
     * @param limit 返回最近多少个周期，默认 12，最大 52
     */
    @GetMapping("/trend")
    public Result<List<StatsTrendVO>> trend(@RequestParam(defaultValue = "week") String type,
                                            @RequestParam(defaultValue = "12") int limit) {
        return Result.success(statsService.trend(BaseContext.getUserId(), type, limit));
    }

    /** 运动项目分布 */
    @GetMapping("/category")
    public Result<List<StatsCategoryVO>> category() {
        return Result.success(statsService.categoryDistribution(BaseContext.getUserId()));
    }

    /**
     * 按天聚合的打卡频率（仅返回有记录的日期），用于日历热力图
     *
     * @param days 统计最近多少天，默认 90，范围 7 ~ 365
     */
    @GetMapping("/daily")
    public Result<List<StatsDailyVO>> daily(@RequestParam(defaultValue = "90") int days) {
        return Result.success(statsService.daily(BaseContext.getUserId(), days));
    }
}