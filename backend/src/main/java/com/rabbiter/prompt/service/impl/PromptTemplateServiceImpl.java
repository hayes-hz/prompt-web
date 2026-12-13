package com.rabbiter.prompt.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rabbiter.prompt.entity.PromptTemplate;
import com.rabbiter.prompt.mapper.PromptTemplateMapper;
import com.rabbiter.prompt.service.PromptTemplateService;
import org.springframework.stereotype.Service;

@Service
public class PromptTemplateServiceImpl extends ServiceImpl<PromptTemplateMapper, PromptTemplate> implements PromptTemplateService {
}