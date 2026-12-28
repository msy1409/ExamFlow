package com.examflow.service;

import com.examflow.common.BusinessException;
import com.examflow.dto.QuestionDtos.ImportError;
import com.examflow.dto.QuestionDtos.ImportResult;
import com.examflow.dto.QuestionDtos.OptionItem;
import com.examflow.dto.QuestionDtos.QuestionRequest;
import com.examflow.entity.QuestionEntity;
import com.examflow.mapper.QuestionMapper;
import com.examflow.security.AuthContext;
import com.examflow.util.JsonUtil;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class QuestionExcelService {
    private static final int MAX_ROWS = 1000;
    private final QuestionService questionService;
    private final QuestionMapper questionMapper;

    public QuestionExcelService(QuestionService questionService, QuestionMapper questionMapper) {
        this.questionService = questionService;
        this.questionMapper = questionMapper;
    }

    public ImportResult importExcel(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw BusinessException.badRequest("请选择 Excel 文件");
        }
        if (file.getSize() > 5L * 1024 * 1024) {
            throw BusinessException.badRequest("文件大小不能超过 5MB");
        }
        String name = file.getOriginalFilename();
        if (name == null || !name.toLowerCase(Locale.ROOT).endsWith(".xlsx")) {
            throw BusinessException.badRequest("仅支持 .xlsx 文件");
        }
        try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
            if (workbook.getNumberOfSheets() == 0) {
                throw BusinessException.badRequest("工作簿中没有工作表");
            }
            Sheet sheet = workbook.getSheetAt(0);
            int physicalRows = sheet.getLastRowNum();
            if (physicalRows < 1) {
                throw BusinessException.badRequest("文件没有题目数据");
            }
            if (physicalRows > MAX_ROWS) {
                throw BusinessException.badRequest("单次最多导入 " + MAX_ROWS + " 道题");
            }
            DataFormatter formatter = new DataFormatter();
            List<ImportError> errors = new ArrayList<>();
            int total = 0;
            int success = 0;
            for (int index = 1; index <= physicalRows; index++) {
                Row row = sheet.getRow(index);
                if (row == null || isBlank(row, formatter)) {
                    continue;
                }
                total++;
                try {
                    QuestionRequest request = parseRow(row, formatter);
                    QuestionService.validate(request);
                    questionService.create(request);
                    success++;
                } catch (RuntimeException ex) {
                    errors.add(new ImportError(index + 1, ex.getMessage() == null ? "数据格式无效" : ex.getMessage()));
                }
            }
            return new ImportResult(total, success, errors.size(), errors);
        } catch (BusinessException ex) {
            throw ex;
        } catch (IOException | RuntimeException ex) {
            if (ex instanceof BusinessException businessException) {
                throw businessException;
            }
            throw BusinessException.badRequest("Excel 文件无法读取或内容损坏");
        }
    }

    public byte[] exportExcel() {
        List<QuestionEntity> questions = questionMapper.selectList(null).stream()
                .filter(item -> !Boolean.TRUE.equals(item.getDeleted()))
                .filter(item -> AuthContext.get().role() == com.examflow.security.Role.ADMIN
                        || item.getCreatedBy().equals(AuthContext.get().id()))
                .toList();
        try (Workbook workbook = new XSSFWorkbook();
                ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("题目");
            Row header = sheet.createRow(0);
            String[] headers = {
                "content", "type", "optionsJson", "correctAnswersJson", "analysis", "category", "difficulty"
            };
            for (int i = 0; i < headers.length; i++) {
                header.createCell(i).setCellValue(headers[i]);
            }
            int rowIndex = 1;
            for (QuestionEntity question : questions) {
                Row row = sheet.createRow(rowIndex++);
                row.createCell(0).setCellValue(question.getContent());
                row.createCell(1).setCellValue(question.getType());
                row.createCell(2).setCellValue(question.getOptionsJson());
                row.createCell(3).setCellValue(question.getCorrectAnswerJson());
                row.createCell(4).setCellValue(question.getAnalysis() == null ? "" : question.getAnalysis());
                row.createCell(5).setCellValue(question.getCategory());
                row.createCell(6).setCellValue(question.getDifficulty());
            }
            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("导出 Excel 失败", ex);
        }
    }

    private QuestionRequest parseRow(Row row, DataFormatter formatter) {
        String content = value(row, 0, formatter);
        String type = value(row, 1, formatter).toUpperCase(Locale.ROOT);
        String optionsJson = value(row, 2, formatter);
        String answersJson = value(row, 3, formatter);
        String analysis = value(row, 4, formatter);
        String category = value(row, 5, formatter);
        String difficulty = value(row, 6, formatter).toUpperCase(Locale.ROOT);
        OptionItem[] options;
        List<String> answers;
        try {
            options = JsonUtil.fromJson(optionsJson, OptionItem[].class);
        } catch (RuntimeException ex) {
            throw BusinessException.badRequest("optionsJson 必须是 [{\"key\":\"A\",\"text\":\"...\"}] 格式");
        }
        try {
            answers = JsonUtil.stringList(answersJson);
        } catch (RuntimeException ex) {
            throw BusinessException.badRequest("correctAnswersJson 必须是字符串数组");
        }
        return new QuestionRequest(
                content, type, List.of(options), answers, analysis.isBlank() ? null : analysis, category, difficulty);
    }

    private boolean isBlank(Row row, DataFormatter formatter) {
        for (int i = 0; i <= 6; i++) {
            if (!value(row, i, formatter).isBlank()) {
                return false;
            }
        }
        return true;
    }

    private String value(Row row, int index, DataFormatter formatter) {
        Cell cell = row.getCell(index);
        return cell == null ? "" : formatter.formatCellValue(cell).trim();
    }
}
