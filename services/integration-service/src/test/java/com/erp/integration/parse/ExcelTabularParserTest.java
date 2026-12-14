// ExcelTabularParserTest: multi-sheet reading and merged-cell value propagation.
package com.erp.integration.parse;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.List;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

class ExcelTabularParserTest {

    private final ExcelTabularParser parser = new ExcelTabularParser();

    private InputStream workbook(String content) throws Exception {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("کالاها");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("کد");
            header.createCell(1).setCellValue("نام");
            Row data = sheet.createRow(1);
            data.createCell(0).setCellValue("A-1");
            data.createCell(1).setCellValue("گوشی");
            sheet.addMergedRegion(new CellRangeAddress(3, 4, 0, 1));
            sheet.createRow(3).createCell(0).setCellValue("ناهماهنگ");
            sheet.createRow(4).createCell(0).setCellValue("");
            Sheet second = workbook.createSheet("مشتریان");
            Row header2 = second.createRow(0);
            header2.createCell(0).setCellValue("name");
            second.createRow(1).createCell(0).setCellValue("علی");
            workbook.write(out);
            return new ByteArrayInputStream(out.toByteArray());
        }
    }

    @Test
    void parsesMultipleSheets() throws Exception {
        List<ParsedSheet> sheets = parser.parse(workbook(""), "file.xlsx");
        assertThat(sheets).hasSize(2);
        assertThat(sheets.get(0).name()).isEqualTo("کالاها");
        assertThat(sheets.get(1).headers()).containsExactly("name");
    }

    @Test
    void propagatesMergedCellValues() throws Exception {
        List<ParsedSheet> sheets = parser.parse(workbook(""), "file.xlsx");
        ParsedSheet first = sheets.get(0);
        assertThat(first.rows()).hasSize(3);
        assertThat(first.rows().get(1).get(0)).isEqualTo("ناهماهنگ");
        assertThat(first.rows().get(2).get(0)).isEqualTo("ناهماهنگ");
        assertThat(first.rows().get(2).get(1)).isEqualTo("ناهماهنگ");
    }

    @Test
    void supportsExcelExtensions() {
        assertThat(parser.supports("a.xlsx")).isTrue();
        assertThat(parser.supports("a.xls")).isTrue();
        assertThat(parser.supports("a.csv")).isFalse();
    }
}
