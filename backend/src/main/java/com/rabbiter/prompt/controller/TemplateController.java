package com.rabbiter.prompt.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rabbiter.prompt.common.Result;
import com.rabbiter.prompt.entity.PromptTemplate;
import com.rabbiter.prompt.service.PromptTemplateService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Objects;

/**
 * 提示词模板库：系统内置模板 + 学员自建模板
 */
@RestController
@RequestMapping("/template")
@RequiredArgsConstructor
public class TemplateController {

    private final PromptTemplateService templateService;

    /** 模板列表：系统内置 + 我的模板，可按分类筛选 */
    @GetMapping("/list")
    public Result list(@RequestParam(required = false) String category,
                       @RequestParam(required = false) Long userId) {
        LambdaQueryWrapper<PromptTemplate> qw = new LambdaQueryWrapper<>();
        if (userId != null && userId > 0) {
            qw.and(w -> w.eq(PromptTemplate::getUserId, 0L).or().eq(PromptTemplate::getUserId, userId));
        } else {
            qw.eq(PromptTemplate::getUserId, 0L);
        }
        if (category != null && !category.isBlank() && !"全部".equals(category)) {
            qw.eq(PromptTemplate::getCategory, category);
        }
        qw.orderByDesc(PromptTemplate::getUseCount).orderByAsc(PromptTemplate::getId);
        return Result.success(templateService.list(qw));
    }

    /** 保存模板：id 为空新增（归属当前学员），否则更新（仅限本人） */
    @PostMapping("/save")
    public Result save(@RequestBody PromptTemplate t) {
        if (t.getUserId() == null || t.getUserId() <= 0) {
            return Result.fail("参数不完整");
        }
        if (isBlank(t.getTitle()) || isBlank(t.getContent())) {
            return Result.fail("标题和模板内容不能为空");
        }
        if (t.getId() == null) {
            PromptTemplate save = new PromptTemplate();
            save.setTitle(t.getTitle().trim());
            save.setCategory(isBlank(t.getCategory()) ? "我的模板" : t.getCategory());
            save.setScene(t.getScene());
            save.setContent(t.getContent());
            save.setTips(t.getTips());
            save.setTags(t.getTags());
            save.setUseCount(0);
            save.setUserId(t.getUserId());
            save.setCreateTime(LocalDateTime.now());
            return templateService.save(save) ? Result.success() : Result.fail("保存失败，请稍后重试");
        }
        PromptTemplate db = templateService.getById(t.getId());
        if (db == null) {
            return Result.fail("模板不存在");
        }
        if (!Objects.equals(db.getUserId(), t.getUserId())) {
            return Result.fail("只能修改自己创建的模板");
        }
        db.setTitle(t.getTitle().trim());
        db.setCategory(t.getCategory());
        db.setScene(t.getScene());
        db.setContent(t.getContent());
        db.setTips(t.getTips());
        db.setTags(t.getTags());
        return templateService.updateById(db) ? Result.success() : Result.fail("保存失败，请稍后重试");
    }

    /** 删除我的模板（系统内置模板不可删除） */
    @PostMapping("/delete")
    public Result delete(@RequestBody Map<String, Object> body) {
        Long id = toLong(body.get("id"));
        Long userId = toLong(body.get("userId"));
        if (id == null || userId == null) {
            return Result.fail("参数不完整");
        }
        PromptTemplate db = templateService.getById(id);
        if (db == null) {
            return Result.fail("模板不存在");
        }
        if (!Objects.equals(db.getUserId(), userId)) {
            return Result.fail("只能删除自己创建的模板");
        }
        return templateService.removeById(id) ? Result.success() : Result.fail("删除失败，请稍后重试");
    }

    /** 使用模板：使用次数 +1 */
    @PostMapping("/use/{id}")
    public Result use(@PathVariable Long id) {
        PromptTemplate db = templateService.getById(id);
        if (db == null) {
            return Result.fail("模板不存在");
        }
        db.setUseCount((db.getUseCount() == null ? 0 : db.getUseCount()) + 1);
        templateService.updateById(db);
        return Result.success();
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private Long toLong(Object o) {
        return o == null ? null : Long.valueOf(String.valueOf(o));
    }
}