package com.rabbiter.prompt.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbiter.prompt.entity.UserConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 大模型调用：OpenAI 兼容 /chat/completions 协议，负责把规则引擎的诊断结果
 * 交给模型做深度改写。未配置 Key 时抛 IllegalStateException，由 Controller 转成业务提示。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiService {

    private final UserConfigService userConfigService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    private static final String SYSTEM_PROMPT = """
            你是一位资深提示词工程师，擅长把模糊、口语化的需求改写成结构化、可复用的高质量提示词。
            请基于用户提供的「原始提示词」和「本地规则引擎诊断结果」输出优化后的提示词。
            要求：
            1. 保留用户原意，不臆造用户未提供的关键事实；确实缺失的信息用 {{占位符}} 标注
            2. 采用结构化格式：角色 / 背景 / 任务 / 输入 / 输出要求 / 约束（按需取舍，不必全有）
            3. 语言与用户输入保持一致
            4. 直接输出优化后的提示词正文，不要任何寒暄、解释或代码块包裹
            """;

    /** 调用用户配置的接口，返回优化后的提示词文本 */
    public String optimize(Long userId, String prompt, String diagnose) throws Exception {
        UserConfig cfg = userConfigService.getOne(new LambdaQueryWrapper<UserConfig>()
                .eq(UserConfig::getUserId, userId));
        if (cfg == null || cfg.getApiKey() == null || cfg.getApiKey().isBlank()) {
            throw new IllegalStateException("尚未配置 AI 接口，请先到「设置」页填写 Base URL、API Key 与模型名称");
        }
        String base = cfg.getBaseUrl() == null || cfg.getBaseUrl().isBlank()
                ? "https://api.openai.com/v1" : cfg.getBaseUrl().trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        String model = cfg.getModel() == null || cfg.getModel().isBlank() ? "gpt-4o-mini" : cfg.getModel().trim();

        StringBuilder userContent = new StringBuilder("【原始提示词】\n").append(prompt);
        if (diagnose != null && !diagnose.isBlank()) {
            userContent.append("\n\n【本地规则引擎诊断结果】\n").append(diagnose);
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("temperature", 0.7);
        body.put("stream", false);
        body.put("messages", List.of(
                Map.of("role", "system", "content", SYSTEM_PROMPT),
                Map.of("role", "user", "content", userContent.toString())));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(base + "/chat/completions"))
                .timeout(Duration.ofSeconds(90))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + cfg.getApiKey().trim())
                .POST(HttpRequest.BodyPublishers.ofString(
                        objectMapper.writeValueAsString(body), StandardCharsets.UTF_8))
                .build();

        log.debug("调用大模型优化提示词：{} / {}", base, model);
        HttpResponse<String> resp = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (resp.statusCode() != 200) {
            throw new IllegalStateException("接口返回 " + resp.statusCode() + "：" + brief(resp.body()));
        }
        JsonNode root = objectMapper.readTree(resp.body());
        JsonNode content = root.path("choices").path(0).path("message").path("content");
        if (content.isMissingNode() || content.asText().isBlank()) {
            throw new IllegalStateException("接口未返回有效内容：" + brief(resp.body()));
        }
        return content.asText().trim();
    }

    private String brief(String s) {
        if (s == null) {
            return "";
        }
        return s.length() > 300 ? s.substring(0, 300) + "..." : s;
    }
}