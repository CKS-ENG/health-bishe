package etu.gzccc.springboot.health.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 运动记录表 sport_record
 */
@Data
@TableName("sport_record")
public class SportRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 id */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 用户 id */
    private Long userId;

    /** 运动项目 id */
    private Long categoryId;

    /** 运动名称 */
    private String sportName;

    /** 运动时长(分钟) */
    private Integer durationMin;

    /** 距离(公里) */
    private BigDecimal distanceKm;

    /** 消耗热量(kcal) */
    private BigDecimal calories;

    /** 运动日期 */
    private LocalDate recordDate;

    /** 备注 */
    private String note;

    /** 创建时间（数据库默认填充） */
    private LocalDateTime createdAt;
}