package etu.gzccc.springboot.health.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * AI 分析记录表 ai_analysis
 */
@Data
@TableName("ai_analysis")
public class AiAnalysis implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 id */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 用户 id */
    private Long userId;

    /** 类型：总结/建议/分析/对话 */
    private String analysisType;

    /** 用户提问，仅对话类型有值；报告类型为 null */
    private String question;

    /** AI 生成内容 */
    private String content;

    /** 来源：ai/本地降级 */
    private String source;

    /** 创建时间（数据库默认填充） */
    private LocalDateTime createdAt;
}