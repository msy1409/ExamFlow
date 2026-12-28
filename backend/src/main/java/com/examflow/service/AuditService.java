package com.examflow.service;

import com.examflow.entity.AuditLogEntity;
import com.examflow.mapper.AuditLogMapper;
import com.examflow.security.AuthContext;
import com.examflow.util.JsonUtil;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class AuditService {
    private final AuditLogMapper mapper;

    public AuditService(AuditLogMapper mapper) {
        this.mapper = mapper;
    }

    public void log(String action, String resourceType, Long resourceId, Map<String, Object> detail) {
        AuditLogEntity entity = new AuditLogEntity();
        entity.setActorId(AuthContext.get().id());
        entity.setAction(action);
        entity.setResourceType(resourceType);
        entity.setResourceId(resourceId);
        entity.setDetailJson(detail == null ? null : JsonUtil.toJson(detail));
        mapper.insert(entity);
    }
}
