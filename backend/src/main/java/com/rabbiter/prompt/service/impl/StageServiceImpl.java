package com.rabbiter.prompt.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rabbiter.prompt.entity.Stage;
import com.rabbiter.prompt.mapper.StageMapper;
import com.rabbiter.prompt.service.StageService;
import org.springframework.stereotype.Service;

@Service
public class StageServiceImpl extends ServiceImpl<StageMapper, Stage> implements StageService {
}