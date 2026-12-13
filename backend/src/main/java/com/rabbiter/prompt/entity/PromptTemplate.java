package com.rabbiter.prompt.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 提示词模板（user_id=0 表示系统内置）
 */
@Data
@TableName("t_prompt_template")
public class PromptTemplate {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String title;
    private String category;
    private String scene;
    private String content;
    private String tips;
    private String tags;
    private Integer useCount;
    private Long userId;
    private LocalDateTime createTime;
}