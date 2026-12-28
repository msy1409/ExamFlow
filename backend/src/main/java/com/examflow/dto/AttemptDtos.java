package com.examflow.dto;

import com.examflow.dto.QuestionDtos.OptionItem;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class AttemptDtos {
    private AttemptDtos() {}

    public record TakeQuestion(
            Long id,
            String content,
            String type,
            List<OptionItem> options,
            BigDecimal score,
            int sortOrder,
            List<String> answers,
            Long answerVersion) {}

    public record TakeExamView(
            Long attemptId,
            Long examId,
            String examTitle,
            String description,
            LocalDateTime startedAt,
            LocalDateTime deadlineAt,
            String examStatus,
            LocalDateTime serverNow,
            BigDecimal totalScore,
            List<TakeQuestion> questions) {}

    public record SaveAnswerRequest(
            @NotNull(message = "题目 ID 不能为空") Long questionId,
            List<String> answers,
            @NotNull(message = "答案版本不能为空") Long version) {}

    public record SavedAnswer(
            Long questionId, List<String> answers, Long version, LocalDateTime savedAt, LocalDateTime deadlineAt) {}

    public record AnswerConflict(
            Long questionId,
            List<String> latestAnswers,
            Long latestVersion,
            LocalDateTime deadlineAt,
            String message) {}

    public record SubmissionView(
            Long attemptId,
            String examStatus,
            BigDecimal score,
            Boolean passed,
            LocalDateTime submittedAt,
            LocalDateTime gradedAt,
            boolean idempotent,
            String message) {}

    public record AnswerDetail(
            Long questionId,
            String content,
            String type,
            List<OptionItem> options,
            List<String> correctAnswers,
            String analysis,
            List<String> userAnswers,
            boolean correct,
            BigDecimal score,
            BigDecimal maxScore) {}

    public record GradeView(
            Long attemptId,
            Long examId,
            String examTitle,
            Long studentId,
            String studentName,
            BigDecimal score,
            BigDecimal passScore,
            BigDecimal totalScore,
            Boolean passed,
            String examStatus,
            LocalDateTime submittedAt,
            LocalDateTime gradedAt,
            List<AnswerDetail> details,
            boolean answersPublished) {}
}
