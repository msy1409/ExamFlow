import java.io.FileOutputStream;
import java.nio.file.Path;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/** Generates a real XLSX fixture for API-level import verification. */
public final class ExcelFixtureGenerator {
    private ExcelFixtureGenerator() {}

    public static void main(String[] args) throws Exception {
        Path output = Path.of(args[0]);
        try (Workbook workbook = new XSSFWorkbook();
                FileOutputStream stream = new FileOutputStream(output.toFile())) {
            Sheet sheet = workbook.createSheet("questions");
            String[] headers = {
                "content",
                "type",
                "optionsJson",
                "correctAnswersJson",
                "analysis",
                "category",
                "difficulty"
            };
            Row header = sheet.createRow(0);
            for (int index = 0; index < headers.length; index++) {
                header.createCell(index).setCellValue(headers[index]);
            }
            Row valid = sheet.createRow(1);
            valid.createCell(0).setCellValue("Excel 导入真实单选题");
            valid.createCell(1).setCellValue("SINGLE");
            valid.createCell(2).setCellValue("[{\"key\":\"A\",\"text\":\"正确\"},{\"key\":\"B\",\"text\":\"错误\"}]");
            valid.createCell(3).setCellValue("[\"A\"]");
            valid.createCell(4).setCellValue("由真实 API 导入验证");
            valid.createCell(5).setCellValue("Excel验证");
            valid.createCell(6).setCellValue("EASY");

            Row invalid = sheet.createRow(2);
            invalid.createCell(0).setCellValue("Excel 导入错误答案题");
            invalid.createCell(1).setCellValue("SINGLE");
            invalid.createCell(2).setCellValue("[{\"key\":\"A\",\"text\":\"甲\"},{\"key\":\"B\",\"text\":\"乙\"}]");
            invalid.createCell(3).setCellValue("[\"Z\"]");
            invalid.createCell(4).setCellValue("");
            invalid.createCell(5).setCellValue("Excel验证");
            invalid.createCell(6).setCellValue("EASY");
            workbook.write(stream);
        }
    }
}
