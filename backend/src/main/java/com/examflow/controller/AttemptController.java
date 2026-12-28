package com.examflow.controller;

import com.examflow.common.ApiResponse;
import com.examflow.dto.AttemptDtos.GradeView;
import com.examflow.dto.AttemptDtos.SaveAnswerRequest;
import com.examflow.dto.AttemptDtos.SavedAnswer;
import com.examflow.dto.AttemptDtos.SubmissionView;
import com.examflow.dto.AttemptDtos.TakeExamView;
import com.examflow.security.RequireRole;
import com.examflow.security.Role;
import com.examflow.service.AttemptService;
import com.examflow.service.ResultQueryService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/attempts")
public class AttemptController {
    private final AttemptService attemptService;
    private final ResultQueryService resultQueryService;

    public AttemptController(AttemptService attemptService, ResultQueryService resultQueryService) {
        this.attemptService = attemptService;
        this.resultQueryService = resultQueryService;
    }

    @PostMapping("/start/{examId}")
    @RequireRole(Role.STUDENT)
    @Operation(summary = "开始或继续考试，由服务端创建记录并计算截止时间")
    public ApiResponse<TakeExamView> start(@PathVariable Long examId) {
        return ApiResponse.ok(attemptService.start(examId));
    }

    @GetMapping("/{attemptId}")
    @RequireRole(Role.STUDENT)
    @Operation(summary = "刷新后从服务端恢复考试和截止时间")
    public ApiResponse<TakeExamView> resume(@PathVariable Long attemptId) {
        return ApiResponse.ok(attemptService.resume(attemptId));
    }

    @PutMapping("/{attemptId}/answers")
    @RequireRole(Role.STUDENT)
    @Operation(summary = "使用答案版本号乐观锁保存答案")
    public ApiResponse<SavedAnswer> save(@PathVariable Long attemptId, @Valid @RequestBody SaveAnswerRequest request) {
        return ApiResponse.ok(attemptService.save(attemptId, request));
    }

    @PostMapping("/{attemptId}/submit")
    @RequireRole(Role.STUDENT)
    @Operation(summary = "手动交卷；重复请求幂等返回同一成绩")
    public ApiResponse<SubmissionView> submit(@PathVariable Long attemptId) {
        return ApiResponse.ok(attemptService.submit(attemptId, true));
    }

    @GetMapping("/{attemptId}/result")
    @Operation(summary = "查看成绩与逐题详情（学生仅可访问自己的记录）")
    public ApiResponse<GradeView> result(@PathVariable Long attemptId) {
        return ApiResponse.ok(resultQueryService.getResult(attemptId));
    }
}
