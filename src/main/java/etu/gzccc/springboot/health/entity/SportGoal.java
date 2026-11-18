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
 * 运动目标表 sport_goal
 */
@Data
@TableName("sport_goal")
public class SportGoal implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 id */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 用户 id */
    private Long userId;

    /** 目标类型：次数/时长MIN/热量KCAL */
    private String goalType;

    /** 目标值 */
    private BigDecimal targetValue;

    /** 当前已完成值 */
    private BigDecimal achievedValue;

    /** 目标周期开始 */
    private LocalDate periodStart;

    /** 目标周期结束 */
    private LocalDate periodEnd;

    /** 状态：进行中/已完成/已过期 */
    private String status;

    /** 创建时间（数据库默认填充） */
    private LocalDateTime createdAt;
}