package com.examflow.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.examflow.common.BusinessException;
import com.examflow.common.PageResult;
import com.examflow.dto.QuestionDtos.OptionItem;
import com.examflow.dto.QuestionDtos.QuestionRequest;
import com.examflow.dto.QuestionDtos.QuestionView;
import com.examflow.entity.QuestionEntity;
import com.examflow.mapper.QuestionMapper;
import com.examflow.security.AuthContext;
import com.examflow.security.Role;
import com.examflow.util.JsonUtil;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class QuestionService {
    private static final Set<String> TYPES = Set.of("SINGLE", "MULTIPLE", "TRUE_FALSE");
    private static final Set<String> DIFFICULTIES = Set.of("EASY", "MEDIUM", "HARD");

    private final QuestionMapper questionMapper;

    public QuestionService(QuestionMapper questionMapper) {
        this.questionMapper = questionMapper;
    }

    public PageResult<QuestionView> list(
            String keyword, String category, String type, String difficulty, long page, long size, boolean publicOnly) {
        long safePage = Math.max(1, page);
        long safeSize = Math.min(100, Math.max(1, size));
        LambdaQueryWrapper<QuestionEntity> query =
                new LambdaQueryWrapper<QuestionEntity>().eq(QuestionEntity::getDeleted, false);
        if (!publicOnly) {
            applyOwnerScope(query);
        }
        if (StringUtils.hasText(keyword)) {
            query.like(QuestionEntity::getContent, keyword.trim());
        }
        if (StringUtils.hasText(category)) {
            query.eq(QuestionEntity::getCategory, category.trim());
        }
        if (StringUtils.hasText(type)) {
            query.eq(QuestionEntity::getType, type.trim().toUpperCase(Locale.ROOT));
        }
        if (StringUtils.hasText(difficulty)) {
            query.eq(QuestionEntity::getDifficulty, difficulty.trim().toUpperCase(Locale.ROOT));
        }
        long total = questionMapper.selectCount(query);
        query.orderByDesc(QuestionEntity::getUpdatedAt).last("LIMIT " + (safePage - 1) * safeSize + "," + safeSize);
        List<QuestionView> records = questionMapper.selectList(query).stream()
                .map(QuestionService::toView)
                .toList();
        return new PageResult<>(records, total, safePage, safeSize);
    }

    public QuestionView get(Long id, boolean publicOnly) {
        QuestionEntity entity = require(id);
        if (publicOnly) {
            throw BusinessException.forbidden("题目原文受保护");
        }
        checkOwnership(entity);
        return toView(entity);
    }

    @Transactional
    public QuestionView create(QuestionRequest request) {
        validate(request);
        QuestionEntity entity = build(new QuestionEntity(), request);
        entity.setCreatedBy(AuthContext.get().id());
        entity.setDeleted(false);
        questionMapper.insert(entity);
        return toView(questionMapper.selectById(entity.getId()));
    }

    @Transactional
    public QuestionView update(Long id, QuestionRequest request) {
        validate(request);
        QuestionEntity existing = require(id);
        checkOwnership(existing);
        build(existing, request);
        existing.setUpdatedAt(LocalDateTime.now());
        questionMapper.updateById(existing);
        return toView(questionMapper.selectById(id));
    }

    @Transactional
    public void delete(Long id) {
        QuestionEntity existing = require(id);
        checkOwnership(existing);
        existing.setDeleted(true);
        existing.setUpdatedAt(LocalDateTime.now());
        questionMapper.updateById(existing);
    }

    public List<QuestionEntity> findAvailableForTeacher(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        if (new HashSet<>(ids).size() != ids.size()) {
            throw BusinessException.badRequest("同一道题不能重复加入试卷");
        }
        var query = new LambdaQueryWrapper<QuestionEntity>()
                .in(QuestionEntity::getId, ids)
                .eq(QuestionEntity::getDeleted, false);
        applyOwnerScope(query);
        List<QuestionEntity> found = questionMapper.selectList(query);
        if (found.size() != ids.size()) {
            throw BusinessException.badRequest("部分题目不存在、已删除或无权访问");
        }
        Map<Long, QuestionEntity> byId = new LinkedHashMap<>();
        found.forEach(item -> byId.put(item.getId(), item));
        return ids.stream().map(byId::get).toList();
    }

    public static void validate(QuestionRequest request) {
        if (!TYPES.contains(request.type())) {
            throw BusinessException.badRequest("题型必须为 SINGLE、MULTIPLE 或 TRUE_FALSE");
        }
        if (!DIFFICULTIES.contains(request.difficulty())) {
            throw BusinessException.badRequest("难度必须为 EASY、MEDIUM 或 HARD");
        }
        List<OptionItem> options = request.options();
        Set<String> keys = new HashSet<>();
        for (OptionItem option : options) {
            String key = option.key().trim().toUpperCase(Locale.ROOT);
            if (keys.add(key) == false) {
                throw BusinessException.badRequest("选项标识不能重复");
            }
        }
        if ("TRUE_FALSE".equals(request.type()) && options.size() != 2) {
            throw BusinessException.badRequest("判断题必须恰好包含两个选项");
        }
        List<String> answers = request.correctAnswers().stream()
                .map(value -> value.trim().toUpperCase(Locale.ROOT))
                .distinct()
                .toList();
        if (answers.size() != request.correctAnswers().size()) {
            throw BusinessException.badRequest("正确答案不能重复");
        }
        if (!keys.containsAll(answers)) {
            throw BusinessException.badRequest("正确答案包含不存在的选项");
        }
        if (!"MULTIPLE".equals(request.type()) && answers.size() != 1) {
            throw BusinessException.badRequest("单选题和判断题只能有一个正确答案");
        }
        if ("MULTIPLE".equals(request.type()) && answers.size() < 2) {
            throw BusinessException.badRequest("多选题至少需要两个正确答案");
        }
    }

    public static QuestionView toView(QuestionEntity entity) {
        OptionItem[] optionArray = JsonUtil.fromJson(entity.getOptionsJson(), OptionItem[].class);
        return new QuestionView(
                entity.getId(),
                entity.getContent(),
                entity.getType(),
                List.of(optionArray),
                JsonUtil.stringList(entity.getCorrectAnswerJson()),
                entity.getAnalysis(),
                entity.getCategory(),
                entity.getDifficulty(),
                entity.getCreatedBy(),
                entity.getCreatedAt(),
                entity.getUpdatedAt());
    }

    private QuestionEntity build(QuestionEntity entity, QuestionRequest request) {
        List<OptionItem> normalizedOptions = request.options().stream()
                .map(option -> new OptionItem(
                        option.key().trim().toUpperCase(Locale.ROOT),
                        option.text().trim()))
                .toList();
        Map<String, Integer> order = new LinkedHashMap<>();
        for (int index = 0; index < normalizedOptions.size(); index++) {
            order.put(normalizedOptions.get(index).key(), index);
        }
        List<String> normalizedAnswers = new ArrayList<>(request.correctAnswers().stream()
                .map(answer -> answer.trim().toUpperCase(Locale.ROOT))
                .distinct()
                .toList());
        normalizedAnswers.sort(Comparator.comparingInt(value -> order.get(value)));
        entity.setContent(request.content().trim());
        entity.setType(request.type());
        entity.setOptionsJson(JsonUtil.toJson(normalizedOptions));
        entity.setCorrectAnswerJson(JsonUtil.toJson(normalizedAnswers));
        entity.setAnalysis(
                StringUtils.hasText(request.analysis()) ? request.analysis().trim() : null);
        entity.setCategory(request.category().trim());
        entity.setDifficulty(request.difficulty());
        return entity;
    }

    private QuestionEntity require(Long id) {
        QuestionEntity entity = questionMapper.selectById(id);
        if (entity == null || Boolean.TRUE.equals(entity.getDeleted())) {
            throw BusinessException.notFound("题目不存在");
        }
        return entity;
    }

    private void applyOwnerScope(LambdaQueryWrapper<QuestionEntity> query) {
        if (AuthContext.get().role() == Role.TEACHER) {
            query.eq(QuestionEntity::getCreatedBy, AuthContext.get().id());
        }
    }

    private void checkOwnership(QuestionEntity entity) {
        if (AuthContext.get().role() != Role.ADMIN
                && !entity.getCreatedBy().equals(AuthContext.get().id())) {
            throw BusinessException.forbidden("无权访问其他教师的题目");
        }
    }
}
