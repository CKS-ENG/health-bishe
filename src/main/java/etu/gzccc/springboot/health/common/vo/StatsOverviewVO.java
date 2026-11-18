package etu.gzccc.springboot.health.common.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 运动数据总览
 */
@Data
public class StatsOverviewVO {

    /** 总运动次数 */
    private Long totalCount;

    /** 总时长（分钟） */
    private Long totalDurationMin;

    /** 总距离（公里） */
    private BigDecimal totalDistanceKm;

    /** 总消耗（kcal） */
    private BigDecimal totalCalories;
}