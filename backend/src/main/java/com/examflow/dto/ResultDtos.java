package com.examflow.dto;

import com.examflow.dto.QuestionDtos.OptionItem;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class ResultDtos {
    private ResultDtos() {}

    public record AttemptResultRow(
            Long attemptId,
            Long studentId,
            String username,
            String studentName,
            String examStatus,
            LocalDateTime startedAt,
            LocalDateTime deadlineAt,
            LocalDateTime submittedAt,
            BigDecimal score,
            Boolean passed) {}

    public record WrongQuestionView(
            Long id,
            Long examId,
            String examTitle,
            Long attemptId,
            String content,
            String type,
            List<OptionItem> options,
            List<String> correctAnswers,
            String analysis,
            List<String> userAnswers,
            BigDecimal score,
            BigDecimal maxScore,
            LocalDateTime createdAt) {}
}
