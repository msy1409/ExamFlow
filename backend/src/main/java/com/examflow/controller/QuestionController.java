package com.examflow.controller;

import com.examflow.common.ApiResponse;
import com.examflow.common.PageResult;
import com.examflow.dto.QuestionDtos.ImportResult;
import com.examflow.dto.QuestionDtos.QuestionRequest;
import com.examflow.dto.QuestionDtos.QuestionView;
import com.examflow.security.RequireRole;
import com.examflow.security.Role;
import com.examflow.service.QuestionExcelService;
import com.examflow.service.QuestionService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/questions")
@RequireRole({Role.ADMIN, Role.TEACHER})
public class QuestionController {
    private final QuestionService service;
    private final QuestionExcelService excelService;

    public QuestionController(QuestionService service, QuestionExcelService excelService) {
        this.service = service;
        this.excelService = excelService;
    }

    @GetMapping
    @Operation(summary = "分页查询题库")
    public ApiResponse<PageResult<QuestionView>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String difficulty,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long size) {
        return ApiResponse.ok(service.list(keyword, category, type, difficulty, page, size, false));
    }

    @GetMapping("/{id}")
    @Operation(summary = "查看题目详情")
    public ApiResponse<QuestionView> get(@PathVariable Long id) {
        return ApiResponse.ok(service.get(id, false));
    }

    @PostMapping
    @Operation(summary = "创建题目")
    public ApiResponse<QuestionView> create(@Valid @RequestBody QuestionRequest request) {
        return ApiResponse.ok(service.create(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "修改题目")
    public ApiResponse<QuestionView> update(@PathVariable Long id, @Valid @RequestBody QuestionRequest request) {
        return ApiResponse.ok(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除题目（软删除，不影响历史快照）")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ApiResponse.ok();
    }

    @GetMapping("/categories")
    @Operation(summary = "获取当前用户可用分类")
    public ApiResponse<Map<String, Object>> categories() {
        var page = service.list(null, null, null, null, 1, 100, false);
        return ApiResponse.ok(Map.of(
                "categories",
                page.records().stream()
                        .map(QuestionView::category)
                        .distinct()
                        .sorted()
                        .toList()));
    }

    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "从 Excel 批量导入题目")
    public ApiResponse<ImportResult> importExcel(@RequestPart("file") MultipartFile file) {
        return ApiResponse.ok(excelService.importExcel(file));
    }

    @GetMapping("/export")
    @Operation(summary = "导出当前用户可见题库")
    public ResponseEntity<byte[]> exportExcel() {
        byte[] content = excelService.exportExcel();
        return ResponseEntity.ok()
                .contentType(
                        MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename("examflow-questions.xlsx")
                                .build()
                                .toString())
                .body(content);
    }
}
