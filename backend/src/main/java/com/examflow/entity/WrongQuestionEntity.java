package com.examflow.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("wrong_questions")
public class WrongQuestionEntity {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long studentId;
    private Long attemptId;
    private Long examId;
    private Long questionId;
    private String content;
    private String type;
    private String optionsJson;
    private String correctAnswerJson;
    private String analysis;
    private String userAnswerJson;
    private BigDecimal score;
    private BigDecimal maxScore;
    private LocalDateTime createdAt;
}
