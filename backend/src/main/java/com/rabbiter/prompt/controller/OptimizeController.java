package com.rabbiter.prompt.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rabbiter.prompt.common.Result;
import com.rabbiter.prompt.entity.OptimizeRecord;
import com.rabbiter.prompt.service.OptimizeRecordService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 提示词优化记录：保存 / 历史 / 删除
 */
@RestController
@RequestMapping("/optimize")
@RequiredArgsConstructor
public class OptimizeController {

    private final OptimizeRecordService optimizeRecordService;

    /** 保存一条优化记录 */
    @PostMapping("/save")
    public Result save(@RequestBody OptimizeRecord r) {
        if (r.getUserId() == null) {
            return Result.fail("参数不完整");
        }
        if (r.getRawPrompt() == null || r.getRawPrompt().isBlank()) {
            return Result.fail("原始提示词不能为空");
        }
        OptimizeRecord save = new OptimizeRecord();
        save.setUserId(r.getUserId());
        save.setRawPrompt(r.getRawPrompt());
        save.setOptimizedPrompt(r.getOptimizedPrompt());
        save.setScore(r.getScore() == null ? 0 : r.getScore());
        save.setDimensions(r.getDimensions());
        save.setMode(r.getMode() == null ? "local" : r.getMode());
        save.setCreateTime(LocalDateTime.now());
        return optimizeRecordService.save(save) ? Result.success(save.getId()) : Result.fail("保存失败，请稍后重试");
    }

    /** 优化历史（默认最近 50 条） */
    @GetMapping("/list")
    public Result list(@RequestParam Long userId) {
        List<OptimizeRecord> all = optimizeRecordService.list(new LambdaQueryWrapper<OptimizeRecord>()
                .eq(OptimizeRecord::getUserId, userId)
                .orderByDesc(OptimizeRecord::getCreateTime));
        return Result.success(all.size() > 50 ? all.subList(0, 50) : all);
    }

    /** 删除一条优化记录 */
    @PostMapping("/delete")
    public Result delete(@RequestBody Map<String, Object> body) {
        Object idObj = body.get("id");
        Object userIdObj = body.get("userId");
        if (idObj == null || userIdObj == null) {
            return Result.fail("参数不完整");
        }
        Long id = Long.valueOf(String.valueOf(idObj));
        Long userId = Long.valueOf(String.valueOf(userIdObj));
        OptimizeRecord db = optimizeRecordService.getById(id);
        if (db == null) {
            return Result.fail("记录不存在");
        }
        if (!Objects.equals(db.getUserId(), userId)) {
            return Result.fail("只能删除自己的记录");
        }
        return optimizeRecordService.removeById(id) ? Result.success() : Result.fail("删除失败，请稍后重试");
    }
}