package com.crypto.bot.report;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/**
 * Excel giornaliero:
 *   righe = crypto
 *   colonne = orari HH:mm ogni 30 minuti
 *   file = prefix_MMDD.xlsx
 */
public final class DailyExcelSnapshotWriter {

    public enum Mode {
        CLOSED_PNL,
        DAILY_VOLUME
    }

    private static final Path BASE_DIR = Paths.get(
            "C:\\work\\test\\try2buy_v1\\performance");

    private static final ZoneId ZONE = ZoneId.of("Europe/Rome");
    private static final DateTimeFormatter FILE_DATE =
            DateTimeFormatter.ofPattern("MMdd");
    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("HH:mm");

    private DailyExcelSnapshotWriter() {
    }

    public static LocalTime slot(ZonedDateTime now) {
        int minute = now.withZoneSameInstant(ZONE).getMinute() < 30 ? 0 : 30;
        return LocalTime.of(now.withZoneSameInstant(ZONE).getHour(), minute);
    }

    public static ZonedDateTime slotDateTime(ZonedDateTime now) {
        ZonedDateTime z = now.withZoneSameInstant(ZONE);
        LocalTime t = slot(z);
        return z.withHour(t.getHour()).withMinute(t.getMinute())
                .withSecond(0).withNano(0);
    }

    public static Path filePath(String prefix, LocalDate date) throws IOException {
        Files.createDirectories(BASE_DIR);
        return BASE_DIR.resolve(prefix + "_" + date.format(FILE_DATE) + ".xlsx");
    }

    /** Restituisce l'ultimo orario presente nel file del giorno. */
    public static LocalTime lastSlot(String prefix, LocalDate date) throws IOException {
        Path path = filePath(prefix, date);
        if (!Files.exists(path)) return null;

        try (FileInputStream in = new FileInputStream(path.toFile());
             Workbook wb = WorkbookFactory.create(in)) {
            Sheet sheet = wb.getSheet("Data");
            if (sheet == null) return null;
            Row header = sheet.getRow(0);
            if (header == null) return null;

            LocalTime last = null;
            for (int c = 1; c < header.getLastCellNum(); c++) {
                Cell cell = header.getCell(c);
                if (cell == null || cell.getStringCellValue().isBlank()) continue;
                try {
                    LocalTime t = LocalTime.parse(cell.getStringCellValue(), TIME);
                    if (last == null || t.isAfter(last)) last = t;
                } catch (Exception ignore) {
                }
            }
            return last;
        } catch (Exception e) {
            throw new IOException("Errore lettura " + path, e);
        }
    }

    /**
     * Scrive la fotografia del periodo. Se mancano intervalli di 30 minuti,
     * crea comunque le colonne e lascia le celle vuote.
     */
    public static synchronized void writeSnapshot(
            String prefix,
            ZonedDateTime now,
            Map<String, Double> values,
            Mode mode) throws IOException {

        ZonedDateTime z = now.withZoneSameInstant(ZONE);
        LocalDate date = z.toLocalDate();
        LocalTime current = slot(z);
        Path path = filePath(prefix, date);

        Workbook wb;
        if (Files.exists(path)) {
            try (FileInputStream in = new FileInputStream(path.toFile())) {
                wb = WorkbookFactory.create(in);
            } catch (Exception e) {
                throw new IOException("Errore apertura " + path, e);
            }
        } else {
            wb = new XSSFWorkbook();
        }

        try {
            Sheet sheet = wb.getSheet("Data");
            if (sheet == null) sheet = wb.createSheet("Data");

            CellStyle headerStyle = createHeaderStyle(wb);
            CellStyle numberStyle = createNumberStyle(wb);

            Row header = sheet.getRow(0);
            if (header == null) header = sheet.createRow(0);
            Cell h0 = header.getCell(0);
            if (h0 == null) h0 = header.createCell(0);
            h0.setCellValue("Crypto");
            h0.setCellStyle(headerStyle);

            TreeSet<String> symbols = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            for (int r = 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row != null && row.getCell(0) != null) {
                    String s = row.getCell(0).getStringCellValue();
                    if (!s.isBlank()) symbols.add(s);
                }
            }
            if (values != null) symbols.addAll(values.keySet());

            int currentCol = findColumn(header, current);
            if (currentCol < 0) {
                LocalTime last = lastHeaderTime(header);
                currentCol = appendSlots(header, last, current, headerStyle);
            }

            // Se current era già presente, non crea una seconda colonna.
            setHeader(header, currentCol, current, headerStyle);

            int rowIndex = 1;
            for (String symbol : symbols) {
                Row row = findOrCreateRow(sheet, symbol, rowIndex++);
                Cell cell = row.getCell(currentCol);
                if (cell == null) cell = row.createCell(currentCol);

                Double value = values == null ? null : values.get(symbol);
                if (value == null || value.isNaN() || value.isInfinite()) {
                    cell.setBlank();
                } else {
                    cell.setCellValue(value);
                    cell.setCellStyle(numberStyle);
                }
            }

            // Colora i numeri dopo aver aggiornato la colonna.
            if (mode == Mode.CLOSED_PNL) {
                colorPnlNumbers(sheet);
            } else {
                colorVolumeNumbers(sheet);
            }

            sheet.setColumnWidth(0, 16 * 256);
            for (int c = 1; c <= header.getLastCellNum(); c++) {
                sheet.setColumnWidth(c, 12 * 256);
            }
            sheet.createFreezePane(1, 1);

            try (FileOutputStream out = new FileOutputStream(path.toFile())) {
                wb.write(out);
            }
        } finally {
            wb.close();
        }
    }

    private static int findColumn(Row header, LocalTime wanted) {
        String s = wanted.format(TIME);
        for (int c = 1; c < header.getLastCellNum(); c++) {
            Cell cell = header.getCell(c);
            if (cell != null && s.equals(cell.getStringCellValue())) return c;
        }
        return -1;
    }

    private static LocalTime lastHeaderTime(Row header) {
        LocalTime last = null;
        for (int c = 1; c < header.getLastCellNum(); c++) {
            Cell cell = header.getCell(c);
            if (cell == null || cell.getStringCellValue().isBlank()) continue;
            try {
                LocalTime t = LocalTime.parse(cell.getStringCellValue(), TIME);
                if (last == null || t.isAfter(last)) last = t;
            } catch (Exception ignore) {
            }
        }
        return last;
    }

    private static int appendSlots(
            Row header,
            LocalTime last,
            LocalTime current,
            CellStyle style) {

        if (last == null) {
            setHeader(header, 1, current, style);
            return 1;
        }

        int col = Math.max(1, header.getLastCellNum());
        LocalTime t = last;

        while (t.isBefore(current)) {
            t = t.plusMinutes(30);
            setHeader(header, col, t, style);
            if (t.isBefore(current)) col++;
        }

        return findColumn(header, current);
    }

    private static void setHeader(Row header, int col, LocalTime time, CellStyle style) {
        Cell cell = header.getCell(col);
        if (cell == null) cell = header.createCell(col);
        cell.setCellValue(time.format(TIME));
        cell.setCellStyle(style);
    }

    private static Row findOrCreateRow(Sheet sheet, String symbol, int suggestedRow) {
        for (int r = 1; r <= sheet.getLastRowNum(); r++) {
            Row row = sheet.getRow(r);
            if (row != null && row.getCell(0) != null
                    && symbol.equalsIgnoreCase(row.getCell(0).getStringCellValue())) {
                return row;
            }
        }
        Row row = sheet.getRow(suggestedRow);
        if (row == null) row = sheet.createRow(suggestedRow);
        Cell c = row.getCell(0);
        if (c == null) c = row.createCell(0);
        c.setCellValue(symbol);
        return row;
    }

    private static CellStyle createHeaderStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setBold(true);
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return style;
    }

    private static CellStyle createNumberStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        style.setDataFormat(wb.createDataFormat().getFormat("#,##0.00"));
        return style;
    }

    private static void colorPnlNumbers(Sheet sheet) {
        List<Double> positives = new ArrayList<>();
        List<Double> negatives = new ArrayList<>();

        for (int r = 1; r <= sheet.getLastRowNum(); r++) {
            Row row = sheet.getRow(r);
            if (row == null) continue;
            for (int c = 1; c < row.getLastCellNum(); c++) {
                Cell cell = row.getCell(c);
                if (cell == null || cell.getCellType() != org.apache.poi.ss.usermodel.CellType.NUMERIC) continue;
                double v = cell.getNumericCellValue();
                if (v > 0) positives.add(v);
                if (v < 0) negatives.add(v);
            }
        }

        double avgPos = average(positives);
        double avgNeg = average(negatives);
        Workbook wb = sheet.getWorkbook();

        CellStyle orange = fontStyle(wb, IndexedColors.ORANGE.getIndex());
        CellStyle red = fontStyle(wb, IndexedColors.RED.getIndex());
        CellStyle purple = fontStyle(wb, new XSSFColor(new byte[]{(byte) 128, 0, (byte) 128}));
        CellStyle lightGreen = fontStyle(wb, new XSSFColor(new byte[]{(byte) 102, (byte) 180, (byte) 102}));
        CellStyle darkGreen = fontStyle(wb, new XSSFColor(new byte[]{0, (byte) 110, 0}));
        CellStyle blue = fontStyle(wb, new XSSFColor(new byte[]{0, (byte) 102, (byte) 204}));
        CellStyle black = fontStyle(wb, IndexedColors.BLACK.getIndex());

        for (int r = 1; r <= sheet.getLastRowNum(); r++) {
            Row row = sheet.getRow(r);
            if (row == null) continue;
            for (int c = 1; c < row.getLastCellNum(); c++) {
                Cell cell = row.getCell(c);
                if (cell == null || cell.getCellType() != org.apache.poi.ss.usermodel.CellType.NUMERIC) continue;

                double v = cell.getNumericCellValue();
                if (v < 0) {
                    if (avgNeg != 0 && v <= avgNeg * 2.0) {
                        cell.setCellStyle(purple);       // negativo eccezionale
                    } else if (avgNeg != 0 && v <= avgNeg * 1.25) {
                        cell.setCellStyle(red);          // molto negativo
                    } else {
                        cell.setCellStyle(orange);       // leggermente negativo
                    }
                } else if (v > 0) {
                    if (avgPos != 0 && v >= avgPos * 2.0) {
                        cell.setCellStyle(blue);         // positivo eccezionale
                    } else if (avgPos != 0 && v >= avgPos * 1.25) {
                        cell.setCellStyle(darkGreen);    // molto positivo
                    } else {
                        cell.setCellStyle(lightGreen);  // leggermente positivo
                    }
                } else {
                    cell.setCellStyle(black);
                }
            }
        }
    }

    private static void colorVolumeNumbers(Sheet sheet) {
        double max = 0;
        for (int r = 1; r <= sheet.getLastRowNum(); r++) {
            Row row = sheet.getRow(r);
            if (row == null) continue;
            for (int c = 1; c < row.getLastCellNum(); c++) {
                Cell cell = row.getCell(c);
                if (cell != null && cell.getCellType() == org.apache.poi.ss.usermodel.CellType.NUMERIC) {
                    max = Math.max(max, cell.getNumericCellValue());
                }
            }
        }
        if (max <= 0) return;

        Workbook wb = sheet.getWorkbook();
        CellStyle black = fontStyle(wb, IndexedColors.BLACK.getIndex());
        CellStyle lightGreen = fontStyle(wb, new XSSFColor(new byte[]{(byte) 102, (byte) 180, (byte) 102}));
        CellStyle darkGreen = fontStyle(wb, new XSSFColor(new byte[]{0, (byte) 110, 0}));
        CellStyle blue = fontStyle(wb, new XSSFColor(new byte[]{0, (byte) 102, (byte) 204}));

        for (int r = 1; r <= sheet.getLastRowNum(); r++) {
            Row row = sheet.getRow(r);
            if (row == null) continue;
            for (int c = 1; c < row.getLastCellNum(); c++) {
                Cell cell = row.getCell(c);
                if (cell == null || cell.getCellType() != org.apache.poi.ss.usermodel.CellType.NUMERIC) continue;
                double ratio = cell.getNumericCellValue() / max;
                if (ratio >= .80) cell.setCellStyle(blue);
                else if (ratio >= .50) cell.setCellStyle(darkGreen);
                else if (ratio >= .20) cell.setCellStyle(lightGreen);
                else cell.setCellStyle(black);
            }
        }
    }

    private static CellStyle fontStyle(Workbook wb, short color) {
        CellStyle style = wb.createCellStyle();
        style.setDataFormat(wb.createDataFormat().getFormat("#,##0.00"));
        Font font = wb.createFont();
        font.setBold(true);
        font.setColor(color);
        style.setFont(font);
        return style;
    }

    private static CellStyle fontStyle(Workbook wb, XSSFColor color) {
        CellStyle style = wb.createCellStyle();
        style.setDataFormat(wb.createDataFormat().getFormat("#,##0.00"));
        Font font = wb.createFont();
        font.setBold(true);
        if (font instanceof org.apache.poi.xssf.usermodel.XSSFFont) {
            ((org.apache.poi.xssf.usermodel.XSSFFont) font).setColor(color);
        }
        style.setFont(font);
        return style;
    }

    private static double average(List<Double> values) {
        if (values.isEmpty()) return 0;
        double sum = 0;
        for (double v : values) sum += v;
        return sum / values.size();
    }
}
