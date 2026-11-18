package etu.gzccc.springboot.health.service;

import com.baomidou.mybatisplus.spring.service.IService;
import etu.gzccc.springboot.health.entity.AiAnalysis;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;

/**
 * AI 分析业务接口
 *
 * <p>继承 IService 后自带 save / getById / updateById / removeById / list / page 等基础 CRUD。</p>
 */
public interface AiAnalysisService extends IService<AiAnalysis> {

    /** 生成近 30 天运动总结（存库并返回） */
    AiAnalysis generateSummary(Long userId);

    /** 生成近 30 天运动数据分析与一般性建议（存库并返回） */
    AiAnalysis analyzeData(Long userId);

    /** 流式生成近 30 天运动总结：立即返回 SseEmitter，内容边生成边推送 */
    SseEmitter generateSummaryStream(Long userId);

    /** 流式生成近 30 天运动数据分析与一般性建议：立即返回 SseEmitter，内容边生成边推送 */
    SseEmitter analyzeDataStream(Long userId);

    /**
     * 流式对话：用户自由提问，模型结合该用户真实运动数据作答
     *
     * @param question 用户本轮提问
     * @param history  最近几轮对话，元素形如 {"role":"user|assistant","content":"..."}，可为 null
     */
    SseEmitter chatStream(Long userId, String question, List<Map<String, String>> history);

    /** 查询历史分析记录 */
    List<AiAnalysis> history(Long userId, int limit);

    /** 删除指定分析记录（仅限本人数据） */
    void deleteAnalysis(Long userId, Long id);
}