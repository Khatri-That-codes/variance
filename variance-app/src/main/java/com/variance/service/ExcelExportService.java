package com.variance.service;

import com.variance.model.AppData;
import com.variance.model.Branch;
import com.variance.model.ItemType;
import com.variance.model.VarianceRecord;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.CellReference;
import org.apache.poi.xddf.usermodel.chart.AxisCrosses;
import org.apache.poi.xddf.usermodel.chart.AxisPosition;
import org.apache.poi.xddf.usermodel.chart.ChartTypes;
import org.apache.poi.xddf.usermodel.chart.LegendPosition;
import org.apache.poi.xddf.usermodel.chart.MarkerStyle;
import org.apache.poi.xddf.usermodel.chart.XDDFChart;
import org.apache.poi.xddf.usermodel.chart.XDDFCategoryAxis;
import org.apache.poi.xddf.usermodel.chart.XDDFChartLegend;
import org.apache.poi.xddf.usermodel.chart.XDDFDataSource;
import org.apache.poi.xddf.usermodel.chart.XDDFDataSourcesFactory;
import org.apache.poi.xddf.usermodel.chart.XDDFLineChartData;
import org.apache.poi.xddf.usermodel.chart.XDDFNumericalDataSource;
import org.apache.poi.xddf.usermodel.chart.XDDFValueAxis;
import org.apache.poi.xssf.usermodel.XSSFClientAnchor;
import org.apache.poi.xssf.usermodel.XSSFDrawing;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Builds a branch-per-sheet variance workbook with totals and line charts.
 */
public class ExcelExportService {

    private static final DateTimeFormatter HEADER_DATE_FORMAT = DateTimeFormatter.ofPattern("MMM dd");
    private static final String CURRENCY_FORMAT = "$#,##0.00;-$#,##0.00;$0.00";

    private final CalendarService calendarService = new CalendarService();

    public void exportToExcel(YearMonth yearMonth, Path outputFile, AppData appData) throws IOException {
        exportToExcel(yearMonth, outputFile, appData, appData.getBranches());
    }

    public void exportToExcel(YearMonth yearMonth, Path outputFile, AppData appData,
                              List<Branch> branches) throws IOException {
        Objects.requireNonNull(yearMonth, "yearMonth");
        Objects.requireNonNull(outputFile, "outputFile");
        Objects.requireNonNull(appData, "appData");
        Objects.requireNonNull(branches, "branches");
        if (branches.isEmpty()) {
            throw new IllegalArgumentException("Select at least one branch to export.");
        }

        List<LocalDate> dates = getExportDates(yearMonth, branches, appData);
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle totalStyle = createTotalStyle(workbook);
            CellStyle currencyStyle = createCurrencyStyle(workbook, false);
            CellStyle totalCurrencyStyle = createCurrencyStyle(workbook, true);
            Set<String> sheetNames = new HashSet<>();

            for (Branch branch : branches) {
                String sheetName = makeUniqueSheetName(branch.getName(), sheetNames);
                XSSFSheet sheet = workbook.createSheet(sheetName);
                buildSheet(sheet, branch, yearMonth, dates, appData, headerStyle, totalStyle,
                        currencyStyle, totalCurrencyStyle);
            }
            workbook.setForceFormulaRecalculation(true);

            Path parent = outputFile.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (OutputStream output = Files.newOutputStream(outputFile)) {
                workbook.write(output);
            }
        }
    }

    private List<LocalDate> getExportDates(YearMonth month, List<Branch> branches, AppData appData) {
        boolean hasWeekendEntries = appData.getEntries().stream()
                .filter(record -> branches.stream().anyMatch(branch -> branch.getId().equals(record.getBranchId())))
                .anyMatch(record -> YearMonth.from(record.getDate()).equals(month)
                        && isWeekend(record.getDate()));
        return calendarService.getWorkingDates(month, hasWeekendEntries);
    }

    private boolean isWeekend(LocalDate date) {
        return date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY;
    }

    private void buildSheet(XSSFSheet sheet, Branch branch, YearMonth month, List<LocalDate> dates,
                            AppData appData, CellStyle headerStyle, CellStyle totalStyle,
                            CellStyle currencyStyle, CellStyle totalCurrencyStyle) {
        List<ItemType> items = appData.getItemTypes();
        int lastDateColumn = dates.size();
        int monthTotalColumn = lastDateColumn + 1;

        Row header = sheet.createRow(0);
        setStyledCell(header, 0, "Item Type", headerStyle);
        for (int index = 0; index < dates.size(); index++) {
            setStyledCell(header, index + 1, dates.get(index).format(HEADER_DATE_FORMAT), headerStyle);
        }
        setStyledCell(header, monthTotalColumn, "Month Total", headerStyle);

        for (int itemIndex = 0; itemIndex < items.size(); itemIndex++) {
            ItemType item = items.get(itemIndex);
            int rowIndex = itemIndex + 1;
            Row row = sheet.createRow(rowIndex);
            row.createCell(0).setCellValue(item.getName());
            for (int dateIndex = 0; dateIndex < dates.size(); dateIndex++) {
                BigDecimal amount = getAmount(appData.getEntries(), branch, item, dates.get(dateIndex));
                Cell cell = row.createCell(dateIndex + 1);
                cell.setCellValue(amount.doubleValue());
                cell.setCellStyle(currencyStyle);
            }
            Cell totalCell = row.createCell(monthTotalColumn);
            totalCell.setCellFormula("SUM(B" + (rowIndex + 1) + ":"
                    + CellReference.convertNumToColString(lastDateColumn) + (rowIndex + 1) + ")");
            totalCell.setCellStyle(totalCurrencyStyle);
        }

        int totalRowIndex = items.size() + 1;
        Row totals = sheet.createRow(totalRowIndex);
        setStyledCell(totals, 0, "Daily Total", totalStyle);
        for (int dateIndex = 0; dateIndex < dates.size(); dateIndex++) {
            int columnIndex = dateIndex + 1;
            Cell cell = totals.createCell(columnIndex);
            if (items.isEmpty()) {
                cell.setCellValue(0);
            } else {
                String column = CellReference.convertNumToColString(columnIndex);
                cell.setCellFormula("SUM(" + column + "2:" + column + totalRowIndex + ")");
            }
            cell.setCellStyle(totalCurrencyStyle);
        }
        Cell grandTotal = totals.createCell(monthTotalColumn);
        if (dates.isEmpty()) {
            grandTotal.setCellValue(0);
        } else {
            String firstDateColumn = CellReference.convertNumToColString(1);
            String lastDateColumnName = CellReference.convertNumToColString(lastDateColumn);
            grandTotal.setCellFormula("SUM(" + firstDateColumn + (totalRowIndex + 1) + ":"
                    + lastDateColumnName + (totalRowIndex + 1) + ")");
        }
        grandTotal.setCellStyle(totalCurrencyStyle);

        sheet.createFreezePane(1, 1);
        for (int column = 0; column <= monthTotalColumn; column++) {
            sheet.autoSizeColumn(column);
            sheet.setColumnWidth(column, Math.min(sheet.getColumnWidth(column), 12000));
        }
        addLineChart(sheet, branch, items, dates, totalRowIndex, lastDateColumn);
    }

    private BigDecimal getAmount(List<VarianceRecord> records, Branch branch,
                                 ItemType item, LocalDate date) {
        return records.stream()
                .filter(record -> record.getBranchId().equals(branch.getId())
                        && record.getItemId().equals(item.getId())
                        && record.getDate().equals(date))
                .map(VarianceRecord::getAmount)
                .findFirst()
                .orElse(BigDecimal.ZERO);
    }

    private void addLineChart(XSSFSheet sheet, Branch branch, List<ItemType> items,
                              List<LocalDate> dates, int totalRowIndex, int lastDateColumn) {
        if (items.isEmpty() || dates.isEmpty()) {
            return;
        }
        XSSFDrawing drawing = sheet.createDrawingPatriarch();
        XSSFClientAnchor anchor = drawing.createAnchor(
                0, 0, 0, 0, 0, totalRowIndex + 3, Math.max(8, lastDateColumn + 3), totalRowIndex + 20);
        XDDFChart chart = drawing.createChart(anchor);
        chart.setTitleText("Monthly variance by item — " + branch.getName());
        chart.setTitleOverlay(false);
        XDDFChartLegend legend = chart.getOrAddLegend();
        legend.setPosition(LegendPosition.BOTTOM);

        XDDFCategoryAxis categoryAxis = chart.createCategoryAxis(AxisPosition.BOTTOM);
        categoryAxis.setTitle("Date");
        XDDFValueAxis valueAxis = chart.createValueAxis(AxisPosition.LEFT);
        valueAxis.setTitle("Variance ($)");
        valueAxis.setCrosses(AxisCrosses.AUTO_ZERO);

        XDDFDataSource<String> categories = XDDFDataSourcesFactory.fromStringCellRange(
                sheet, new CellRangeAddress(0, 0, 1, lastDateColumn));
        XDDFLineChartData data = (XDDFLineChartData) chart.createData(
                ChartTypes.LINE, categoryAxis, valueAxis);
        for (int itemIndex = 0; itemIndex < items.size(); itemIndex++) {
            int rowIndex = itemIndex + 1;
            XDDFNumericalDataSource<Double> values = XDDFDataSourcesFactory.fromNumericCellRange(
                    sheet, new CellRangeAddress(rowIndex, rowIndex, 1, lastDateColumn));
            XDDFLineChartData.Series series = (XDDFLineChartData.Series) data.addSeries(categories, values);
            series.setTitle(items.get(itemIndex).getName(), null);
            series.setSmooth(false);
            series.setMarkerStyle(MarkerStyle.CIRCLE);
        }
        chart.plot(data);
    }

    private CellStyle createHeaderStyle(XSSFWorkbook workbook) {
        Font font = workbook.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        CellStyle style = workbook.createCellStyle();
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFillPattern(org.apache.poi.ss.usermodel.FillPatternType.SOLID_FOREGROUND);
        return style;
    }

    private CellStyle createTotalStyle(XSSFWorkbook workbook) {
        Font font = workbook.createFont();
        font.setBold(true);
        CellStyle style = workbook.createCellStyle();
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.LIGHT_GREEN.getIndex());
        style.setFillPattern(org.apache.poi.ss.usermodel.FillPatternType.SOLID_FOREGROUND);
        return style;
    }

    private CellStyle createCurrencyStyle(XSSFWorkbook workbook, boolean bold) {
        CellStyle style = workbook.createCellStyle();
        style.setDataFormat(workbook.createDataFormat().getFormat(CURRENCY_FORMAT));
        if (bold) {
            Font font = workbook.createFont();
            font.setBold(true);
            style.setFont(font);
            style.setFillForegroundColor(IndexedColors.LIGHT_GREEN.getIndex());
            style.setFillPattern(org.apache.poi.ss.usermodel.FillPatternType.SOLID_FOREGROUND);
        }
        return style;
    }

    private void setStyledCell(Row row, int column, String value, CellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    private String makeUniqueSheetName(String name, Set<String> usedNames) {
        StringBuilder cleaned = new StringBuilder();
        for (char character : name.trim().toCharArray()) {
            cleaned.append("\\/?*[]:".indexOf(character) >= 0 ? '_' : character);
        }
        String base = cleaned.toString().replaceAll("^'+|'+$", "");
        if (base.isBlank()) {
            base = "Branch";
        }
        String candidate = base.substring(0, Math.min(31, base.length()));
        int suffix = 2;
        while (!usedNames.add(candidate.toLowerCase(Locale.ROOT))) {
            String suffixText = " (" + suffix++ + ")";
            candidate = base.substring(0, Math.min(base.length(), 31 - suffixText.length())) + suffixText;
        }
        return candidate;
    }

}
