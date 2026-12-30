package com.variance.service;

import org.apache.poi.xssf.usermodel.*;
import java.io.*;
import java.nio.file.*;
import java.time.*;
import com.variance.model.*;

/**
 * Service handling Excel export for variances.
 */
public class ExcelExportService {

    /**
     * Exports variance data into an Excel workbook.
     * @param yearMonth The target year and month.
     * @param outputFile Path of the .xlsx file to be written.
     * @param appData Application data (branches, items, entries).
     */
    public void exportToExcel(YearMonth yearMonth, Path outputFile, AppData appData) throws IOException {
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            for (Branch branch : appData.getBranches()) {
                XSSFSheet sheet = workbook.createSheet(branch.getName().substring(0, Math.min(31, branch.getName().length())));
                buildSheet(sheet, branch, yearMonth, appData);
            }
            try (OutputStream out = Files.newOutputStream(outputFile)) {
                workbook.write(out);
            }
        }
    }

    private void buildSheet(XSSFSheet sheet, Branch branch, YearMonth yearMonth, AppData appData) {
        // Header, rows, formulas, and optional embedded charts.
    }
}