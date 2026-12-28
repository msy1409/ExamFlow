package com.examflow.dto;

import com.examflow.dto.QuestionDtos.QuestionView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class PaperDtos {
    private PaperDtos() {}

    public record PaperQuestionInput(
            @NotNull(message = "题目 ID 不能为空") Long questionId,
            @NotNull(message = "分值不能为空") @DecimalMin(value = "0.01", message = "题目分值必须大于 0") BigDecimal score) {}

    public record PaperRequest(
            @NotBlank(message = "试卷名称不能为空") @Size(max = 160, message = "试卷名称不能超过 160 字") String name,
            @Size(max = 500, message = "描述不能超过 500 字") String description,
            @NotNull @Min(value = 1, message = "考试时长至少 1 分钟") @Max(value = 600, message = "考试时长不能超过 600 分钟")
                    Integer durationMinutes,
            @NotNull @DecimalMin(value = "0", message = "及格分不能小于 0") BigDecimal passScore,
            @NotEmpty(message = "试卷至少需要一道题") List<@Valid PaperQuestionInput> questions) {}

    public record RandomRule(
            @NotBlank(message = "规则分类不能为空") String category,
            @NotBlank(message = "规则题型不能为空") String type,
            @NotBlank(message = "规则难度不能为空") String difficulty,
            @NotNull @Min(value = 1, message = "抽题数量至少为 1") @Max(value = 500, message = "单条规则不能超过 500 题") Integer count,
            @NotNull @DecimalMin(value = "0.01", message = "单题分值必须大于 0") BigDecimal score) {}

    public record RandomPaperRequest(
            @NotBlank @Size(max = 160) String name,
            @Size(max = 500) String description,
            @NotNull @Min(value = 1) @Max(value = 600) Integer durationMinutes,
            @NotNull @DecimalMin(value = "0") BigDecimal passScore,
            @NotEmpty(message = "至少需要一条抽题规则") List<@Valid RandomRule> rules) {}

    public record PaperQuestionView(Long questionId, BigDecimal score, int sortOrder, QuestionView question) {}

    public record PaperView(
            Long id,
            String name,
            String description,
            Long createdBy,
            Integer durationMinutes,
            BigDecimal passScore,
            BigDecimal totalScore,
            String status,
            List<PaperQuestionView> questions,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {}

    public record RandomFailure(
            String category,
            String type,
            String difficulty,
            int requested,
            int available,
            int missing,
            String message) {}
}
