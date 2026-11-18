package etu.gzccc.springboot.health.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 运动项目表 sport_category
 */
@Data
@TableName("sport_category")
public class SportCategory implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 id */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 项目名称 */
    private String name;

    /** 计量单位：次/小时/公里 */
    private String unit;

    /** 每小时消耗热量(kcal)参考值 */
    private Integer caloriePerHr;

    /** 图标标识 */
    private String icon;

    /** 排序 */
    private Integer sortOrder;

    /** 创建时间（数据库默认填充） */
    private LocalDateTime createdAt;
}