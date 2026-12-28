package com.examflow.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("attempts")
public class AttemptEntity {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long examId;
    private Long studentId;
    private LocalDateTime startedAt;
    private LocalDateTime deadlineAt;
    private LocalDateTime submittedAt;
    private String examStatus;
    private LocalDateTime gradingStartedAt;
    private Integer gradingAttempts;
    private String gradingLeaseToken;
    private String gradingStatus;
    private BigDecimal totalScore;
    private Boolean passed;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
