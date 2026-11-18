package etu.gzccc.springboot.health.controller;

import etu.gzccc.springboot.health.common.BaseContext;
import etu.gzccc.springboot.health.common.Result;
import etu.gzccc.springboot.health.entity.AiAnalysis;
import etu.gzccc.springboot.health.service.AiAnalysisService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;

/**
 * AI 运动建议接口（需登录）
 *
 * <p>内容仅包含运动总结与一般性建议，不提供医疗诊断。</p>
 */
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {

    private final AiAnalysisService aiAnalysisService;

    /** 生成近 30 天运动总结 */
    @PostMapping("/generateSummary")
    public Result<AiAnalysis> generateSummary() {
        return Result.success("生成成功", aiAnalysisService.generateSummary(BaseContext.getUserId()));
    }

    /** 生成近 30 天运动数据分析与一般性建议 */
    @PostMapping("/analyzeData")
    public Result<AiAnalysis> analyzeData() {
        return Result.success("生成成功", aiAnalysisService.analyzeData(BaseContext.getUserId()));
    }

    /**
     * 流式生成近 30 天运动总结（SSE 打字机效果，不使用 Result 包装）
     *
     * <p>事件约定：event=delta 为增量文本，event=done 为落库记录 id，event=error 为错误提示。</p>
     */
    @PostMapping(value = "/generateSummaryStream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter generateSummaryStream() {
        // userId 必须在请求线程取出：SseEmitter 的生成逻辑跑在异步线程，拿不到 ThreadLocal
        return aiAnalysisService.generateSummaryStream(BaseContext.getUserId());
    }

    /** 流式生成近 30 天运动数据分析与一般性建议（SSE 打字机效果，不使用 Result 包装） */
    @PostMapping(value = "/analyzeDataStream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter analyzeDataStream() {
        return aiAnalysisService.analyzeDataStream(BaseContext.getUserId());
    }

    /**
     * 流式对话：用户自由提问，模型结合当前用户的真实运动与身体数据作答（SSE 打字机效果）
     *
     * <p>与运动健康相关的问题会依据该用户近 30 天数据回答并给出建议；与项目无关的问题正常回答。</p>
     */
    @PostMapping(value = "/chatStream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chatStream(@RequestBody ChatRequest body) {
        return aiAnalysisService.chatStream(BaseContext.getUserId(), body.getQuestion(), body.getHistory());
    }

    /** 对话请求体 */
    @Data
    public static class ChatRequest {
        /** 本轮提问 */
        private String question;
        /** 最近几轮对话（旧 -> 新），元素为 {"role":"user|assistant","content":"..."} */
        private List<Map<String, String>> history;
    }

    /** 查询历史分析记录 */
    @GetMapping("/history")
    public Result<List<AiAnalysis>> history(@RequestParam(defaultValue = "20") int limit) {
        return Result.success(aiAnalysisService.history(BaseContext.getUserId(), limit));
    }

    /** 删除历史分析记录 */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        aiAnalysisService.deleteAnalysis(BaseContext.getUserId(), id);
        return Result.success("删除成功", null);
    }
}