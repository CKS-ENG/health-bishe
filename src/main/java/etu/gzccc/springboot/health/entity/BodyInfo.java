package etu.gzccc.springboot.health.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 身体信息表 body_info
 */
@Data
@TableName("body_info")
public class BodyInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 id */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 用户 id */
    @TableField("user_id")
    private Long userId;

    /** 身高(cm) */
    @TableField("height")
    private BigDecimal height;

    /** 体重(kg) */
    @TableField("weight")
    private BigDecimal weight;

    /** BMI 值 */
    @TableField("bmi")
    private BigDecimal bmi;

    /** BMI 分类 */
    @TableField("bmi_category")
    private String bmiCategory;

    /** 记录日期 */
    @TableField("record_date")
    private LocalDate recordDate;

    /** 备注 */
    @TableField("note")
    private String note;

    /** 创建时间（数据库默认填充） */
    @TableField("created_at")
    private LocalDateTime createdAt;
}