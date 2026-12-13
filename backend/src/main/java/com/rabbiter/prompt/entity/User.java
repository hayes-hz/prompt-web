package com.rabbiter.prompt.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户（role_id：1-管理员 2-学员）
 */
@Data
@TableName("t_user")
public class User {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String no;
    private String password;
    private String name;
    private Integer roleId;
    private String avatar;
    private LocalDateTime createTime;
}