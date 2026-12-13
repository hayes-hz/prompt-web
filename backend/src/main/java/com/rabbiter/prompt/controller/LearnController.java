package com.rabbiter.prompt.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rabbiter.prompt.common.Result;
import com.rabbiter.prompt.entity.Lesson;
import com.rabbiter.prompt.entity.OptimizeRecord;
import com.rabbiter.prompt.entity.Stage;
import com.rabbiter.prompt.entity.User;
import com.rabbiter.prompt.entity.UserProgress;
import com.rabbiter.prompt.service.LessonService;
import com.rabbiter.prompt.service.OptimizeRecordService;
import com.rabbiter.prompt.service.StageService;
import com.rabbiter.prompt.service.UserProgressService;
import com.rabbiter.prompt.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 学习中心：阶段与课程、学习进度、首页统计
 */
@RestController
@RequiredArgsConstructor
public class LearnController {

    private final StageService stageService;
    private final LessonService lessonService;
    private final UserProgressService progressService;
    private final OptimizeRecordService optimizeRecordService;
    private final UserService userService;

    /** 仅管理员（roleId=1）可导入/删除课程文档 */
    private boolean isAdmin(Long userId) {
        if (userId == null) {
            return false;
        }
        User u = userService.getById(userId);
        return u != null && u.getRoleId() != null && u.getRoleId() == 1;
    }

    /** 重算阶段总时长（导入/删除课程后保持展示一致） */
    private void refreshStageMinutes(Long stageId) {
        if (stageId == null) {
            return;
        }
        int sum = lessonService.list(new LambdaQueryWrapper<Lesson>()
                        .select(Lesson::getDuration)
                        .eq(Lesson::getStageId, stageId))
                .stream().mapToInt(l -> l.getDuration() == null ? 0 : l.getDuration()).sum();
        Stage stage = stageService.getById(stageId);
        if (stage != null) {
            stage.setTotalMinutes(sum);
            stageService.updateById(stage);
        }
    }

    /** 学习中心：四阶段 + 每阶段课程骨架（不含正文，控制数据体积） */
    @GetMapping("/stage/list")
    public Result stageList() {
        List<Stage> stages = stageService.list(new LambdaQueryWrapper<Stage>().orderByAsc(Stage::getSortNo));
        List<Lesson> lessons = lessonService.list(new LambdaQueryWrapper<Lesson>()
                .select(Lesson::getId, Lesson::getStageId, Lesson::getTitle, Lesson::getSummary,
                        Lesson::getDuration, Lesson::getTags, Lesson::getSortNo)
                .orderByAsc(Lesson::getSortNo));
        List<Map<String, Object>> list = new ArrayList<>();
        for (Stage s : stages) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", s.getId());
            m.put("code", s.getCode());
            m.put("name", s.getName());
            m.put("subtitle", s.getSubtitle());
            m.put("description", s.getDescription());
            m.put("icon", s.getIcon());
            m.put("color", s.getColor());
            m.put("sortNo", s.getSortNo());
            m.put("totalMinutes", s.getTotalMinutes());
            m.put("lessons", lessons.stream().filter(l -> Objects.equals(l.getStageId(), s.getId())).toList());
            list.add(m);
        }
        return Result.success(list);
    }

    /** 课程详情：正文 + 好/坏示例 + 练习 + 上一节/下一节导航 */
    @GetMapping("/lesson/{id}")
    public Result lesson(@PathVariable Long id) {
        Lesson lesson = lessonService.getById(id);
        if (lesson == null) {
            return Result.fail("课程不存在");
        }
        Stage stage = stageService.getById(lesson.getStageId());
        List<Lesson> all = lessonService.list(new LambdaQueryWrapper<Lesson>()
                .select(Lesson::getId, Lesson::getSortNo)
                .orderByAsc(Lesson::getSortNo));
        int index = -1;
        for (int i = 0; i < all.size(); i++) {
            if (Objects.equals(all.get(i).getId(), id)) {
                index = i;
                break;
            }
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("lesson", lesson);
        m.put("stageName", stage == null ? "" : stage.getName());
        m.put("stageCode", stage == null ? "" : stage.getCode());
        m.put("stageColor", stage == null ? "" : stage.getColor());
        m.put("prevId", index > 0 ? all.get(index - 1).getId() : null);
        m.put("nextId", index >= 0 && index < all.size() - 1 ? all.get(index + 1).getId() : null);
        return Result.success(m);
    }

    /** 管理员：导入/更新自定义课程文档（content 为 Markdown 正文） */
    @PostMapping("/lesson/save")
    public Result saveLesson(@RequestParam Long userId, @RequestBody Lesson lesson) {
        if (!isAdmin(userId)) {
            return Result.fail("仅管理员可导入课程文档");
        }
        if (lesson.getStageId() == null || lesson.getTitle() == null || lesson.getTitle().isBlank()
                || lesson.getContent() == null || lesson.getContent().isBlank()) {
            return Result.fail("阶段、标题、正文不能为空");
        }
        if (lesson.getDuration() == null || lesson.getDuration() <= 0) {
            lesson.setDuration(10);
        }
        if (lesson.getId() == null) {
            // 新课程排到该阶段末尾
            Integer max = lessonService.list(new LambdaQueryWrapper<Lesson>()
                            .select(Lesson::getSortNo)
                            .eq(Lesson::getStageId, lesson.getStageId())
                            .orderByDesc(Lesson::getSortNo)
                            .last("limit 1"))
                    .stream().findFirst().map(Lesson::getSortNo).orElse(0);
            lesson.setSortNo((max == null ? 0 : max) + 1);
        }
        lessonService.saveOrUpdate(lesson);
        refreshStageMinutes(lesson.getStageId());
        return Result.success(lesson.getId());
    }

    /** 管理员：删除课程（连带清理学习进度） */
    @PostMapping("/lesson/delete")
    public Result deleteLesson(@RequestParam Long userId, @RequestParam Long id) {
        if (!isAdmin(userId)) {
            return Result.fail("仅管理员可删除课程");
        }
        Lesson lesson = lessonService.getById(id);
        if (lesson == null) {
            return Result.fail("课程不存在");
        }
        lessonService.removeById(id);
        progressService.remove(new LambdaQueryWrapper<UserProgress>().eq(UserProgress::getLessonId, id));
        refreshStageMinutes(lesson.getStageId());
        return Result.success();
    }

    /** 保存学习进度：已存在则更新状态，不存在则新增 */
    @PostMapping("/progress/save")
    public Result saveProgress(@RequestBody UserProgress p) {
        if (p.getUserId() == null || p.getLessonId() == null) {
            return Result.fail("参数不完整");
        }
        int status = p.getStatus() == null ? 1 : p.getStatus();
        UserProgress exists = progressService.getOne(new LambdaQueryWrapper<UserProgress>()
                .eq(UserProgress::getUserId, p.getUserId())
                .eq(UserProgress::getLessonId, p.getLessonId()));
        if (exists == null) {
            UserProgress save = new UserProgress();
            save.setUserId(p.getUserId());
            save.setLessonId(p.getLessonId());
            save.setStatus(status);
            progressService.save(save);
        } else if (!Objects.equals(exists.getStatus(), status)) {
            exists.setStatus(status);
            progressService.updateById(exists);
        }
        return Result.success();
    }

    /** 我的学习进度（全部记录） */
    @GetMapping("/progress/list")
    public Result progressList(@RequestParam Long userId) {
        return Result.success(progressService.list(new LambdaQueryWrapper<UserProgress>()
                .eq(UserProgress::getUserId, userId)
                .orderByDesc(UserProgress::getUpdateTime)));
    }

    /** 首页统计：课程完成度 + 各阶段进度 + 优化次数与平均分 + 近 7 日趋势 */
    @GetMapping("/stats/overview")
    public Result overview(@RequestParam Long userId) {
        List<Lesson> lessons = lessonService.list(new LambdaQueryWrapper<Lesson>().select(Lesson::getId, Lesson::getStageId));
        List<Stage> stages = stageService.list(new LambdaQueryWrapper<Stage>().orderByAsc(Stage::getSortNo));
        List<UserProgress> mine = progressService.list(new LambdaQueryWrapper<UserProgress>().eq(UserProgress::getUserId, userId));
        Set<Long> finishedIds = mine.stream()
                .filter(p -> p.getStatus() != null && p.getStatus() == 2)
                .map(UserProgress::getLessonId)
                .collect(Collectors.toSet());

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("lessonTotal", lessons.size());
        m.put("finished", finishedIds.size());
        m.put("learning", mine.stream().filter(p -> p.getStatus() != null && p.getStatus() == 1).count());

        List<Map<String, Object>> stageStats = new ArrayList<>();
        for (Stage s : stages) {
            List<Lesson> ofStage = lessons.stream().filter(l -> Objects.equals(l.getStageId(), s.getId())).toList();
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", s.getId());
            item.put("code", s.getCode());
            item.put("name", s.getName());
            item.put("color", s.getColor());
            item.put("total", ofStage.size());
            item.put("finished", ofStage.stream().filter(l -> finishedIds.contains(l.getId())).count());
            stageStats.add(item);
        }
        m.put("stageStats", stageStats);

        List<OptimizeRecord> records = optimizeRecordService.list(new LambdaQueryWrapper<OptimizeRecord>()
                .eq(OptimizeRecord::getUserId, userId));
        m.put("optimizeCount", records.size());
        m.put("avgScore", records.isEmpty() ? 0
                : Math.round(records.stream().mapToInt(r -> r.getScore() == null ? 0 : r.getScore()).average().orElse(0)));

        LocalDate today = LocalDate.now();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MM-dd");
        List<Map<String, Object>> recent7 = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("date", d.format(fmt));
            item.put("count", records.stream()
                    .filter(r -> r.getCreateTime() != null && r.getCreateTime().toLocalDate().equals(d))
                    .count());
            recent7.add(item);
        }
        m.put("recent7", recent7);
        return Result.success(m);
    }
}