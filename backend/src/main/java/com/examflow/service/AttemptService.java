package com.examflow.service;

import com.examflow.common.BusinessException;
import com.examflow.common.ErrorCode;
import com.examflow.dto.AnswerVersionConflictException;
import com.examflow.dto.AttemptDtos.AnswerConflict;
import com.examflow.dto.AttemptDtos.SaveAnswerRequest;
import com.examflow.dto.AttemptDtos.SavedAnswer;
import com.examflow.dto.AttemptDtos.SubmissionView;
import com.examflow.dto.AttemptDtos.TakeExamView;
import com.examflow.dto.AttemptDtos.TakeQuestion;
import com.examflow.dto.QuestionDtos.OptionItem;
import com.examflow.entity.AttemptAnswerEntity;
import com.examflow.entity.AttemptEntity;
import com.examflow.entity.ExamEntity;
import com.examflow.entity.ExamQuestionEntity;
import com.examflow.entity.GradeEntity;
import com.examflow.mapper.AttemptAnswerMapper;
import com.examflow.mapper.AttemptMapper;
import com.examflow.mapper.ExamMapper;
import com.examflow.mapper.ExamQuestionMapper;
import com.examflow.mapper.GradeMapper;
import com.examflow.security.AuthContext;
import com.examflow.security.Role;
import com.examflow.util.JsonUtil;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AttemptService {
    private final AttemptMapper attemptMapper;
    private final AttemptAnswerMapper answerMapper;
    private final ExamMapper examMapper;
    private final ExamQuestionMapper examQuestionMapper;
    private final GradeMapper gradeMapper;
    private final ExamService examService;
    private final AttemptLifecycleService lifecycleService;
    private final GradingService gradingService;

    public AttemptService(
            AttemptMapper attemptMapper,
            AttemptAnswerMapper answerMapper,
            ExamMapper examMapper,
            ExamQuestionMapper examQuestionMapper,
            GradeMapper gradeMapper,
            ExamService examService,
            AttemptLifecycleService lifecycleService,
            GradingService gradingService) {
        this.attemptMapper = attemptMapper;
        this.answerMapper = answerMapper;
        this.examMapper = examMapper;
        this.examQuestionMapper = examQuestionMapper;
        this.gradeMapper = gradeMapper;
        this.examService = examService;
        this.lifecycleService = lifecycleService;
        this.gradingService = gradingService;
    }

    @Transactional
    public TakeExamView start(Long examId) {
        Long studentId = requireStudent();
        ExamEntity exam = examMapper.findByIdForUpdate(examId);
        if (exam == null) {
            throw BusinessException.notFound("考试不存在");
        }
        if (!examService.isAssigned(examId, studentId)) {
            throw BusinessException.forbidden("你未被指定参加此考试");
        }
        if (!"PUBLISHED".equals(exam.getStatus())) {
            throw BusinessException.conflict("考试当前不可参加");
        }
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(exam.getStartTime())) {
            throw BusinessException.conflict("考试尚未开始");
        }
        if (!now.isBefore(exam.getEndTime())) {
            throw BusinessException.conflict("考试已结束");
        }
        AttemptEntity attempt = attemptMapper.findByExamAndStudent(examId, studentId);
        if (attempt == null) {
            attempt = new AttemptEntity();
            attempt.setExamId(examId);
            attempt.setStudentId(studentId);
            attempt.setStartedAt(now);
            LocalDateTime byDuration = now.plusMinutes(exam.getDurationMinutes());
            attempt.setDeadlineAt(byDuration.isBefore(exam.getEndTime()) ? byDuration : exam.getEndTime());
            attempt.setExamStatus("IN_PROGRESS");
            attempt.setGradingAttempts(0);
            attemptMapper.insert(attempt);
        } else if ("CANCELLED".equals(attempt.getExamStatus())) {
            throw BusinessException.conflict("考试记录已取消");
        } else if ("IN_PROGRESS".equals(attempt.getExamStatus()) && !now.isBefore(attempt.getDeadlineAt())) {
            throw new BusinessException(ErrorCode.EXAM_TIME_CONFLICT, "答题时间已结束，系统即将自动交卷");
        }
        return buildTakeView(attemptMapper.selectById(attempt.getId()), LocalDateTime.now());
    }

    public TakeExamView resume(Long attemptId) {
        AttemptEntity attempt = requireOwned(attemptId);
        return buildTakeView(attempt, LocalDateTime.now());
    }

    @Transactional
    public SavedAnswer save(Long attemptId, SaveAnswerRequest request) {
        AttemptEntity attempt = attemptMapper.findByIdForUpdate(attemptId);
        requireOwned(attempt);
        if (!"IN_PROGRESS".equals(attempt.getExamStatus())) {
            throw BusinessException.conflict("当前状态不能保存答案");
        }
        LocalDateTime now = LocalDateTime.now();
        if (!now.isBefore(attempt.getDeadlineAt())) {
            throw new BusinessException(ErrorCode.EXAM_TIME_CONFLICT, "答题时间已结束，不能继续保存");
        }
        ExamEntity exam = examMapper.selectById(attempt.getExamId());
        if (exam == null || !"PUBLISHED".equals(exam.getStatus())) {
            throw BusinessException.conflict("考试已取消或关闭，不能保存答案");
        }
        ExamQuestionEntity question = examQuestionMapper.selectById(request.questionId());
        if (question == null || !question.getExamId().equals(attempt.getExamId())) {
            throw BusinessException.badRequest("题目不属于本场考试");
        }
        List<String> normalized = normalizeAndValidate(question, request.answers());
        String answerJson = JsonUtil.toJson(normalized);
        AttemptAnswerEntity current = answerMapper.findOne(attemptId, question.getId());
        if (current == null) {
            if (request.version() != 0L) {
                throw conflict(question.getId(), null, attempt.getDeadlineAt(), 0L);
            }
            AttemptAnswerEntity created = new AttemptAnswerEntity();
            created.setAttemptId(attemptId);
            created.setQuestionId(question.getId());
            created.setAnswerContent(answerJson);
            created.setAnswerVersion(1L);
            answerMapper.insert(created);
            return new SavedAnswer(question.getId(), normalized, 1L, now, attempt.getDeadlineAt());
        }
        if (!current.getAnswerVersion().equals(request.version())) {
            throw conflict(
                    question.getId(),
                    JsonUtil.stringList(current.getAnswerContent()),
                    attempt.getDeadlineAt(),
                    current.getAnswerVersion());
        }
        int changed = answerMapper.updateAnswer(current.getId(), answerJson, request.version());
        if (changed == 0) {
            AttemptAnswerEntity latest = answerMapper.findOne(attemptId, question.getId());
            throw conflict(
                    question.getId(),
                    JsonUtil.stringList(latest.getAnswerContent()),
                    attempt.getDeadlineAt(),
                    latest.getAnswerVersion());
        }
        return new SavedAnswer(question.getId(), normalized, request.version() + 1, now, attempt.getDeadlineAt());
    }

    public SubmissionView submit(Long attemptId, boolean manual) {
        Long studentId = roleIsStudent() ? AuthContext.get().id() : null;
        AttemptLifecycleService.SubmissionTransition transition;
        try {
            transition = lifecycleService.beginSubmission(attemptId, studentId);
        } catch (BusinessException ex) {
            throw ex;
        }
        gradingService.grade(attemptId);
        awaitConcurrentGrading(attemptId, 80);
        return submissionView(attemptId, !transition.newlySubmitted());
    }

    public void beginSubmit(Long attemptId) {
        lifecycleService.beginSubmission(attemptId, null);
        gradingService.grade(attemptId);
    }

    private void awaitConcurrentGrading(Long attemptId, int maxPolls) {
        for (int i = 0; i < maxPolls; i++) {
            if (gradeMapper.findByAttemptId(attemptId) != null) {
                return;
            }
            AttemptEntity current = attemptMapper.selectById(attemptId);
            if (current == null
                    || (!"GRADING".equals(current.getExamStatus()) && !"GRADED".equals(current.getExamStatus()))) {
                return;
            }
            gradingService.grade(attemptId);
            try {
                Thread.sleep(100);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    public TakeExamView buildTakeView(AttemptEntity attempt, LocalDateTime serverNow) {
        ExamEntity exam = examMapper.selectById(attempt.getExamId());
        List<ExamQuestionEntity> questions = examQuestionMapper.findByExamId(attempt.getExamId());
        Map<Long, AttemptAnswerEntity> answers = new HashMap<>();
        for (AttemptAnswerEntity answer : answerMapper.findByAttemptId(attempt.getId())) {
            answers.put(answer.getQuestionId(), answer);
        }
        List<TakeQuestion> visible = questions.stream()
                .map(question -> {
                    OptionItem[] options = JsonUtil.fromJson(question.getOptionsJson(), OptionItem[].class);
                    AttemptAnswerEntity answer = answers.get(question.getId());
                    List<String> value = answer == null || answer.getAnswerContent() == null
                            ? List.of()
                            : JsonUtil.stringList(answer.getAnswerContent());
                    long version = answer == null || answer.getAnswerVersion() == null ? 0L : answer.getAnswerVersion();
                    return new TakeQuestion(
                            question.getId(),
                            question.getContent(),
                            question.getType(),
                            List.of(options),
                            question.getScore(),
                            question.getSortOrder(),
                            value,
                            version);
                })
                .toList();
        return new TakeExamView(
                attempt.getId(),
                attempt.getExamId(),
                exam.getTitle(),
                exam.getDescription(),
                attempt.getStartedAt(),
                attempt.getDeadlineAt(),
                attempt.getExamStatus(),
                serverNow,
                exam.getTotalScore(),
                visible);
    }

    private SubmissionView submissionView(Long attemptId, boolean idempotent) {
        AttemptEntity attempt = attemptMapper.selectById(attemptId);
        GradeEntity grade = gradeMapper.findByAttemptId(attemptId);
        String message =
                switch (attempt.getExamStatus()) {
                    case "GRADED" -> idempotent ? "已交卷，返回原成绩" : "交卷并阅卷完成";
                    case "GRADING" -> "答案已冻结，阅卷处理中";
                    case "GRADING_FAILED" -> "阅卷暂时失败，系统将自动安全重试";
                    default -> "交卷状态已确认";
                };
        return new SubmissionView(
                attemptId,
                attempt.getExamStatus(),
                grade == null ? attempt.getTotalScore() : grade.getScore(),
                grade == null ? attempt.getPassed() : grade.getPassed(),
                attempt.getSubmittedAt(),
                grade == null ? null : grade.getGradedAt(),
                idempotent,
                message);
    }

    private AttemptEntity requireOwned(Long attemptId) {
        AttemptEntity attempt = attemptMapper.selectById(attemptId);
        return requireOwned(attempt);
    }

    private AttemptEntity requireOwned(AttemptEntity attempt) {
        if (attempt == null) {
            throw BusinessException.notFound("考试记录不存在");
        }
        if (roleIsStudent() && !attempt.getStudentId().equals(AuthContext.get().id())) {
            throw BusinessException.forbidden("无权访问其他学生的答题记录");
        }
        return attempt;
    }

    private List<String> normalizeAndValidate(ExamQuestionEntity question, List<String> answers) {
        List<String> values = answers == null ? List.of() : answers;
        if (values.stream().anyMatch(value -> value == null || value.isBlank())) {
            throw BusinessException.badRequest("答案选项不能为空");
        }
        List<String> normalized = values.stream()
                .map(value -> value.trim().toUpperCase(Locale.ROOT))
                .toList();
        if (new HashSet<>(normalized).size() != normalized.size()) {
            throw BusinessException.badRequest("答案选项不能重复");
        }
        OptionItem[] options = JsonUtil.fromJson(question.getOptionsJson(), OptionItem[].class);
        Map<String, Integer> order = new LinkedHashMap<>();
        for (int i = 0; i < options.length; i++) {
            order.put(options[i].key().toUpperCase(Locale.ROOT), i);
        }
        if (!order.keySet().containsAll(normalized)) {
            throw BusinessException.badRequest("答案包含非法选项");
        }
        if (!"MULTIPLE".equals(question.getType()) && normalized.size() > 1) {
            throw BusinessException.badRequest("单选题或判断题只能选择一个答案");
        }
        List<String> result = new ArrayList<>(normalized);
        result.sort((left, right) -> Integer.compare(order.get(left), order.get(right)));
        return result;
    }

    private AnswerVersionConflictException conflict(
            Long questionId, List<String> latestAnswers, LocalDateTime deadline, Long latestVersion) {
        return new AnswerVersionConflictException(new AnswerConflict(
                questionId,
                latestAnswers == null ? List.of() : latestAnswers,
                latestVersion,
                deadline,
                "答案已在其他页面更新，请查看最新答案后再保存"));
    }

    private Long requireStudent() {
        if (!roleIsStudent()) {
            throw BusinessException.forbidden("只有学生可以参加考试");
        }
        return AuthContext.get().id();
    }

    private boolean roleIsStudent() {
        return AuthContext.get().role() == Role.STUDENT;
    }
}
