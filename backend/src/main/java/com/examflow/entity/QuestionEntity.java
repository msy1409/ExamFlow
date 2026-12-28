package com.examflow.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("questions")
public class QuestionEntity {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String content;
    private String type;
    private String optionsJson;
    private String correctAnswerJson;
    private String analysis;
    private String category;
    private String difficulty;
    private Long createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean deleted;
}
