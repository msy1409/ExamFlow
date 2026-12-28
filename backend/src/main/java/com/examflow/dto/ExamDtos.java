package com.examflow.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class ExamDtos {
    private ExamDtos() {}

    public record ExamRequest(
            @NotNull(message = "试卷不能为空") Long paperId,
            @NotBlank(message = "考试名称不能为空") @Size(max = 180, message = "考试名称不能超过 180 字") String title,
            @Size(max = 500, message = "考试说明不能超过 500 字") String description,
            @NotNull(message = "开始时间不能为空") LocalDateTime startTime,
            @NotNull(message = "结束时间不能为空") LocalDateTime endTime,
            @Min(value = 1, message = "考试时长至少 1 分钟") @Max(value = 600, message = "考试时长不能超过 600 分钟")
                    Integer durationMinutes,
            List<Long> studentIds) {}

    public record ExamStats(
            int assignedCount,
            int startedCount,
            int submittedCount,
            int inProgressCount,
            BigDecimal averageScore,
            BigDecimal highestScore,
            BigDecimal lowestScore,
            BigDecimal passRate) {}

    public record ExamView(
            Long id,
            Long paperId,
            String title,
            String description,
            Long createdBy,
            LocalDateTime startTime,
            LocalDateTime endTime,
            Integer durationMinutes,
            BigDecimal passScore,
            BigDecimal totalScore,
            String status,
            List<Long> studentIds,
            LocalDateTime createdAt,
            LocalDateTime publishedAt,
            LocalDateTime cancelledAt,
            ExamStats stats) {}

    public record StudentExamView(
            Long id,
            String title,
            String description,
            LocalDateTime startTime,
            LocalDateTime endTime,
            Integer durationMinutes,
            BigDecimal passScore,
            BigDecimal totalScore,
            String status,
            Long attemptId,
            String attemptStatus,
            LocalDateTime deadlineAt,
            BigDecimal score,
            Boolean passed,
            boolean canStart,
            LocalDateTime serverNow) {}
}
