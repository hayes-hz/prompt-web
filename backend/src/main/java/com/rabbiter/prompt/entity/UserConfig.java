package com.rabbiter.prompt.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户 AI 接口配置（OpenAI 兼容：baseUrl + apiKey + model）
 */
@Data
@TableName("t_user_config")
public class UserConfig {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String baseUrl;
    private String apiKey;
    private String model;
    private LocalDateTime updateTime;
}