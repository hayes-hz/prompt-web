package com.rabbiter.prompt.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rabbiter.prompt.entity.UserConfig;
import com.rabbiter.prompt.mapper.UserConfigMapper;
import com.rabbiter.prompt.service.UserConfigService;
import org.springframework.stereotype.Service;

@Service
public class UserConfigServiceImpl extends ServiceImpl<UserConfigMapper, UserConfig> implements UserConfigService {
}