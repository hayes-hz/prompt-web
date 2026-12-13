package com.rabbiter.prompt.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rabbiter.prompt.entity.UserProgress;
import com.rabbiter.prompt.mapper.UserProgressMapper;
import com.rabbiter.prompt.service.UserProgressService;
import org.springframework.stereotype.Service;

@Service
public class UserProgressServiceImpl extends ServiceImpl<UserProgressMapper, UserProgress> implements UserProgressService {
}