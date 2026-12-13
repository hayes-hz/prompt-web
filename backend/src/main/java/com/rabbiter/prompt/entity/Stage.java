package com.rabbiter.prompt.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 学习阶段（基础 / 进阶 / 高级 / 精通）
 */
@Data
@TableName("t_stage")
public class Stage {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String code;
    private String name;
    private String subtitle;
    private String description;
    private String icon;
    private String color;
    private Integer sortNo;
    private Integer totalMinutes;
}