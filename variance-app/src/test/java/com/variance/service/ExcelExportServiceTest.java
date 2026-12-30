package com.variance.service;

import com.variance.model.AppData;
import com.variance.model.Branch;
import com.variance.model.ItemType;
import com.variance.model.VarianceRecord;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.*;

class ExcelExportServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void exportsBranchSheetsWithFormulasAndEmbeddedCharts() throws Exception {
        AppData appData = new AppData();
        Branch firstBranch = new Branch("branch-1", "A/B");
        Branch secondBranch = new Branch("branch-2", "A?B");
        ItemType item = new ItemType("item-1", "Milk", true);
        appData.getBranches().add(firstBranch);
        appData.getBranches().add(secondBranch);
        appData.getItemTypes().add(item);
        appData.getEntries().add(new VarianceRecord("branch-1", "item-1",
                LocalDate.of(2026, 12, 1), new BigDecimal("125.50")));
        appData.getEntries().add(new VarianceRecord("branch-1", "item-1",
                LocalDate.of(2026, 12, 5), new BigDecimal("-25.25")));

        Path output = tempDir.resolve("variance.xlsx");
        new ExcelExportService().exportToExcel(
                YearMonth.of(2026, 12), output, appData);

        assertTrue(Files.exists(output));
        try (InputStream input = Files.newInputStream(output);
             XSSFWorkbook workbook = new XSSFWorkbook(input)) {
            assertEquals(2, workbook.getNumberOfSheets());
            assertNotNull(workbook.getSheet("A_B"));
            assertNotNull(workbook.getSheet("A_B (2)"));

            var sheet = workbook.getSheet("A_B");
            assertEquals("Item Type", sheet.getRow(0).getCell(0).getStringCellValue());
            assertEquals("Dec 05", sheet.getRow(0).getCell(5).getStringCellValue());
            assertEquals(125.50, sheet.getRow(1).getCell(1).getNumericCellValue(), 0.001);
            assertTrue(sheet.getRow(1).getCell(32).getCellFormula().startsWith("SUM("));
            assertTrue(sheet.getRow(2).getCell(1).getCellFormula().startsWith("SUM("));
            assertFalse(sheet.getDrawingPatriarch().getCharts().isEmpty());
        }
    }

    @Test
    void rejectsAnEmptyBranchSelection() {
        assertThrows(IllegalArgumentException.class, () ->
                new ExcelExportService().exportToExcel(
                        YearMonth.of(2026, 12), tempDir.resolve("empty.xlsx"),
                        new AppData(), java.util.List.of()));
    }
}
