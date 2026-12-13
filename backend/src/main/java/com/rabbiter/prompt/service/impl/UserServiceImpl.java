package com.rabbiter.prompt.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rabbiter.prompt.entity.User;
import com.rabbiter.prompt.mapper.UserMapper;
import com.rabbiter.prompt.service.UserService;
import org.springframework.stereotype.Service;

@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {
}