package com.examflow.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import lombok.Data;

@Data
@TableName("exam_questions")
public class ExamQuestionEntity {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long examId;
    private Long originalQuestionId;
    private String content;
    private String type;
    private String optionsJson;
    private String correctAnswerJson;
    private String analysis;
    private BigDecimal score;
    private Integer sortOrder;
}
