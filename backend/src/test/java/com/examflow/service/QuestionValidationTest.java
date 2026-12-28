package com.examflow.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.examflow.common.BusinessException;
import com.examflow.dto.QuestionDtos.OptionItem;
import com.examflow.dto.QuestionDtos.QuestionRequest;
import java.util.List;
import org.junit.jupiter.api.Test;

class QuestionValidationTest {
    @Test
    void acceptsValidSingleChoice() {
        QuestionRequest request = new QuestionRequest(
                "HTTP 默认端口？",
                "SINGLE",
                List.of(new OptionItem("A", "80"), new OptionItem("B", "443")),
                List.of("A"),
                "HTTP 默认使用 80。",
                "网络",
                "EASY");
        assertDoesNotThrow(() -> QuestionService.validate(request));
    }

    @Test
    void rejectsAnswerThatIsNotAnOption() {
        QuestionRequest request = new QuestionRequest(
                "题目",
                "SINGLE",
                List.of(new OptionItem("A", "甲"), new OptionItem("B", "乙")),
                List.of("C"),
                null,
                "测试",
                "EASY");
        assertThrows(BusinessException.class, () -> QuestionService.validate(request));
    }

    @Test
    void rejectsDuplicateOptionKeys() {
        QuestionRequest request = new QuestionRequest(
                "题目",
                "SINGLE",
                List.of(new OptionItem("A", "甲"), new OptionItem("a", "乙")),
                List.of("A"),
                null,
                "测试",
                "EASY");
        assertThrows(BusinessException.class, () -> QuestionService.validate(request));
    }

    @Test
    void rejectsSingleChoiceWithMultipleAnswers() {
        QuestionRequest request = new QuestionRequest(
                "题目",
                "SINGLE",
                List.of(new OptionItem("A", "甲"), new OptionItem("B", "乙")),
                List.of("A", "B"),
                null,
                "测试",
                "EASY");
        assertThrows(BusinessException.class, () -> QuestionService.validate(request));
    }

    @Test
    void rejectsTrueFalseWithThreeOptions() {
        QuestionRequest request = new QuestionRequest(
                "题目",
                "TRUE_FALSE",
                List.of(new OptionItem("A", "是"), new OptionItem("B", "否"), new OptionItem("C", "不确定")),
                List.of("A"),
                null,
                "测试",
                "EASY");
        assertThrows(BusinessException.class, () -> QuestionService.validate(request));
    }
}
