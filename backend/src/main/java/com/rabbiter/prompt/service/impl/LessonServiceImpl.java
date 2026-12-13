package com.rabbiter.prompt.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rabbiter.prompt.entity.Lesson;
import com.rabbiter.prompt.mapper.LessonMapper;
import com.rabbiter.prompt.service.LessonService;
import org.springframework.stereotype.Service;

@Service
public class LessonServiceImpl extends ServiceImpl<LessonMapper, Lesson> implements LessonService {
}