package etu.gzccc.springboot.health.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 大模型配置（application.yml -> ai.*）
 */
@Data
@Component
@ConfigurationProperties(prefix = "ai")
public class AiProperties {

    /** 是否启用真实大模型调用，false 时走本地降级逻辑 */
    private boolean enabled = true;

    /** API Key */
    private String apiKey;

    /** OpenAI 兼容接口地址，如 https://api.deepseek.com/v1 */
    private String baseUrl;

    /** 模型名称 */
    private String model;

    /** 连接超时（毫秒）：连不上模型服务时快速失败，不占着线程干等 */
    private int connectTimeout = 10000;

    /** 读取超时（毫秒）：等待模型返回内容的最长时间，需大于正常生成耗时 */
    private int timeout = 90000;
}