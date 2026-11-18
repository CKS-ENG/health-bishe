package etu.gzccc.springboot.health.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import etu.gzccc.springboot.health.common.BusinessException;
import etu.gzccc.springboot.health.config.AiProperties;
import etu.gzccc.springboot.health.entity.AiAnalysis;
import etu.gzccc.springboot.health.entity.BodyInfo;
import etu.gzccc.springboot.health.entity.SportGoal;
import etu.gzccc.springboot.health.entity.SportRecord;
import etu.gzccc.springboot.health.mapper.AiAnalysisMapper;
import etu.gzccc.springboot.health.mapper.BodyInfoMapper;
import etu.gzccc.springboot.health.mapper.SportGoalMapper;
import etu.gzccc.springboot.health.mapper.SportRecordMapper;
import etu.gzccc.springboot.health.service.AiAnalysisService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Call;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/**
 * AI 分析业务实现：调用火山方舟大模型（OpenAI 兼容协议），失败自动降级为本地统计生成
 *
 * <p>提示词强制约束：只输出运动总结与一般性建议，严禁任何医疗诊断内容。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiAnalysisServiceImpl extends ServiceImpl<AiAnalysisMapper, AiAnalysis> implements AiAnalysisService {

    /** 分析类型：运动总结 */
    public static final String TYPE_SUMMARY = "总结";
    /** 分析类型：数据分析与建议 */
    public static final String TYPE_ANALYSIS = "分析";
    /** 分析类型：自由对话 */
    public static final String TYPE_CHAT = "对话";

    private static final String SOURCE_AI = "ai";
    private static final String SOURCE_LOCAL = "本地降级";
    /** 取最近多少天的运动数据 */
    private static final int RECENT_DAYS = 30;
    /** 大模型流式请求的请求体类型 */
    private static final MediaType JSON_TYPE = MediaType.parse("application/json; charset=utf-8");
    /** SSE 事件名：增量文本 / 生成完成（携带落库 id）/ 生成失败 */
    private static final String EVENT_DELTA = "delta";
    private static final String EVENT_DONE = "done";
    private static final String EVENT_ERROR = "error";
    /** 对话最多携带的历史消息条数（含用户与助手），避免上下文无限膨胀 */
    private static final int MAX_HISTORY_MESSAGES = 12;
    /** 单条历史消息最多保留的字符数，防止把整篇旧报告原样塞回上下文 */
    private static final int MAX_HISTORY_CHARS = 1500;

    private static final String SYSTEM_PROMPT =
            "你是一名专业的运动健康管理师，回答必须使用简体中文，语气友好专业，不要输出 Markdown 表格。"
                    + "你只能提供运动情况总结和一般性的运动、饮食、作息建议。"
                    + "严禁给出任何医疗诊断、疾病判断、用药建议或治疗方案，也不要把某项数据判定为疾病表现；"
                    + "一旦内容涉及身体异常或疾病，必须明确提示用户咨询专业医生或医疗机构。"
                    + "请在回答结尾单独附上一句：以上为一般性运动建议，不能替代专业的医疗诊断。";

    /**
     * 对话场景的系统提示词
     *
     * <p>与报告类提示词的关键差异：允许回答与运动无关的普通问题，
     * 但涉及运动 / 身体数据的问题必须依据注入的真实数据，不得编造。</p>
     */
    private static final String CHAT_SYSTEM_PROMPT =
            "你是一名专业的运动健康管理师，同时是本运动健康管理平台的 AI 助手，请始终使用简体中文回答。"
                    + "系统会把该用户在平台内记录的真实数据一并提供给你。"
                    + "当问题与运动、饮食、作息、体重或 BMI、运动目标等数据相关时，"
                    + "必须依据这些真实数据作答，并给出具体、可执行的建议；"
                    + "数据里没有的信息不要编造，可以如实说明暂无该项记录。"
                    + "当问题与上述话题无关时，就像普通 AI 助手一样正常、简洁地回答，不要硬把话题拉回运动。"
                    + "回答要自然口语化，可以适当分点；一般控制在 300 字以内；"
                    + "用户是在连续追问时，只回答新问题，不要重复已经讲过的完整背景。"
                    + "严禁给出任何医疗诊断、疾病判断、用药建议或治疗方案，也不要把某项数据判定为疾病表现；"
                    + "凡涉及身体异常或疾病的内容，必须提示用户咨询专业医生或医疗机构，"
                    + "并在该类回答结尾附上一句：以上为一般性建议，不能替代专业的医疗诊断。";

    private final BodyInfoMapper bodyInfoMapper;
    private final SportRecordMapper sportRecordMapper;
    private final SportGoalMapper sportGoalMapper;
    private final AiProperties aiProperties;

    /** 流式生成专用线程池：固定线程数，避免每个请求都新建线程把机器拖垮 */
    private final ExecutorService streamExecutor = Executors.newFixedThreadPool(4, runnable -> {
        Thread thread = new Thread(runnable, "ai-stream-worker");
        thread.setDaemon(true);
        return thread;
    });

    /** 流式调用大模型的 HTTP 客户端，超时取自 ai.* 配置 */
    private OkHttpClient okHttpClient;

    @PostConstruct
    void initOkHttpClient() {
        this.okHttpClient = new OkHttpClient.Builder()
                .connectTimeout(Duration.ofMillis(aiProperties.getConnectTimeout()))
                // 读取超时按「单次读取」计算，只要分片持续到达就不会超时；不要设 callTimeout
                .readTimeout(Duration.ofMillis(aiProperties.getTimeout()))
                .retryOnConnectionFailure(true)
                .build();
    }

    @Override
    public AiAnalysis generateSummary(Long userId) {
        return generate(userId, TYPE_SUMMARY);
    }

    @Override
    public AiAnalysis analyzeData(Long userId) {
        return generate(userId, TYPE_ANALYSIS);
    }

    @Override
    public SseEmitter generateSummaryStream(Long userId) {
        return streamGenerate(userId, TYPE_SUMMARY);
    }

    @Override
    public SseEmitter analyzeDataStream(Long userId) {
        return streamGenerate(userId, TYPE_ANALYSIS);
    }

    @Override
    public SseEmitter chatStream(Long userId, String question, List<Map<String, String>> history) {
        if (!StringUtils.hasText(question)) {
            throw new BusinessException("提问内容不能为空");
        }
        if (question.length() > 500) {
            throw new BusinessException("提问内容过长，请精简后重试");
        }
        // 对话类型不落库「本地降级」：降级内容不含针对性的多轮语境，存进去反而误导用户
        if (!aiProperties.isEnabled() || !StringUtils.hasText(aiProperties.getApiKey())) {
            throw new BusinessException(503, "AI 对话功能暂不可用，请稍后重试");
        }

        SseEmitter emitter = new SseEmitter((long) aiProperties.getTimeout() + 60_000L);
        // 异步线程拿不到请求线程的 ThreadLocal，用户数据必须先在当前线程查好并拼进消息体
        JSONArray messages = buildChatMessages(loadData(userId), question, history);
        AtomicReference<Call> callRef = new AtomicReference<>();
        emitter.onTimeout(() -> cancel(callRef));
        emitter.onError(e -> cancel(callRef));
        emitter.onCompletion(() -> cancel(callRef));

        CompletableFuture.runAsync(() -> {
            StringBuilder content = new StringBuilder();
            try {
                streamCallModel(messages, chunk -> {
                    content.append(chunk);
                    sendEvent(emitter, EVENT_DELTA, chunk);
                }, callRef::set);
                sendEvent(emitter, EVENT_DONE, String.valueOf(saveChat(userId, question, content.toString())));
            } catch (Exception e) {
                log.warn("流式对话失败: {}", e.getMessage());
                sendEvent(emitter, EVENT_ERROR, "AI 回答失败：" + e.getMessage());
            } finally {
                emitter.complete();
            }
        }, streamExecutor);

        return emitter;
    }

    @Override
    public List<AiAnalysis> history(Long userId, int limit) {
        long size = limit <= 0 ? 20 : Math.min(limit, 100);
        return list(Wrappers.<AiAnalysis>lambdaQuery()
                .eq(AiAnalysis::getUserId, userId)
                .orderByDesc(AiAnalysis::getCreatedAt)
                .orderByDesc(AiAnalysis::getId)
                .last("LIMIT " + size));
    }

    @Override
    public void deleteAnalysis(Long userId, Long id) {
        requireOwned(userId, id);
        removeById(id);
    }

    /** 校验记录存在且属于当前用户，避免越权删除他人数据 */
    private void requireOwned(Long userId, Long id) {
        AiAnalysis exist = getById(id);
        if (exist == null) {
            throw new BusinessException(404, "记录不存在");
        }
        if (!userId.equals(exist.getUserId())) {
            throw new BusinessException(403, "无权操作他人数据");
        }
    }

    /**
     * 生成分析内容：优先调用大模型，失败或未启用时降级为本地统计生成，最后统一写入 ai_analysis
     */
    private AiAnalysis generate(Long userId, String type) {
        Data data = loadData(userId);
        String content;
        String source;
        if (aiProperties.isEnabled() && StringUtils.hasText(aiProperties.getApiKey())) {
            try {
                content = callModel(buildPrompt(data, type));
                source = SOURCE_AI;
            } catch (Exception e) {
                log.warn("调用大模型失败，降级为本地生成: {}", e.getMessage());
                content = localFallback(data, type);
                source = SOURCE_LOCAL;
            }
        } else {
            log.info("大模型未启用或未配置 api-key，使用本地生成");
            content = localFallback(data, type);
            source = SOURCE_LOCAL;
        }

        AiAnalysis analysis = new AiAnalysis();
        analysis.setUserId(userId);
        analysis.setAnalysisType(type);
        analysis.setContent(content);
        analysis.setSource(source);
        save(analysis);
        log.info("用户 {} 生成「{}」，来源={}", userId, type, source);
        // created_at 由数据库默认值填充，回查一次让返回值带上准确的时间
        return getById(analysis.getId());
    }

    // ==================== 大模型调用 ====================

    private String callModel(String prompt) {
        JSONArray messages = new JSONArray();
        messages.add(new JSONObject().set("role", "system").set("content", SYSTEM_PROMPT));
        messages.add(new JSONObject().set("role", "user").set("content", prompt));

        JSONObject body = new JSONObject();
        body.set("model", aiProperties.getModel());
        body.set("messages", messages);
        body.set("temperature", 0.7);
        body.set("stream", false);
        body.set("thinking", thinkingDisabled());

        String url = trimTrailingSlash(aiProperties.getBaseUrl()) + "/chat/completions";
        String response = HttpUtil.createPost(url)
                .header("Authorization", "Bearer " + aiProperties.getApiKey())
                .header("Content-Type", "application/json")
                .body(body.toString())
                .setConnectionTimeout(aiProperties.getConnectTimeout())
                .setReadTimeout(aiProperties.getTimeout())
                .execute()
                .body();

        JSONObject json = JSONUtil.parseObj(response);
        JSONArray choices = json.getJSONArray("choices");
        if (CollUtil.isEmpty(choices)) {
            throw new BusinessException("大模型返回结果异常: " + response);
        }
        String content = choices.getJSONObject(0).getJSONObject("message").getStr("content");
        if (!StringUtils.hasText(content)) {
            throw new BusinessException("大模型返回内容为空");
        }
        return content.trim();
    }

    private String trimTrailingSlash(String url) {
        if (!StringUtils.hasText(url)) {
            throw new BusinessException("未配置 ai.base-url");
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    /**
     * 关闭深度思考（思维链）的参数。
     *
     * <p>doubao-seed-2-1 系列默认开启深度思考：模型先产出思维链再产出正文，
     * 而思维链只出现在 delta.reasoning_content 中，前端拿不到任何可显示内容，
     * 表现为「点了生成后长时间没反应」。实测同一提示词下首字延迟从约 21 秒降到约 1 秒，
     * 而这类「根据统计数字写一段总结」的任务并不需要思维链，故统一关闭。</p>
     */
    private JSONObject thinkingDisabled() {
        return new JSONObject().set("type", "disabled");
    }

    // ==================== 流式生成（SSE） ====================

    /**
     * 流式生成：数据查询与提示词构建在当前线程完成，随后交给独立线程调用大模型，
     * 每收到一段增量文本立刻通过 SseEmitter 推给前端，全部生成完再落库并关闭连接
     */
    private SseEmitter streamGenerate(Long userId, String type) {
        // 超时必须大于大模型的读取超时，否则模型还没说完，Spring 先把连接掐断了
        SseEmitter emitter = new SseEmitter((long) aiProperties.getTimeout() + 60_000L);

        // 异步线程拿不到请求线程的 ThreadLocal，用户数据必须在当前线程读取
        JSONArray messages = buildMessages(SYSTEM_PROMPT, buildPrompt(loadData(userId), type));
        AtomicReference<Call> callRef = new AtomicReference<>();

        // 连接超时或前端断开时取消大模型请求，别让后台线程继续空跑
        emitter.onTimeout(() -> cancel(callRef));
        emitter.onError(e -> cancel(callRef));
        emitter.onCompletion(() -> cancel(callRef));

        if (!aiProperties.isEnabled() || !StringUtils.hasText(aiProperties.getApiKey())) {
            CompletableFuture.runAsync(() -> {
                sendEvent(emitter, EVENT_ERROR, "大模型未启用或未配置 api-key，无法生成");
                emitter.complete();
            }, streamExecutor);
            return emitter;
        }

        CompletableFuture.runAsync(() -> {
            StringBuilder content = new StringBuilder();
            try {
                streamCallModel(messages, chunk -> {
                    content.append(chunk);
                    sendEvent(emitter, EVENT_DELTA, chunk);
                }, callRef::set);
                sendEvent(emitter, EVENT_DONE,
                        String.valueOf(saveAnalysis(userId, type, null, content.toString())));
            } catch (Exception e) {
                log.warn("流式调用大模型失败: {}", e.getMessage());
                sendEvent(emitter, EVENT_ERROR, "AI 生成失败：" + e.getMessage());
            } finally {
                // 用 complete() 而非 completeWithError()：错误已通过 error 事件告知前端，
                // 响应提交后再 completeWithError 会让 Spring 二次派发异常
                emitter.complete();
            }
        }, streamExecutor);

        return emitter;
    }

    /**
     * 以 stream=true 调用大模型，逐行读取 SSE 响应，每解析出一段增量文本立即回调 onDelta
     *
     * @param messages 完整消息体（system / 多轮历史 / 本轮提问），报告类与对话类共用这条链路
     * @param onCall   请求发出后回调一次，便于外部在超时 / 断开时取消本次调用
     */
    private void streamCallModel(JSONArray messages, Consumer<String> onDelta, Consumer<Call> onCall) throws IOException {
        JSONObject body = new JSONObject();
        body.set("model", aiProperties.getModel());
        body.set("messages", messages);
        body.set("temperature", 0.7);
        // 关键：开启流式，大模型才会把内容拆成多个分片陆续返回
        body.set("stream", true);
        // 关键：关闭深度思考，否则首字要等思维链跑完（实测 21 秒 vs 1 秒）
        body.set("thinking", thinkingDisabled());

        Request request = new Request.Builder()
                .url(trimTrailingSlash(aiProperties.getBaseUrl()) + "/chat/completions")
                .header("Authorization", "Bearer " + aiProperties.getApiKey())
                .header("Content-Type", "application/json")
                .header("Accept", "text/event-stream")
                .post(RequestBody.create(body.toString(), JSON_TYPE))
                .build();

        Call call = okHttpClient.newCall(request);
        onCall.accept(call);

        try (Response response = call.execute()) {
            if (!response.isSuccessful()) {
                throw new BusinessException("大模型返回 HTTP " + response.code());
            }
            ResponseBody responseBody = response.body();
            if (responseBody == null) {
                throw new BusinessException("大模型返回内容为空");
            }
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(responseBody.byteStream(), StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
                // SSE 帧只有 data: 行承载内容，event: / id: / retry: 与空行一律跳过
                if (!line.startsWith("data:")) {
                    continue;
                }
                String payload = line.substring(5).trim();
                if (payload.isEmpty()) {
                    continue;
                }
                if ("[DONE]".equals(payload)) {
                    break;
                }
                String chunk = parseDelta(payload);
                if (chunk != null && !chunk.isEmpty()) {
                    onDelta.accept(chunk);
                }
            }
        }
    }

    /** 从单个流式分片里取出增量文本；无内容或解析失败返回 null */
    private String parseDelta(String payload) {
        try {
            JSONArray choices = JSONUtil.parseObj(payload).getJSONArray("choices");
            if (CollUtil.isEmpty(choices)) {
                return null;
            }
            JSONObject delta = choices.getJSONObject(0).getJSONObject("delta");
            return delta == null ? null : delta.getStr("content");
        } catch (Exception e) {
            log.debug("跳过无法解析的流式分片: {}", payload);
            return null;
        }
    }

    /** 推送一个 SSE 事件；前端断开后推送必然失败，忽略即可，不影响后续流程 */
    private void sendEvent(SseEmitter emitter, String name, String data) {
        try {
            emitter.send(SseEmitter.event().name(name).data(data));
        } catch (Exception e) {
            log.debug("SSE 推送失败，前端可能已断开: {}", e.getMessage());
        }
    }

    /** 取消大模型请求并释放连接 */
    private void cancel(AtomicReference<Call> callRef) {
        Call call = callRef.get();
        if (call != null) {
            call.cancel();
        }
    }

    /** 流式内容生成完毕后落库，保证历史记录与旧接口行为一致 */
    private Long saveAnalysis(Long userId, String type, String question, String content) {
        AiAnalysis analysis = new AiAnalysis();
        analysis.setUserId(userId);
        analysis.setAnalysisType(type);
        analysis.setQuestion(question);
        analysis.setContent(content);
        analysis.setSource(SOURCE_AI);
        save(analysis);
        log.info("用户 {} 流式生成「{}」，共 {} 字", userId, type, content.length());
        return analysis.getId();
    }

    /** 对话回答落库：类型固定为「对话」，并保留提问，刷新后可按原样还原一问一答 */
    private Long saveChat(Long userId, String question, String content) {
        Long id = saveAnalysis(userId, TYPE_CHAT, question, content);
        log.info("用户 {} 对话提问「{}」已落库", userId, truncate(question, 20));
        return id;
    }

    /** 组装「system + user」两条消息；报告类生成使用 */
    private JSONArray buildMessages(String systemPrompt, String userContent) {
        JSONArray messages = new JSONArray();
        messages.add(new JSONObject().set("role", "system").set("content", systemPrompt));
        messages.add(new JSONObject().set("role", "user").set("content", userContent));
        return messages;
    }

    /**
     * 组装对话消息：系统提示词（内嵌该用户真实数据）+ 最近几轮历史 + 本轮提问
     *
     * <p>历史由前端提供，这里只做角色与长度的收敛，避免异常内容透传给模型。</p>
     */
    private JSONArray buildChatMessages(Data data, String question, List<Map<String, String>> history) {
        String system = CHAT_SYSTEM_PROMPT + "\n\n【该用户在平台内记录的真实数据】\n" + buildChatContext(data);
        JSONArray messages = new JSONArray();
        messages.add(new JSONObject().set("role", "system").set("content", system));

        // 顺序必须是 system -> 历史（旧到新）-> 本轮提问
        if (CollUtil.isNotEmpty(history)) {
            int from = Math.max(history.size() - MAX_HISTORY_MESSAGES, 0);
            for (int i = from; i < history.size(); i++) {
                Map<String, String> turn = history.get(i);
                if (turn == null) {
                    continue;
                }
                String role = turn.get("role");
                String content = turn.get("content");
                if (!StringUtils.hasText(content) || (!"user".equals(role) && !"assistant".equals(role))) {
                    continue;
                }
                messages.add(new JSONObject().set("role", role)
                        .set("content", truncate(content, MAX_HISTORY_CHARS)));
            }
        }

        messages.add(new JSONObject().set("role", "user").set("content", question));
        return messages;
    }

    /** 对话场景的数据上下文：身体信息 + 近 30 天汇总与项目分布 + 明细 + 目标 */
    private String buildChatContext(Data data) {
        StringBuilder sb = new StringBuilder();
        sb.append("身体信息：").append(describeBody(data)).append("\n");
        sb.append("近 ").append(RECENT_DAYS).append(" 天运动汇总：").append(describeSportSummary(data)).append("\n");
        sb.append("近 ").append(RECENT_DAYS).append(" 天运动明细：\n").append(describeRecords(data)).append("\n");
        sb.append("运动目标：\n").append(describeGoals(data));
        return sb.toString();
    }

    /** 汇总近 30 天运动总量与各项目分布，便于回答「我最近跑步怎么样」这类问题 */
    private String describeSportSummary(Data data) {
        if (data.records.isEmpty()) {
            return "暂无运动记录";
        }
        int totalMin = data.records.stream()
                .mapToInt(r -> r.getDurationMin() == null ? 0 : r.getDurationMin()).sum();
        BigDecimal totalKm = data.records.stream()
                .map(r -> r.getDistanceKm() == null ? BigDecimal.ZERO : r.getDistanceKm())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalCalorie = data.records.stream()
                .map(r -> r.getCalories() == null ? BigDecimal.ZERO : r.getCalories())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 各项目：次数 + 累计时长
        Map<String, int[]> perSport = new LinkedHashMap<>();
        for (SportRecord record : data.records) {
            String name = StringUtils.hasText(record.getSportName()) ? record.getSportName() : "其他";
            int[] agg = perSport.computeIfAbsent(name, key -> new int[2]);
            agg[0]++;
            agg[1] += record.getDurationMin() == null ? 0 : record.getDurationMin();
        }

        StringBuilder sb = new StringBuilder();
        sb.append("共 ").append(data.records.size()).append(" 次，累计 ").append(totalMin).append(" 分钟");
        if (totalKm.compareTo(BigDecimal.ZERO) > 0) {
            sb.append("，").append(totalKm.setScale(1, RoundingMode.HALF_UP)).append(" 公里");
        }
        sb.append("，消耗约 ").append(totalCalorie.setScale(1, RoundingMode.HALF_UP)).append(" kcal；项目分布：");
        boolean first = true;
        for (Map.Entry<String, int[]> entry : perSport.entrySet()) {
            if (!first) {
                sb.append("、");
            }
            sb.append(entry.getKey()).append(" ").append(entry.getValue()[0]).append(" 次/")
                    .append(entry.getValue()[1]).append(" 分钟");
            first = false;
        }
        return sb.toString();
    }

    /** 截断过长文本，避免把整段内容原样塞回上下文 */
    private String truncate(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max) + "…";
    }

    // ==================== 数据准备 ====================

    /** 取最新身体信息 + 近 30 天运动记录 + 全部目标 */
    private Data loadData(Long userId) {
        Data data = new Data();
        data.body = bodyInfoMapper.selectList(Wrappers.<BodyInfo>lambdaQuery()
                        .eq(BodyInfo::getUserId, userId)
                        .orderByDesc(BodyInfo::getRecordDate)
                        .orderByDesc(BodyInfo::getId)
                        .last("LIMIT 1"))
                .stream().findFirst().orElse(null);

        data.periodEnd = LocalDate.now();
        data.periodStart = data.periodEnd.minusDays(RECENT_DAYS - 1L);
        data.records = sportRecordMapper.selectList(Wrappers.<SportRecord>lambdaQuery()
                .eq(SportRecord::getUserId, userId)
                .ge(SportRecord::getRecordDate, data.periodStart)
                .le(SportRecord::getRecordDate, data.periodEnd)
                .orderByDesc(SportRecord::getRecordDate));

        data.goals = sportGoalMapper.selectList(Wrappers.<SportGoal>lambdaQuery()
                .eq(SportGoal::getUserId, userId)
                .orderByDesc(SportGoal::getId));
        return data;
    }

    private String buildPrompt(Data data, String type) {
        String task = TYPE_SUMMARY.equals(type)
                ? "写一份【运动总结】。客观回顾运动次数、时长、距离与热量，指出做得好的地方和可以改进的地方，只做运动情况总结。"
                : "输出一份【运动数据分析与一般性建议】。结合身体信息与运动记录，给出可执行的日常运动、饮食与作息建议。";
        StringBuilder sb = new StringBuilder();
        sb.append("请根据以下用户近 ").append(RECENT_DAYS).append(" 天的身体与运动数据，").append(task)
                .append("\n要求：结构清晰、分点说明，全文 300 字以内。\n\n");
        sb.append("【身体信息】\n").append(describeBody(data)).append("\n");
        sb.append("\n【近 ").append(RECENT_DAYS).append(" 天运动记录】\n").append(describeRecords(data)).append("\n");
        sb.append("\n【运动目标】\n").append(describeGoals(data));
        return sb.toString();
    }

    // ==================== 本地降级 ====================

    private String localFallback(Data data, String type) {
        int totalMin = data.records.stream()
                .mapToInt(r -> r.getDurationMin() == null ? 0 : r.getDurationMin()).sum();
        BigDecimal totalCalorie = data.records.stream()
                .map(r -> r.getCalories() == null ? BigDecimal.ZERO : r.getCalories())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        StringBuilder sb = new StringBuilder();
        sb.append("【").append(type).append("】（本地生成，未调用大模型）\n\n");
        sb.append("一、数据概览\n");
        sb.append(describeBody(data)).append("\n");
        sb.append("近 ").append(RECENT_DAYS).append(" 天共运动 ").append(data.records.size())
                .append(" 次，累计 ").append(totalMin).append(" 分钟，消耗约 ")
                .append(totalCalorie.setScale(1, RoundingMode.HALF_UP)).append(" kcal。\n\n");

        sb.append("二、分析意见\n");
        sb.append(bmiAdvice(data.body)).append("\n");
        int monthlyTarget = 600;
        if (totalMin < monthlyTarget) {
            sb.append("近 ").append(RECENT_DAYS).append(" 天运动时长偏少，建议每周保持 150 分钟以上中等强度运动，")
                    .append("可从每天快走或慢跑 ")
                    .append(Math.max((monthlyTarget - totalMin) / RECENT_DAYS, 1)).append(" 分钟开始。\n");
        } else {
            sb.append("近 ").append(RECENT_DAYS).append(" 天运动量充足，请继续保持并注意运动后的拉伸与休息。\n");
        }
        long unfinished = data.goals.stream()
                .filter(g -> !"已完成".equals(g.getStatus())).count();
        if (unfinished > 0) {
            sb.append("当前还有 ").append(unfinished).append(" 个目标未完成，建议优先完成周期即将结束的目标。\n");
        } else if (!data.goals.isEmpty()) {
            sb.append("所有运动目标均已完成，可以适当提高目标值。\n");
        } else {
            sb.append("尚未设置运动目标，建议按“次数/时长/热量”维度创建一个 7 天周期目标。\n");
        }
        sb.append("\n以上为一般性运动建议，不能替代专业的医疗诊断。");
        return sb.toString();
    }

    private String bmiAdvice(BodyInfo body) {
        if (body == null || body.getBmi() == null) {
            return "暂无身体数据，建议先补充身高体重记录，以便得到更准确的 BMI 分析。";
        }
        String category = body.getBmiCategory() == null ? "" : body.getBmiCategory();
        if (category.contains("偏瘦")) {
            return "BMI 偏低，建议增加力量训练与优质蛋白摄入，避免长时间只做有氧运动。";
        }
        if (category.contains("正常")) {
            return "BMI 处于正常区间，建议保持当前饮食与运动节奏。";
        }
        return "BMI 偏高，建议以有氧运动为主（快走、慢跑、骑行），配合饮食控制，循序渐进增加运动量。";
    }

    private String describeBody(Data data) {
        if (data.body == null) {
            return "暂无身体信息记录";
        }
        return "身高 " + data.body.getHeight() + " cm，体重 " + data.body.getWeight()
                + " kg，BMI " + data.body.getBmi() + "（" + data.body.getBmiCategory() + "）"
                + "，记录日期 " + data.body.getRecordDate();
    }

    private String describeRecords(Data data) {
        if (data.records.isEmpty()) {
            return "无运动记录";
        }
        StringBuilder sb = new StringBuilder();
        for (SportRecord record : data.records) {
            sb.append("- ").append(record.getRecordDate()).append(" ")
                    .append(record.getSportName())
                    .append("，时长 ").append(record.getDurationMin() == null ? 0 : record.getDurationMin()).append(" 分钟");
            if (record.getDistanceKm() != null) {
                sb.append("，距离 ").append(record.getDistanceKm()).append(" 公里");
            }
            if (record.getCalories() != null) {
                sb.append("，消耗 ").append(record.getCalories()).append(" kcal");
            }
            sb.append("\n");
        }
        return sb.toString();
    }

    private String describeGoals(Data data) {
        if (data.goals.isEmpty()) {
            return "无目标";
        }
        StringBuilder sb = new StringBuilder();
        for (SportGoal goal : data.goals) {
            sb.append("- ").append(goal.getGoalType()).append("目标 ")
                    .append(goal.getTargetValue()).append("，已完成 ").append(goal.getAchievedValue())
                    .append("，周期 ").append(goal.getPeriodStart()).append(" ~ ").append(goal.getPeriodEnd())
                    .append("，状态 ").append(goal.getStatus()).append("\n");
        }
        return sb.toString();
    }

    /** 内部数据载体，避免多个查询方法之间重复传参 */
    private static class Data {
        private BodyInfo body;
        private List<SportRecord> records;
        private List<SportGoal> goals;
        private LocalDate periodStart;
        private LocalDate periodEnd;
    }
}