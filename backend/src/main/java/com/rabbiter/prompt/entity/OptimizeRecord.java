package com.rabbiter.prompt.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 提示词优化记录（mode：local-本地规则 ai-大模型）
 */
@Data
@TableName("t_optimize_record")
public class OptimizeRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String rawPrompt;
    private String optimizedPrompt;
    private Integer score;
    private String dimensions;
    private String mode;
    private LocalDateTime createTime;
}