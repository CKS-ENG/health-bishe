package etu.gzccc.springboot.health.common.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 运动趋势（按周 / 按月聚合）
 */
@Data
public class StatsTrendVO {

    /** 周期标识：按周为 2026-W41，按月为 2026-10 */
    private String period;

    /** 该周期运动次数 */
    private Long recordCount;

    /** 该周期总时长（分钟） */
    private Long totalDurationMin;

    /** 该周期总距离（公里） */
    private BigDecimal totalDistanceKm;

    /** 该周期总消耗（kcal） */
    private BigDecimal totalCalories;
}