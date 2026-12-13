package com.rabbiter.prompt.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 课程（content 为 Markdown 正文）
 */
@Data
@TableName("t_lesson")
public class Lesson {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long stageId;
    private String title;
    private String summary;
    private Integer duration;
    private String tags;
    private String content;
    private String goodCase;
    private String badCase;
    private String exercise;
    private Integer sortNo;
}