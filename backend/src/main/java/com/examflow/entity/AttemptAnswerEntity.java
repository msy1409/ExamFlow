package com.examflow.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("attempt_answers")
public class AttemptAnswerEntity {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long attemptId;
    private Long questionId;
    private String answerContent;
    private Boolean correct;
    private BigDecimal score;
    private Long answerVersion;
    private LocalDateTime updatedAt;
}
