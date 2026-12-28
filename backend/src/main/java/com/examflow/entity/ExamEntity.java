package com.examflow.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("exams")
public class ExamEntity {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long paperId;
    private String title;
    private String description;
    private Long createdBy;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer durationMinutes;
    private BigDecimal passScore;
    private BigDecimal totalScore;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime publishedAt;
    private LocalDateTime cancelledAt;
    private LocalDateTime closedAt;
}
