package com.examflow.dto;

import com.examflow.dto.AttemptDtos.AnswerConflict;

public class AnswerVersionConflictException extends RuntimeException {
    private final AnswerConflict conflict;

    public AnswerVersionConflictException(AnswerConflict conflict) {
        super(conflict.message());
        this.conflict = conflict;
    }

    public AnswerConflict getConflict() {
        return conflict;
    }
}
