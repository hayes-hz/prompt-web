package com.rabbiter.prompt;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 提示词学习平台 启动类
 */
@SpringBootApplication
@MapperScan("com.rabbiter.prompt.mapper")
public class PromptApplication {

    public static void main(String[] args) {
        SpringApplication.run(PromptApplication.class, args);
    }
}