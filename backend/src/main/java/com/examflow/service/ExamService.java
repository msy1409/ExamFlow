package com.examflow.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.examflow.common.BusinessException;
import com.examflow.common.PageResult;
import com.examflow.dto.ExamDtos.ExamRequest;
import com.examflow.dto.ExamDtos.ExamStats;
import com.examflow.dto.ExamDtos.ExamView;
import com.examflow.dto.ExamDtos.StudentExamView;
import com.examflow.entity.AttemptEntity;
import com.examflow.entity.ExamEntity;
import com.examflow.entity.ExamQuestionEntity;
import com.examflow.entity.ExamStudentEntity;
import com.examflow.entity.GradeEntity;
import com.examflow.entity.PaperEntity;
import com.examflow.entity.PaperQuestionEntity;
import com.examflow.entity.QuestionEntity;
import com.examflow.entity.UserEntity;
import com.examflow.mapper.AttemptMapper;
import com.examflow.mapper.ExamMapper;
import com.examflow.mapper.ExamQuestionMapper;
import com.examflow.mapper.ExamStudentMapper;
import com.examflow.mapper.GradeMapper;
import com.examflow.mapper.PaperMapper;
import com.examflow.mapper.PaperQuestionMapper;
import com.examflow.mapper.QuestionMapper;
import com.examflow.mapper.UserMapper;
import com.examflow.security.AuthContext;
import com.examflow.security.Role;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class ExamService {
    private final ExamMapper examMapper;
    private final ExamStudentMapper examStudentMapper;
    private final ExamQuestionMapper examQuestionMapper;
    private final AttemptMapper attemptMapper;
    private final GradeMapper gradeMapper;
    private final PaperMapper paperMapper;
    private final PaperQuestionMapper paperQuestionMapper;
    private final QuestionMapper questionMapper;
    private final UserMapper userMapper;
    private final AuditService auditService;

    public ExamService(
            ExamMapper examMapper,
            ExamStudentMapper examStudentMapper,
            ExamQuestionMapper examQuestionMapper,
            AttemptMapper attemptMapper,
            GradeMapper gradeMapper,
            PaperMapper paperMapper,
            PaperQuestionMapper paperQuestionMapper,
            QuestionMapper questionMapper,
            UserMapper userMapper,
            AuditService auditService) {
        this.examMapper = examMapper;
        this.examStudentMapper = examStudentMapper;
        this.examQuestionMapper = examQuestionMapper;
        this.attemptMapper = attemptMapper;
        this.gradeMapper = gradeMapper;
        this.paperMapper = paperMapper;
        this.paperQuestionMapper = paperQuestionMapper;
        this.questionMapper = questionMapper;
        this.userMapper = userMapper;
        this.auditService = auditService;
    }

    public PageResult<ExamView> list(String keyword, String status, long page, long size) {
        long safePage = Math.max(1, page);
        long safeSize = Math.min(100, Math.max(1, size));
        LambdaQueryWrapper<ExamEntity> query = new LambdaQueryWrapper<>();
        applyOwnerScope(query);
        if (StringUtils.hasText(keyword)) {
            query.like(ExamEntity::getTitle, keyword.trim());
        }
        if (StringUtils.hasText(status)) {
            query.eq(ExamEntity::getStatus, status.trim().toUpperCase());
        }
        long total = examMapper.selectCount(query);
        query.orderByDesc(ExamEntity::getCreatedAt).last("LIMIT " + (safePage - 1) * safeSize + "," + safeSize);
        List<ExamView> records =
                examMapper.selectList(query).stream().map(this::toView).toList();
        return new PageResult<>(records, total, safePage, safeSize);
    }

    public ExamView get(Long id) {
        return toView(requireOwned(id));
    }

    @Transactional
    public ExamView create(ExamRequest request) {
        PaperBalance paper = requirePaper(request.paperId());
        validateTimes(request);
        List<Long> studentIds = validateStudents(request.studentIds());
        ExamEntity exam = new ExamEntity();
        apply(exam, request, paper);
        exam.setCreatedBy(AuthContext.get().id());
        exam.setStatus("DRAFT");
        examMapper.insert(exam);
        replaceStudents(exam.getId(), studentIds);
        return toView(examMapper.selectById(exam.getId()));
    }

    @Transactional
    public ExamView update(Long id, ExamRequest request) {
        ExamEntity exam = examMapper.findByIdForUpdate(id);
        if (exam == null) {
            throw BusinessException.notFound("考试不存在");
        }
        checkOwner(exam);
        if (!"DRAFT".equals(exam.getStatus())) {
            throw BusinessException.conflict("只有草稿考试可以修改");
        }
        PaperBalance paper = requirePaper(request.paperId());
        validateTimes(request);
        List<Long> studentIds = validateStudents(request.studentIds());
        apply(exam, request, paper);
        exam.setUpdatedAt(LocalDateTime.now());
        examMapper.updateById(exam);
        replaceStudents(id, studentIds);
        return toView(examMapper.selectById(id));
    }

    @Transactional
    public void delete(Long id) {
        ExamEntity exam = examMapper.findByIdForUpdate(id);
        if (exam == null) {
            throw BusinessException.notFound("考试不存在");
        }
        checkOwner(exam);
        if (!"DRAFT".equals(exam.getStatus())) {
            throw BusinessException.conflict("只有草稿考试可以删除");
        }
        examStudentMapper.delete(new LambdaQueryWrapper<ExamStudentEntity>().eq(ExamStudentEntity::getExamId, id));
        examMapper.deleteById(id);
    }

    @Transactional
    public ExamView publish(Long id) {
        ExamEntity exam = requireLockedOwned(id);
        if ("PUBLISHED".equals(exam.getStatus())) {
            return toView(exam);
        }
        if (!"DRAFT".equals(exam.getStatus())) {
            throw BusinessException.conflict("当前状态不允许发布");
        }
        List<PaperQuestionEntity> paperQuestions = paperQuestionMapper.findByPaperId(exam.getPaperId());
        if (paperQuestions.isEmpty()) {
            throw BusinessException.conflict("试卷没有题目，不能发布");
        }
        List<Long> studentIds = examStudentMapper.findStudentIds(id);
        if (studentIds.isEmpty()) {
            throw BusinessException.conflict("至少指定一名参加学生后才能发布");
        }
        PaperEntity paper = paperMapper.selectById(exam.getPaperId());
        if (paper == null || Boolean.TRUE.equals(paper.getDeleted())) {
            throw BusinessException.conflict("试卷不存在或已删除");
        }
        if (examQuestionMapper.findByExamId(id).isEmpty() == false) {
            throw new IllegalStateException("草稿考试异常地存在题目快照");
        }
        BigDecimal total = BigDecimal.ZERO;
        List<ExamQuestionEntity> snapshots = new ArrayList<>();
        int order = 1;
        for (PaperQuestionEntity item : paperQuestions) {
            QuestionEntity source = questionMapper.selectById(item.getQuestionId());
            if (source == null) {
                throw BusinessException.conflict("试卷包含不存在的题目，不能发布");
            }
            ExamQuestionEntity snapshot = new ExamQuestionEntity();
            snapshot.setExamId(id);
            snapshot.setOriginalQuestionId(source.getId());
            snapshot.setContent(source.getContent());
            snapshot.setType(source.getType());
            snapshot.setOptionsJson(source.getOptionsJson());
            snapshot.setCorrectAnswerJson(source.getCorrectAnswerJson());
            snapshot.setAnalysis(source.getAnalysis());
            snapshot.setScore(item.getScore());
            snapshot.setSortOrder(order++);
            snapshots.add(snapshot);
            total = total.add(item.getScore());
        }
        if (total.signum() <= 0 || paper.getPassScore().compareTo(total) > 0) {
            throw BusinessException.conflict("试卷分值与及格分不一致");
        }
        for (ExamQuestionEntity snapshot : snapshots) {
            examQuestionMapper.insert(snapshot);
        }
        exam.setTotalScore(total);
        exam.setPassScore(paper.getPassScore());
        exam.setStatus("PUBLISHED");
        exam.setPublishedAt(LocalDateTime.now());
        exam.setUpdatedAt(LocalDateTime.now());
        examMapper.updateById(exam);
        auditService.log("PUBLISH_EXAM", "EXAM", id, Map.of("snapshotCount", snapshots.size()));
        return toView(examMapper.selectById(id));
    }

    @Transactional
    public ExamView cancel(Long id) {
        ExamEntity exam = requireLockedOwned(id);
        if ("CANCELLED".equals(exam.getStatus())) {
            return toView(exam);
        }
        if ("CLOSED".equals(exam.getStatus())) {
            throw BusinessException.conflict("已关闭的考试不能取消");
        }
        LocalDateTime now = LocalDateTime.now();
        exam.setStatus("CANCELLED");
        exam.setCancelledAt(now);
        exam.setUpdatedAt(now);
        examMapper.updateById(exam);
        attemptMapper.update(
                null,
                new LambdaUpdateWrapper<AttemptEntity>()
                        .eq(AttemptEntity::getExamId, id)
                        .eq(AttemptEntity::getExamStatus, "IN_PROGRESS")
                        .set(AttemptEntity::getExamStatus, "CANCELLED")
                        .set(AttemptEntity::getUpdatedAt, now));
        auditService.log("CANCEL_EXAM", "EXAM", id, Map.of("at", now.toString()));
        return toView(examMapper.selectById(id));
    }

    public List<StudentExamView> listForStudent(boolean includeHistory) {
        Long studentId = AuthContext.get().id();
        List<Long> examIds = examStudentMapper
                .selectList(new LambdaQueryWrapper<ExamStudentEntity>().eq(ExamStudentEntity::getStudentId, studentId))
                .stream()
                .map(ExamStudentEntity::getExamId)
                .toList();
        if (examIds.isEmpty()) {
            return List.of();
        }
        LocalDateTime now = LocalDateTime.now();
        return examMapper.selectBatchIds(examIds).stream()
                .filter(exam -> !"DRAFT".equals(exam.getStatus()))
                .map(exam -> {
                    AttemptEntity attempt = attemptMapper.findByExamAndStudent(exam.getId(), studentId);
                    GradeEntity grade = attempt == null ? null : gradeMapper.findByAttemptId(attempt.getId());
                    boolean canStart = "PUBLISHED".equals(exam.getStatus())
                            && !now.isBefore(exam.getStartTime())
                            && now.isBefore(exam.getEndTime())
                            && (attempt == null
                                    || Set.of("IN_PROGRESS", "GRADED", "GRADING")
                                            .contains(attempt.getExamStatus()));
                    if (attempt != null && "CANCELLED".equals(attempt.getExamStatus())) {
                        canStart = false;
                    }
                    return new StudentExamView(
                            exam.getId(),
                            exam.getTitle(),
                            exam.getDescription(),
                            exam.getStartTime(),
                            exam.getEndTime(),
                            exam.getDurationMinutes(),
                            exam.getPassScore(),
                            exam.getTotalScore(),
                            exam.getStatus(),
                            attempt == null ? null : attempt.getId(),
                            attempt == null ? null : attempt.getExamStatus(),
                            attempt == null ? null : attempt.getDeadlineAt(),
                            grade == null ? attempt == null ? null : attempt.getTotalScore() : grade.getScore(),
                            grade == null ? attempt == null ? null : attempt.getPassed() : grade.getPassed(),
                            canStart
                                    && (attempt == null
                                            || "IN_PROGRESS".equals(attempt.getExamStatus())
                                            || "GRADED".equals(attempt.getExamStatus())),
                            now);
                })
                .sorted(Comparator.comparing(StudentExamView::startTime).reversed())
                .toList();
    }

    public boolean isAssigned(Long examId, Long studentId) {
        return examStudentMapper.selectCount(new LambdaQueryWrapper<ExamStudentEntity>()
                        .eq(ExamStudentEntity::getExamId, examId)
                        .eq(ExamStudentEntity::getStudentId, studentId))
                > 0;
    }

    public ExamStats stats(Long examId) {
        int assigned = examStudentMapper.findStudentIds(examId).size();
        List<AttemptEntity> attempts =
                attemptMapper.selectList(new LambdaQueryWrapper<AttemptEntity>().eq(AttemptEntity::getExamId, examId));
        int started = attempts.stream()
                .filter(a -> !"CANCELLED".equals(a.getExamStatus()))
                .toList()
                .size();
        int submitted = attempts.stream()
                .filter(a -> Set.of("SUBMITTED", "GRADING", "GRADED", "GRADING_FAILED")
                        .contains(a.getExamStatus()))
                .toList()
                .size();
        int inProgress = (int) attempts.stream()
                .filter(a -> "IN_PROGRESS".equals(a.getExamStatus()))
                .count();
        List<GradeEntity> grades = attempts.stream()
                .map(a -> gradeMapper.findByAttemptId(a.getId()))
                .filter(java.util.Objects::nonNull)
                .toList();
        BigDecimal average = BigDecimal.ZERO;
        BigDecimal highest = null;
        BigDecimal lowest = null;
        BigDecimal passRate = BigDecimal.ZERO;
        if (!grades.isEmpty()) {
            BigDecimal sum = grades.stream().map(GradeEntity::getScore).reduce(BigDecimal.ZERO, BigDecimal::add);
            average = sum.divide(BigDecimal.valueOf(grades.size()), 2, RoundingMode.HALF_UP);
            highest = grades.stream()
                    .map(GradeEntity::getScore)
                    .max(BigDecimal::compareTo)
                    .orElse(BigDecimal.ZERO);
            lowest = grades.stream()
                    .map(GradeEntity::getScore)
                    .min(BigDecimal::compareTo)
                    .orElse(BigDecimal.ZERO);
            long passed = grades.stream()
                    .filter(g -> Boolean.TRUE.equals(g.getPassed()))
                    .count();
            passRate = BigDecimal.valueOf(passed * 100L)
                    .divide(BigDecimal.valueOf(grades.size()), 2, RoundingMode.HALF_UP);
        }
        return new ExamStats(assigned, started, submitted, inProgress, average, highest, lowest, passRate);
    }

    public ExamView toView(ExamEntity exam) {
        return new ExamView(
                exam.getId(),
                exam.getPaperId(),
                exam.getTitle(),
                exam.getDescription(),
                exam.getCreatedBy(),
                exam.getStartTime(),
                exam.getEndTime(),
                exam.getDurationMinutes(),
                exam.getPassScore(),
                exam.getTotalScore(),
                exam.getStatus(),
                examStudentMapper.findStudentIds(exam.getId()),
                exam.getCreatedAt(),
                exam.getPublishedAt(),
                exam.getCancelledAt(),
                stats(exam.getId()));
    }

    private void apply(ExamEntity exam, ExamRequest request, PaperBalance paper) {
        exam.setPaperId(paper.id());
        exam.setTitle(request.title().trim());
        exam.setDescription(
                StringUtils.hasText(request.description())
                        ? request.description().trim()
                        : null);
        exam.setStartTime(request.startTime());
        exam.setEndTime(request.endTime());
        exam.setDurationMinutes(
                request.durationMinutes() == null ? paper.durationMinutes() : request.durationMinutes());
        exam.setPassScore(paper.passScore());
        exam.setTotalScore(paper.totalScore());
    }

    private void validateTimes(ExamRequest request) {
        if (!request.endTime().isAfter(request.startTime())) {
            throw BusinessException.badRequest("考试结束时间必须晚于开始时间");
        }
        if (request.startTime().isBefore(LocalDateTime.now().minusMinutes(1))) {
            throw BusinessException.badRequest("考试开始时间不能早于当前时间");
        }
        Integer duration = request.durationMinutes();
        if (duration != null && duration > 600) {
            throw BusinessException.badRequest("考试时长不能超过 600 分钟");
        }
    }

    private PaperBalance requirePaper(Long paperId) {
        PaperEntity paper = paperMapper.selectById(paperId);
        if (paper == null || Boolean.TRUE.equals(paper.getDeleted())) {
            throw BusinessException.notFound("试卷不存在");
        }
        if (AuthContext.get().role() != Role.ADMIN
                && !paper.getCreatedBy().equals(AuthContext.get().id())) {
            throw BusinessException.forbidden("无权使用其他教师的试卷");
        }
        return new PaperBalance(paper.getId(), paper.getDurationMinutes(), paper.getPassScore(), paper.getTotalScore());
    }

    private List<Long> validateStudents(List<Long> ids) {
        if (ids == null) {
            return List.of();
        }
        List<Long> distinct = ids.stream().distinct().toList();
        if (distinct.size() > 5000) {
            throw BusinessException.badRequest("单场考试最多指定 5000 名学生");
        }
        if (distinct.isEmpty()) {
            return distinct;
        }
        List<UserEntity> users = userMapper.selectBatchIds(distinct);
        if (users.size() != distinct.size()
                || users.stream()
                        .anyMatch(
                                user -> !"STUDENT".equals(user.getRole()) || !Boolean.TRUE.equals(user.getEnabled()))) {
            throw BusinessException.badRequest("参加人必须是存在且已启用的学生账号");
        }
        return distinct;
    }

    private void replaceStudents(Long examId, List<Long> studentIds) {
        examStudentMapper.delete(new LambdaQueryWrapper<ExamStudentEntity>().eq(ExamStudentEntity::getExamId, examId));
        for (Long studentId : new HashSet<>(studentIds)) {
            ExamStudentEntity item = new ExamStudentEntity();
            item.setExamId(examId);
            item.setStudentId(studentId);
            examStudentMapper.insert(item);
        }
    }

    private ExamEntity requireOwned(Long id) {
        ExamEntity exam = examMapper.selectById(id);
        if (exam == null) {
            throw BusinessException.notFound("考试不存在");
        }
        checkOwner(exam);
        return exam;
    }

    private ExamEntity requireLockedOwned(Long id) {
        ExamEntity exam = examMapper.findByIdForUpdate(id);
        if (exam == null) {
            throw BusinessException.notFound("考试不存在");
        }
        checkOwner(exam);
        return exam;
    }

    private void checkOwner(ExamEntity exam) {
        if (AuthContext.get().role() != Role.ADMIN
                && !exam.getCreatedBy().equals(AuthContext.get().id())) {
            throw BusinessException.forbidden("无权管理其他教师的考试");
        }
    }

    private void applyOwnerScope(LambdaQueryWrapper<ExamEntity> query) {
        if (AuthContext.get().role() == Role.TEACHER) {
            query.eq(ExamEntity::getCreatedBy, AuthContext.get().id());
        }
    }

    private record PaperBalance(Long id, Integer durationMinutes, BigDecimal passScore, BigDecimal totalScore) {}
}
