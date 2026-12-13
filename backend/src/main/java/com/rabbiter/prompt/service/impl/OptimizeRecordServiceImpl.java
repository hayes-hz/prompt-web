package com.rabbiter.prompt.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rabbiter.prompt.entity.OptimizeRecord;
import com.rabbiter.prompt.mapper.OptimizeRecordMapper;
import com.rabbiter.prompt.service.OptimizeRecordService;
import org.springframework.stereotype.Service;

@Service
public class OptimizeRecordServiceImpl extends ServiceImpl<OptimizeRecordMapper, OptimizeRecord> implements OptimizeRecordService {
}