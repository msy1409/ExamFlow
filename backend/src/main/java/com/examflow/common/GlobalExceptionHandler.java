package com.examflow.common;

import com.examflow.dto.AnswerVersionConflictException;
import jakarta.validation.ConstraintViolationException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Object>> handleBusiness(BusinessException ex) {
        return ResponseEntity.status(ex.getErrorCode().httpStatus())
                .body(new ApiResponse<>(ex.getErrorCode().code(), ex.getMessage(), null));
    }

    @ExceptionHandler(AnswerVersionConflictException.class)
    public ResponseEntity<ApiResponse<com.examflow.dto.AttemptDtos.AnswerConflict>> handleAnswerConflict(
            AnswerVersionConflictException ex) {
        return ResponseEntity.status(409)
                .body(new ApiResponse<>(
                        ErrorCode.ANSWER_VERSION_CONFLICT.code(),
                        ex.getConflict().message(),
                        ex.getConflict()));
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, ConstraintViolationException.class})
    public ResponseEntity<ApiResponse<Object>> handleValidation(Exception ex) {
        String message = ex instanceof MethodArgumentNotValidException manv
                ? manv.getBindingResult().getAllErrors().stream()
                        .findFirst()
                        .map(error -> error.getDefaultMessage() != null ? error.getDefaultMessage() : "参数无效")
                        .orElse("参数无效")
                : ex.getMessage();
        return ResponseEntity.badRequest().body(new ApiResponse<>(ErrorCode.BAD_REQUEST.code(), message, null));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Object>> handleUnreadable(HttpMessageNotReadableException ex) {
        return ResponseEntity.badRequest().body(new ApiResponse<>(40000, "请求内容格式错误", null));
    }

    @ExceptionHandler(DuplicateKeyException.class)
    public ResponseEntity<ApiResponse<Object>> handleDuplicate(DuplicateKeyException ex) {
        return ResponseEntity.status(409).body(new ApiResponse<>(40900, "数据已存在或发生并发冲突", null));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<Object>> handleUploadSize(MaxUploadSizeExceededException ex) {
        return ResponseEntity.badRequest().body(new ApiResponse<>(40000, "文件大小不能超过 5MB", null));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Object>> handleUnexpected(Exception ex) {
        log.error("Unhandled request error", ex);
        return ResponseEntity.internalServerError().body(new ApiResponse<>(50000, "服务器内部错误", null));
    }

    public static Map<String, Object> details(String message) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("message", message);
        result.put("time", Instant.now().toString());
        return result;
    }
}
