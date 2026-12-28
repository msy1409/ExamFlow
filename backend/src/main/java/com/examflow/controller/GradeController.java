package com.examflow.controller;

import com.examflow.common.ApiResponse;
import com.examflow.common.PageResult;
import com.examflow.dto.ResultDtos.AttemptResultRow;
import com.examflow.dto.ResultDtos.WrongQuestionView;
import com.examflow.security.RequireRole;
import com.examflow.security.Role;
import com.examflow.service.ResultQueryService;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class GradeController {
    private final ResultQueryService service;

    public GradeController(ResultQueryService service) {
        this.service = service;
    }

    @GetMapping("/exams/{examId}/results")
    @RequireRole({Role.ADMIN, Role.TEACHER})
    @Operation(summary = "教师分页查看本场考试参与和成绩")
    public ApiResponse<PageResult<AttemptResultRow>> results(
            @PathVariable Long examId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long size) {
        return ApiResponse.ok(service.listExamResults(examId, status, page, size));
    }

    @GetMapping("/wrong-questions")
    @RequireRole(Role.STUDENT)
    @Operation(summary = "分页查询当前学生错题")
    public ApiResponse<PageResult<WrongQuestionView>> wrongs(
            @RequestParam(required = false) Long examId,
            @RequestParam(required = false) String type,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long size) {
        return ApiResponse.ok(service.wrongQuestions(examId, type, page, size));
    }
}
