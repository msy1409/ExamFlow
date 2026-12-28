package com.examflow.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("grades")
public class GradeEntity {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long attemptId;
    private Long examId;
    private Long studentId;
    private BigDecimal score;
    private Boolean passed;
    private String breakdownJson;
    private LocalDateTime gradedAt;
}
