package com.rabbiter.prompt.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rabbiter.prompt.common.Result;
import com.rabbiter.prompt.entity.User;
import com.rabbiter.prompt.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 认证：登录 / 注册
 */
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    /** 登录：账号密码校验，返回身份信息 */
    @PostMapping("/login")
    public Result login(@RequestBody User user) {
        if (isBlank(user.getNo()) || isBlank(user.getPassword())) {
            return Result.fail("账号和密码不能为空");
        }
        User one = userService.getOne(new LambdaQueryWrapper<User>().eq(User::getNo, user.getNo().trim()));
        if (one == null || !one.getPassword().equals(user.getPassword())) {
            return Result.fail("账号或密码错误");
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", one.getId());
        m.put("no", one.getNo());
        m.put("name", one.getName());
        m.put("roleId", one.getRoleId());
        m.put("avatar", one.getAvatar());
        return Result.success(m);
    }

    /** 注册：账号查重后新增学员账号（角色由服务端写死为 2，不信任前端传值） */
    @PostMapping("/register")
    public Result register(@RequestBody User user) {
        if (isBlank(user.getNo()) || isBlank(user.getPassword())) {
            return Result.fail("账号和密码不能为空");
        }
        if (user.getNo().trim().length() < 3) {
            return Result.fail("账号至少 3 位");
        }
        if (user.getPassword().length() < 6) {
            return Result.fail("密码至少 6 位");
        }
        String no = user.getNo().trim();
        User exists = userService.getOne(new LambdaQueryWrapper<User>().eq(User::getNo, no));
        if (exists != null) {
            return Result.fail("该账号已被注册");
        }
        String name = isBlank(user.getName()) ? no : user.getName().trim();
        User save = new User();
        save.setNo(no);
        save.setPassword(user.getPassword());
        save.setName(name);
        save.setRoleId(2);
        save.setAvatar(name.substring(0, 1));
        save.setCreateTime(LocalDateTime.now());
        return userService.save(save) ? Result.success() : Result.fail("注册失败，请稍后重试");
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}