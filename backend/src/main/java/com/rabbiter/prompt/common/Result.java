package com.rabbiter.prompt.common;

import lombok.Data;

/**
 * 统一返回结构：code 200 成功 / 400 业务失败 / 500 系统异常
 */
@Data
public class Result {
    private Integer code;
    private String msg;
    private Object data;
    private Long total;

    public static Result success() {
        Result r = new Result();
        r.setCode(200);
        r.setMsg("成功");
        return r;
    }

    public static Result success(Object data) {
        Result r = success();
        r.setData(data);
        return r;
    }

    public static Result success(Object data, Long total) {
        Result r = success(data);
        r.setTotal(total);
        return r;
    }

    /** 业务失败：有明确失败原因时使用，前端直接展示 msg */
    public static Result fail(String msg) {
        Result r = new Result();
        r.setCode(400);
        r.setMsg(msg);
        return r;
    }

    /** 系统异常 */
    public static Result error(String msg) {
        Result r = new Result();
        r.setCode(500);
        r.setMsg(msg);
        return r;
    }
}