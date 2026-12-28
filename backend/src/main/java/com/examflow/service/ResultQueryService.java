package com.examflow.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.examflow.common.BusinessException;
import com.examflow.common.PageResult;
import com.examflow.dto.AttemptDtos.AnswerDetail;
import com.examflow.dto.AttemptDtos.GradeView;
import com.examflow.dto.QuestionDtos.OptionItem;
import com.examflow.dto.ResultDtos.AttemptResultRow;
import com.examflow.dto.ResultDtos.WrongQuestionView;
import com.examflow.entity.AttemptEntity;
import com.examflow.entity.ExamEntity;
import com.examflow.entity.GradeEntity;
import com.examflow.entity.UserEntity;
import com.examflow.entity.WrongQuestionEntity;
import com.examflow.mapper.AttemptMapper;
import com.examflow.mapper.ExamMapper;
import com.examflow.mapper.GradeMapper;
import com.examflow.mapper.UserMapper;
import com.examflow.mapper.WrongQuestionMapper;
import com.examflow.security.AuthContext;
import com.examflow.security.Role;
import com.examflow.util.JsonUtil;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class ResultQueryService {
    private final AttemptMapper attemptMapper;
    private final GradeMapper gradeMapper;
    private final ExamMapper examMapper;
    private final UserMapper userMapper;
    private final WrongQuestionMapper wrongQuestionMapper;

    public ResultQueryService(
            AttemptMapper attemptMapper,
            GradeMapper gradeMapper,
            ExamMapper examMapper,
            UserMapper userMapper,
            WrongQuestionMapper wrongQuestionMapper) {
        this.attemptMapper = attemptMapper;
        this.gradeMapper = gradeMapper;
        this.examMapper = examMapper;
        this.userMapper = userMapper;
        this.wrongQuestionMapper = wrongQuestionMapper;
    }

    public GradeView getResult(Long attemptId) {
        AttemptEntity attempt = attemptMapper.selectById(attemptId);
        if (attempt == null) {
            throw BusinessException.notFound("考试记录不存在");
        }
        checkAttemptAccess(attempt);
        GradeEntity grade = gradeMapper.findByAttemptId(attemptId);
        if (grade == null) {
            if ("GRADING".equals(attempt.getExamStatus())) {
                throw BusinessException.conflict("阅卷正在处理中，请稍后刷新");
            }
            throw BusinessException.notFound("该考试尚未生成成绩");
        }
        return toGradeView(attempt, grade);
    }

    public PageResult<AttemptResultRow> listExamResults(Long examId, String status, long page, long size) {
        ExamEntity exam = examMapper.selectById(examId);
        if (exam == null) {
            throw BusinessException.notFound("考试不存在");
        }
        if (AuthContext.get().role() != Role.ADMIN
                && !exam.getCreatedBy().equals(AuthContext.get().id())) {
            throw BusinessException.forbidden("无权查看其他教师考试的成绩");
        }
        long safePage = Math.max(1, page);
        long safeSize = Math.min(100, Math.max(1, size));
        LambdaQueryWrapper<AttemptEntity> query =
                new LambdaQueryWrapper<AttemptEntity>().eq(AttemptEntity::getExamId, examId);
        if (StringUtils.hasText(status)) {
            query.eq(AttemptEntity::getExamStatus, status.trim().toUpperCase());
        }
        long total = attemptMapper.selectCount(query);
        query.orderByDesc(AttemptEntity::getSubmittedAt)
                .orderByDesc(AttemptEntity::getStartedAt)
                .last("LIMIT " + (safePage - 1) * safeSize + "," + safeSize);
        List<AttemptResultRow> rows = attemptMapper.selectList(query).stream()
                .map(attempt -> {
                    UserEntity student = userMapper.selectById(attempt.getStudentId());
                    GradeEntity grade = gradeMapper.findByAttemptId(attempt.getId());
                    return new AttemptResultRow(
                            attempt.getId(),
                            attempt.getStudentId(),
                            student == null ? null : student.getUsername(),
                            student == null ? null : student.getRealName(),
                            attempt.getExamStatus(),
                            attempt.getStartedAt(),
                            attempt.getDeadlineAt(),
                            attempt.getSubmittedAt(),
                            grade == null ? attempt.getTotalScore() : grade.getScore(),
                            grade == null ? attempt.getPassed() : grade.getPassed());
                })
                .toList();
        return new PageResult<>(rows, total, safePage, safeSize);
    }

    public PageResult<WrongQuestionView> wrongQuestions(Long examId, String type, long page, long size) {
        long safePage = Math.max(1, page);
        long safeSize = Math.min(100, Math.max(1, size));
        LambdaQueryWrapper<WrongQuestionEntity> query = new LambdaQueryWrapper<WrongQuestionEntity>()
                .eq(WrongQuestionEntity::getStudentId, AuthContext.get().id());
        if (examId != null) {
            query.eq(WrongQuestionEntity::getExamId, examId);
        }
        if (StringUtils.hasText(type)) {
            query.eq(WrongQuestionEntity::getType, type.trim().toUpperCase());
        }
        long total = wrongQuestionMapper.selectCount(query);
        query.orderByDesc(WrongQuestionEntity::getCreatedAt)
                .last("LIMIT " + (safePage - 1) * safeSize + "," + safeSize);
        List<WrongQuestionView> records = wrongQuestionMapper.selectList(query).stream()
                .map(item -> {
                    ExamEntity exam = examMapper.selectById(item.getExamId());
                    return new WrongQuestionView(
                            item.getId(),
                            item.getExamId(),
                            exam == null ? null : exam.getTitle(),
                            item.getAttemptId(),
                            item.getContent(),
                            item.getType(),
                            List.of(JsonUtil.fromJson(item.getOptionsJson(), OptionItem[].class)),
                            JsonUtil.stringList(item.getCorrectAnswerJson()),
                            item.getAnalysis(),
                            item.getUserAnswerJson() == null
                                    ? List.of()
                                    : JsonUtil.stringList(item.getUserAnswerJson()),
                            item.getScore(),
                            item.getMaxScore(),
                            item.getCreatedAt());
                })
                .toList();
        return new PageResult<>(records, total, safePage, safeSize);
    }

    private GradeView toGradeView(AttemptEntity attempt, GradeEntity grade) {
        ExamEntity exam = examMapper.selectById(attempt.getExamId());
        UserEntity student = userMapper.selectById(attempt.getStudentId());
        AnswerDetail[] detailArray = JsonUtil.fromJson(grade.getBreakdownJson(), AnswerDetail[].class);
        return new GradeView(
                attempt.getId(),
                attempt.getExamId(),
                exam.getTitle(),
                attempt.getStudentId(),
                student.getRealName(),
                grade.getScore(),
                exam.getPassScore(),
                exam.getTotalScore(),
                grade.getPassed(),
                attempt.getExamStatus(),
                attempt.getSubmittedAt(),
                grade.getGradedAt(),
                List.of(detailArray),
                "GRADED".equals(attempt.getExamStatus()));
    }

    private void checkAttemptAccess(AttemptEntity attempt) {
        Role role = AuthContext.get().role();
        if (role == Role.STUDENT) {
            if (!attempt.getStudentId().equals(AuthContext.get().id())) {
                throw BusinessException.forbidden("无权查看其他学生的成绩");
            }
            return;
        }
        ExamEntity exam = examMapper.selectById(attempt.getExamId());
        if (role != Role.ADMIN
                && (exam == null
                        || !exam.getCreatedBy().equals(AuthContext.get().id()))) {
            throw BusinessException.forbidden("无权查看其他教师考试的成绩");
        }
    }
}
