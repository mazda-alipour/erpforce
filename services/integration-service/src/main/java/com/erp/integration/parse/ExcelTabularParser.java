// ExcelTabularParser: POI reader for xls/xlsx with merged-cell value propagation and multi-sheet support.
package com.erp.integration.parse;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Component;

@Component
public class ExcelTabularParser implements TabularParser {

    private final DataFormatter formatter = new DataFormatter();

    @Override
    public boolean supports(String filename) {
        if (filename == null) {
            return false;
        }
        String lower = filename.toLowerCase();
        return lower.endsWith(".xlsx") || lower.endsWith(".xls");
    }

    @Override
    public List<ParsedSheet> parse(InputStream content, String filename) {
        try (Workbook workbook = WorkbookFactory.create(content)) {
            List<ParsedSheet> sheets = new ArrayList<>();
            for (int i = 0; i < workbook.getNumberOfSheets(); i++) {
                ParsedSheet parsed = parseSheet(workbook.getSheetAt(i));
                if (parsed != null) {
                    sheets.add(parsed);
                }
            }
            if (sheets.isEmpty()) {
                throw new com.erp.shared.exception.BadRequestException("workbook has no non-empty sheet");
            }
            return sheets;
        } catch (com.erp.shared.exception.ApiException exc) {
            throw exc;
        } catch (Exception exc) {
            throw new com.erp.shared.exception.BadRequestException("Excel parse failed: " + exc.getMessage());
        }
    }

    private ParsedSheet parseSheet(Sheet sheet) {
        MergedExpansion merged = expandMergedCells(sheet);
        List<String> headers = null;
        List<List<String>> rows = new ArrayList<>();
        for (Row row : sheet) {
            List<String> values = readRow(row, merged);
            if (values.stream().allMatch(v -> v == null || v.isBlank())) {
                continue;
            }
            if (headers == null) {
                headers = values;
            } else {
                rows.add(values);
            }
        }
        if (headers == null) {
            return null;
        }
        return new ParsedSheet(sheet.getSheetName(), headers, rows);
    }

    private List<String> readRow(Row row, MergedExpansion merged) {
        int physicalWidth = Math.max(row.getLastCellNum(), 0);
        int mergedWidth = merged.widthFor(row.getRowNum());
        int width = Math.max(physicalWidth, mergedWidth);
        List<String> values = new ArrayList<>();
        for (int c = 0; c < width; c++) {
            String value = merged.valueFor(row.getRowNum(), c);
            if (value == null) {
                Cell cell = row.getCell(c);
                value = cell == null ? "" : formatter.formatCellValue(cell).trim();
            }
            values.add(value == null ? "" : value);
        }
        return values;
    }

    private MergedExpansion expandMergedCells(Sheet sheet) {
        Map<Integer, Map<Integer, String>> byRow = new HashMap<>();
        for (int i = 0; i < sheet.getNumMergedRegions(); i++) {
            var region = sheet.getMergedRegion(i);
            String masterValue = cellText(sheet, region.getFirstRow(), region.getFirstColumn());
            for (int r = region.getFirstRow(); r <= region.getLastRow(); r++) {
                for (int c = region.getFirstColumn(); c <= region.getLastColumn(); c++) {
                    if (r == region.getFirstRow() && c == region.getFirstColumn()) {
                        continue;
                    }
                    byRow.computeIfAbsent(r, k -> new HashMap<>()).put(c, masterValue);
                }
            }
        }
        return new MergedExpansion(byRow);
    }

    private String cellText(Sheet sheet, int rowIdx, int colIdx) {
        Row row = sheet.getRow(rowIdx);
        if (row == null) {
            return "";
        }
        Cell cell = row.getCell(colIdx);
        return cell == null ? "" : formatter.formatCellValue(cell).trim();
    }

    private record MergedExpansion(Map<Integer, Map<Integer, String>> byRow) {
        String valueFor(int row, int col) {
            Map<Integer, String> rowMap = byRow.get(row);
            return rowMap == null ? null : rowMap.get(col);
        }

        int widthFor(int row) {
            Map<Integer, String> rowMap = byRow.get(row);
            return rowMap == null || rowMap.isEmpty() ? 0 : java.util.Collections.max(rowMap.keySet()) + 1;
        }
    }
}
