package com.rabbiter.prompt.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rabbiter.prompt.common.Result;
import com.rabbiter.prompt.entity.UserConfig;
import com.rabbiter.prompt.service.AiService;
import com.rabbiter.prompt.service.UserConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * AI 能力：接口配置 + 大模型深度优化提示词
 */
@RestController
@RequestMapping("/ai")
@RequiredArgsConstructor
public class AiController {

    private final UserConfigService userConfigService;
    private final AiService aiService;

    /** 读取 AI 配置：API Key 打码返回，仅用于回显 */
    @GetMapping("/config")
    public Result getConfig(@RequestParam Long userId) {
        UserConfig cfg = userConfigService.getOne(new LambdaQueryWrapper<UserConfig>()
                .eq(UserConfig::getUserId, userId));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("baseUrl", cfg == null || cfg.getBaseUrl() == null ? "" : cfg.getBaseUrl());
        m.put("model", cfg == null || cfg.getModel() == null ? "" : cfg.getModel());
        m.put("apiKey", cfg == null ? "" : mask(cfg.getApiKey()));
        m.put("hasKey", cfg != null && cfg.getApiKey() != null && !cfg.getApiKey().isBlank());
        return Result.success(m);
    }

    /** 保存 AI 配置（API Key 若回传的是打码值则保持原值不变） */
    @PostMapping("/config/save")
    public Result saveConfig(@RequestBody UserConfig cfg) {
        if (cfg.getUserId() == null) {
            return Result.fail("参数不完整");
        }
        UserConfig db = userConfigService.getOne(new LambdaQueryWrapper<UserConfig>()
                .eq(UserConfig::getUserId, cfg.getUserId()));
        String key = cfg.getApiKey() == null ? "" : cfg.getApiKey().trim();
        boolean keepKey = db != null && !key.isBlank() && key.equals(mask(db.getApiKey()));
        if (key.isBlank()) {
            keepKey = true; // 留空视为不修改
        }
        if (db == null) {
            UserConfig save = new UserConfig();
            save.setUserId(cfg.getUserId());
            save.setBaseUrl(cfg.getBaseUrl());
            save.setModel(cfg.getModel());
            save.setApiKey(keepKey ? null : key);
            return userConfigService.save(save) ? Result.success() : Result.fail("保存失败，请稍后重试");
        }
        db.setBaseUrl(cfg.getBaseUrl());
        db.setModel(cfg.getModel());
        if (!keepKey) {
            db.setApiKey(key);
        }
        return userConfigService.updateById(db) ? Result.success() : Result.fail("保存失败，请稍后重试");
    }

    /** AI 深度优化：由服务端代理调用用户配置的 OpenAI 兼容接口（避免浏览器跨域与 Key 暴露） */
    @PostMapping("/optimize")
    public Result optimize(@RequestBody Map<String, Object> body) {
        Object userIdObj = body.get("userId");
        Object promptObj = body.get("prompt");
        if (userIdObj == null || promptObj == null || String.valueOf(promptObj).isBlank()) {
            return Result.fail("请先输入需要优化的提示词");
        }
        Long userId = Long.valueOf(String.valueOf(userIdObj));
        String prompt = String.valueOf(promptObj);
        Object diagObj = body.get("diagnose");
        String diagnose = diagObj == null ? "" : String.valueOf(diagObj);
        try {
            return Result.success(aiService.optimize(userId, prompt, diagnose));
        } catch (IllegalStateException e) {
            return Result.fail(e.getMessage());
        } catch (Exception e) {
            return Result.error("AI 优化失败：" + e.getMessage());
        }
    }

    /** Key 打码：sk-1234567890abcd -> sk-1****abcd */
    private String mask(String key) {
        if (key == null || key.isBlank()) {
            return "";
        }
        if (key.length() <= 8) {
            return "****";
        }
        return key.substring(0, 4) + "****" + key.substring(key.length() - 4);
    }
}