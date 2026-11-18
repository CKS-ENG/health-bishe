package etu.gzccc.springboot.health.common.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 运动项目分布
 */
@Data
public class StatsCategoryVO {

    /** 运动项目 id（用户自填名称时为 null） */
    private Long categoryId;

    /** 运动名称 */
    private String sportName;

    /** 次数 */
    private Long recordCount;

    /** 总时长（分钟） */
    private Long totalDurationMin;

    /** 总距离（公里） */
    private BigDecimal totalDistanceKm;

    /** 总消耗（kcal） */
    private BigDecimal totalCalories;
}