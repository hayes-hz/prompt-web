package com.rabbiter.prompt.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学习进度（status：1-学习中 2-已完成）
 */
@Data
@TableName("t_user_progress")
public class UserProgress {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long lessonId;
    private Integer status;
    private LocalDateTime updateTime;
}