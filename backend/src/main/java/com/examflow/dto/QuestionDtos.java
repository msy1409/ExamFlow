package com.examflow.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;

public final class QuestionDtos {
    private QuestionDtos() {}

    public record OptionItem(
            @NotBlank(message = "选项标识不能为空") @Size(max = 10, message = "选项标识过长") String key,
            @NotBlank(message = "选项内容不能为空") @Size(max = 500, message = "选项内容不能超过 500 字") String text) {}

    public record QuestionRequest(
            @NotBlank(message = "题目内容不能为空") @Size(max = 5000, message = "题目内容不能超过 5000 字") String content,
            @NotBlank(message = "题型不能为空") String type,
            @NotEmpty(message = "至少需要两个选项") @Size(min = 2, max = 8, message = "选项数量须为 2-8 个")
                    List<@Valid OptionItem> options,
            @NotEmpty(message = "正确答案不能为空") List<@NotBlank String> correctAnswers,
            @Size(max = 10000, message = "解析不能超过 10000 字") String analysis,
            @NotBlank(message = "分类不能为空") @Size(max = 100, message = "分类不能超过 100 字") String category,
            @NotBlank(message = "难度不能为空") String difficulty) {}

    public record QuestionView(
            Long id,
            String content,
            String type,
            List<OptionItem> options,
            List<String> correctAnswers,
            String analysis,
            String category,
            String difficulty,
            Long createdBy,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {}

    public record ImportError(int row, String message) {}

    public record ImportResult(int total, int success, int failed, List<ImportError> errors) {}
}
