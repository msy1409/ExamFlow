package com.examflow.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("papers")
public class PaperEntity {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;
    private String description;
    private Long createdBy;
    private Integer durationMinutes;
    private BigDecimal passScore;
    private BigDecimal totalScore;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean deleted;
}
