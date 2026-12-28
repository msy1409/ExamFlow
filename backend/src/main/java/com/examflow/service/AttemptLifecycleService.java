package com.examflow.service;

import com.examflow.common.BusinessException;
import com.examflow.entity.AttemptEntity;
import com.examflow.entity.ExamEntity;
import com.examflow.mapper.AttemptMapper;
import com.examflow.mapper.ExamMapper;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AttemptLifecycleService {
    private final AttemptMapper attemptMapper;
    private final ExamMapper examMapper;

    public AttemptLifecycleService(AttemptMapper attemptMapper, ExamMapper examMapper) {
        this.attemptMapper = attemptMapper;
        this.examMapper = examMapper;
    }

    @Transactional
    public SubmissionTransition beginSubmission(Long attemptId, Long studentId) {
        AttemptEntity attempt = attemptMapper.findByIdForUpdate(attemptId);
        if (attempt == null) {
            throw BusinessException.notFound("考试记录不存在");
        }
        if (studentId != null && !attempt.getStudentId().equals(studentId)) {
            throw BusinessException.forbidden("无权提交其他学生的考试");
        }
        if ("CANCELLED".equals(attempt.getExamStatus())) {
            throw BusinessException.conflict("考试已取消，不能交卷");
        }
        if ("GRADED".equals(attempt.getExamStatus())) {
            return new SubmissionTransition(attemptId, false, "GRADED");
        }
        if ("GRADING".equals(attempt.getExamStatus()) || "GRADING_FAILED".equals(attempt.getExamStatus())) {
            return new SubmissionTransition(attemptId, false, attempt.getExamStatus());
        }
        if (!"IN_PROGRESS".equals(attempt.getExamStatus())) {
            throw BusinessException.conflict("当前考试记录状态不允许交卷");
        }
        ExamEntity exam = examMapper.selectById(attempt.getExamId());
        if (exam == null || !"PUBLISHED".equals(exam.getStatus())) {
            throw BusinessException.conflict("考试当前不可交卷");
        }
        LocalDateTime now = LocalDateTime.now();
        attemptMapper.transitionToGrading(attemptId, now);
        return new SubmissionTransition(attemptId, true, "GRADING");
    }

    public record SubmissionTransition(Long attemptId, boolean newlySubmitted, String status) {}
}
