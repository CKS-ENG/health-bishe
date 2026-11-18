package etu.gzccc.springboot.health.common.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 运动记录按天聚合（用于日历热力图）
 */
@Data
public class StatsDailyVO {

    /** 日期，格式 yyyy-MM-dd */
    private String recordDate;

    /** 当日运动次数 */
    private Long recordCount;

    /** 当日总时长（分钟） */
    private Long totalDurationMin;

    /** 当日总消耗（kcal） */
    private BigDecimal totalCalories;
}