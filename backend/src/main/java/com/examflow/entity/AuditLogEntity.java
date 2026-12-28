package com.examflow.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("audit_logs")
public class AuditLogEntity {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long actorId;
    private String action;
    private String resourceType;
    private Long resourceId;
    private String detailJson;
    private LocalDateTime createdAt;
}
