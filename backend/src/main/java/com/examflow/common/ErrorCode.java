package com.examflow.common;

public enum ErrorCode {
    BAD_REQUEST(40000, 400),
    UNAUTHORIZED(40100, 401),
    FORBIDDEN(40300, 403),
    NOT_FOUND(40400, 404),
    CONFLICT(40900, 409),
    ANSWER_VERSION_CONFLICT(40901, 409),
    EXAM_TIME_CONFLICT(40902, 409),
    GRADING_BUSY(40903, 409),
    INTERNAL_ERROR(50000, 500);

    private final int code;
    private final int httpStatus;

    ErrorCode(int code, int httpStatus) {
        this.code = code;
        this.httpStatus = httpStatus;
    }

    public int code() {
        return code;
    }

    public int httpStatus() {
        return httpStatus;
    }
}
