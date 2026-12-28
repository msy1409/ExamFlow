package com.examflow.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.examflow.common.BusinessException;
import com.examflow.common.ErrorCode;
import com.examflow.common.PageResult;
import com.examflow.dto.PaperDtos.PaperQuestionInput;
import com.examflow.dto.PaperDtos.PaperQuestionView;
import com.examflow.dto.PaperDtos.PaperRequest;
import com.examflow.dto.PaperDtos.PaperView;
import com.examflow.dto.PaperDtos.RandomFailure;
import com.examflow.dto.PaperDtos.RandomPaperRequest;
import com.examflow.dto.PaperDtos.RandomRule;
import com.examflow.entity.ExamEntity;
import com.examflow.entity.PaperEntity;
import com.examflow.entity.PaperQuestionEntity;
import com.examflow.entity.QuestionEntity;
import com.examflow.mapper.ExamMapper;
import com.examflow.mapper.PaperMapper;
import com.examflow.mapper.PaperQuestionMapper;
import com.examflow.mapper.QuestionMapper;
import com.examflow.security.AuthContext;
import com.examflow.security.Role;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class PaperService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final PaperMapper paperMapper;
    private final PaperQuestionMapper paperQuestionMapper;
    private final QuestionMapper questionMapper;
    private final QuestionService questionService;
    private final ExamMapper examMapper;

    public PaperService(
            PaperMapper paperMapper,
            PaperQuestionMapper paperQuestionMapper,
            QuestionMapper questionMapper,
            QuestionService questionService,
            ExamMapper examMapper) {
        this.paperMapper = paperMapper;
        this.paperQuestionMapper = paperQuestionMapper;
        this.questionMapper = questionMapper;
        this.questionService = questionService;
        this.examMapper = examMapper;
    }

    public PageResult<PaperView> list(String keyword, long page, long size) {
        long safePage = Math.max(1, page);
        long safeSize = Math.min(100, Math.max(1, size));
        LambdaQueryWrapper<PaperEntity> query =
                new LambdaQueryWrapper<PaperEntity>().eq(PaperEntity::getDeleted, false);
        applyOwnerScope(query);
        if (StringUtils.hasText(keyword)) {
            query.like(PaperEntity::getName, keyword.trim());
        }
        long total = paperMapper.selectCount(query);
        query.orderByDesc(PaperEntity::getUpdatedAt).last("LIMIT " + (safePage - 1) * safeSize + "," + safeSize);
        List<PaperView> records =
                paperMapper.selectList(query).stream().map(this::toView).toList();
        return new PageResult<>(records, total, safePage, safeSize);
    }

    public PaperView get(Long id) {
        return toView(requireOwned(id));
    }

    @Transactional
    public PaperView create(PaperRequest request) {
        List<QuestionEntity> questions = validateQuestionInputs(request);
        BigDecimal total = totalScore(request.questions());
        validateScores(request.passScore(), total);
        PaperEntity paper = new PaperEntity();
        applyPaper(paper, request.name(), request.description(), request.durationMinutes(), request.passScore(), total);
        paper.setCreatedBy(AuthContext.get().id());
        paper.setStatus("DRAFT");
        paper.setDeleted(false);
        paperMapper.insert(paper);
        insertPaperQuestions(paper.getId(), request.questions(), questions);
        return toView(paperMapper.selectById(paper.getId()));
    }

    @Transactional
    public PaperView update(Long id, PaperRequest request) {
        PaperEntity paper = requireOwned(id);
        validateQuestionInputs(request);
        BigDecimal total = totalScore(request.questions());
        validateScores(request.passScore(), total);
        applyPaper(paper, request.name(), request.description(), request.durationMinutes(), request.passScore(), total);
        paper.setUpdatedAt(LocalDateTime.now());
        paperMapper.updateById(paper);
        paperQuestionMapper.delete(
                new LambdaQueryWrapper<PaperQuestionEntity>().eq(PaperQuestionEntity::getPaperId, id));
        insertPaperQuestions(id, request.questions(), null);
        return toView(paperMapper.selectById(id));
    }

    @Transactional
    public void delete(Long id) {
        PaperEntity paper = requireOwned(id);
        Long examCount = examMapper.selectCount(new LambdaQueryWrapper<ExamEntity>().eq(ExamEntity::getPaperId, id));
        if (examCount > 0) {
            throw BusinessException.conflict("试卷已被考试引用，不能删除；可保留历史试卷");
        }
        paper.setDeleted(true);
        paper.setUpdatedAt(LocalDateTime.now());
        paperMapper.updateById(paper);
    }

    @Transactional
    public PaperView createRandom(RandomPaperRequest request) {
        if (request.rules().size() > 100) {
            throw BusinessException.badRequest("抽题规则不能超过 100 条");
        }
        Set<Long> selected = new HashSet<>();
        List<RandomRule> selectedRules = new ArrayList<>();
        List<QuestionEntity> selectedQuestions = new ArrayList<>();
        for (RandomRule rule : request.rules()) {
            String normalizedType = rule.type().toUpperCase(Locale.ROOT);
            String normalizedDifficulty = rule.difficulty().toUpperCase(Locale.ROOT);
            if (!Set.of("SINGLE", "MULTIPLE", "TRUE_FALSE").contains(normalizedType)
                    || !Set.of("EASY", "MEDIUM", "HARD").contains(normalizedDifficulty)) {
                throw BusinessException.badRequest("抽题规则包含无效的题型或难度");
            }
            var query = new LambdaQueryWrapper<QuestionEntity>()
                    .eq(QuestionEntity::getDeleted, false)
                    .eq(QuestionEntity::getCategory, rule.category().trim())
                    .eq(QuestionEntity::getType, normalizedType)
                    .eq(QuestionEntity::getDifficulty, normalizedDifficulty);
            if (AuthContext.get().role() == Role.TEACHER) {
                query.eq(QuestionEntity::getCreatedBy, AuthContext.get().id());
            }
            List<QuestionEntity> candidates = new ArrayList<>(questionMapper.selectList(query).stream()
                    .filter(item -> !selected.contains(item.getId()))
                    .toList());
            if (candidates.size() < rule.count()) {
                int missing = rule.count() - candidates.size();
                RandomFailure failure = new RandomFailure(
                        rule.category().trim(),
                        normalizedType,
                        normalizedDifficulty,
                        rule.count(),
                        candidates.size(),
                        missing,
                        "分类「" + rule.category().trim() + "」、题型 " + normalizedType + "、难度 "
                                + normalizedDifficulty + " 需要 " + rule.count() + " 题，实际可用 "
                                + candidates.size() + " 题，缺少 " + missing + " 题");
                throw new BusinessException(ErrorCode.CONFLICT, failure.message());
            }
            Collections.shuffle(candidates, RANDOM);
            List<QuestionEntity> chosen = candidates.subList(0, rule.count());
            for (QuestionEntity question : chosen) {
                selected.add(question.getId());
                selectedQuestions.add(question);
                selectedRules.add(
                        new RandomRule(rule.category().trim(), normalizedType, normalizedDifficulty, 1, rule.score()));
            }
        }
        if (selectedQuestions.isEmpty()) {
            throw BusinessException.badRequest("抽题结果为空");
        }
        BigDecimal total = selectedRules.stream().map(RandomRule::score).reduce(BigDecimal.ZERO, BigDecimal::add);
        validateScores(request.passScore(), total);
        PaperEntity paper = new PaperEntity();
        applyPaper(paper, request.name(), request.description(), request.durationMinutes(), request.passScore(), total);
        paper.setCreatedBy(AuthContext.get().id());
        paper.setStatus("DRAFT");
        paper.setDeleted(false);
        paperMapper.insert(paper);
        List<PaperQuestionInput> inputs = new ArrayList<>();
        for (int index = 0; index < selectedQuestions.size(); index++) {
            inputs.add(new PaperQuestionInput(
                    selectedQuestions.get(index).getId(),
                    selectedRules.get(index).score()));
        }
        insertPaperQuestions(paper.getId(), inputs, selectedQuestions);
        return toView(paperMapper.selectById(paper.getId()));
    }

    private List<QuestionEntity> validateQuestionInputs(PaperRequest request) {
        validateNameAndScore(request);
        if (request.questions().size() > 500) {
            throw BusinessException.badRequest("试卷题目不能超过 500 道");
        }
        List<Long> ids =
                request.questions().stream().map(PaperQuestionInput::questionId).toList();
        if (new HashSet<>(ids).size() != ids.size()) {
            throw BusinessException.badRequest("同一道题不能重复加入试卷");
        }
        if (request.passScore().compareTo(totalScore(request.questions())) > 0) {
            throw BusinessException.badRequest("及格分不能高于试卷总分");
        }
        return questionService.findAvailableForTeacher(ids);
    }

    private void validateNameAndScore(PaperRequest request) {
        if (request.durationMinutes() == null || request.durationMinutes() < 1 || request.durationMinutes() > 600) {
            throw BusinessException.badRequest("考试时长必须在 1-600 分钟之间");
        }
        if (request.passScore().signum() < 0) {
            throw BusinessException.badRequest("及格分不能小于 0");
        }
    }

    private void applyPaper(
            PaperEntity paper,
            String name,
            String description,
            Integer duration,
            BigDecimal passScore,
            BigDecimal total) {
        paper.setName(name.trim());
        paper.setDescription(StringUtils.hasText(description) ? description.trim() : null);
        paper.setDurationMinutes(duration);
        paper.setPassScore(passScore);
        paper.setTotalScore(total);
    }

    private BigDecimal totalScore(List<PaperQuestionInput> questions) {
        return questions.stream().map(PaperQuestionInput::score).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void validateScores(BigDecimal pass, BigDecimal total) {
        if (pass == null || pass.signum() < 0 || total.signum() <= 0 || pass.compareTo(total) > 0) {
            throw BusinessException.badRequest("分数设置无效：及格分须在 0 与总分之间");
        }
    }

    private void insertPaperQuestions(
            Long paperId, List<PaperQuestionInput> inputs, List<QuestionEntity> ignoredQuestions) {
        for (int index = 0; index < inputs.size(); index++) {
            PaperQuestionInput input = inputs.get(index);
            PaperQuestionEntity item = new PaperQuestionEntity();
            item.setPaperId(paperId);
            item.setQuestionId(input.questionId());
            item.setScore(input.score());
            item.setSortOrder(index + 1);
            paperQuestionMapper.insert(item);
        }
    }

    private PaperView toView(PaperEntity paper) {
        List<PaperQuestionView> questions = new ArrayList<>();
        List<PaperQuestionEntity> items = paperQuestionMapper.findByPaperId(paper.getId());
        for (PaperQuestionEntity item : items) {
            QuestionEntity question = questionMapper.selectById(item.getQuestionId());
            if (question != null) {
                questions.add(new PaperQuestionView(
                        item.getQuestionId(), item.getScore(), item.getSortOrder(), QuestionService.toView(question)));
            }
        }
        return new PaperView(
                paper.getId(),
                paper.getName(),
                paper.getDescription(),
                paper.getCreatedBy(),
                paper.getDurationMinutes(),
                paper.getPassScore(),
                paper.getTotalScore(),
                paper.getStatus(),
                questions,
                paper.getCreatedAt(),
                paper.getUpdatedAt());
    }

    private PaperEntity requireOwned(Long id) {
        PaperEntity paper = paperMapper.selectById(id);
        if (paper == null || Boolean.TRUE.equals(paper.getDeleted())) {
            throw BusinessException.notFound("试卷不存在");
        }
        if (AuthContext.get().role() != Role.ADMIN
                && !paper.getCreatedBy().equals(AuthContext.get().id())) {
            throw BusinessException.forbidden("无权访问其他教师的试卷");
        }
        return paper;
    }

    private void applyOwnerScope(LambdaQueryWrapper<PaperEntity> query) {
        if (AuthContext.get().role() == Role.TEACHER) {
            query.eq(PaperEntity::getCreatedBy, AuthContext.get().id());
        }
    }
}
