package com.example.sshflussi;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.FileOutputStream;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class ExcelWriter {

    private static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
                    .withZone(ZoneId.systemDefault());

    public static void write(String path, List<FileInfo> list,String dir) throws Exception {

        Workbook wb = new XSSFWorkbook();
        Sheet sheet = wb.createSheet(dir.replaceAll("/", "_"));

        int rowIdx = 0;

        Row h = sheet.createRow(rowIdx++);
      //  h.createCell(0).setCellValue("ConnTime");
        h.createCell(0).setCellValue("NOME");
    
        h.createCell(1).setCellValue("MODIFICA");    h.createCell(2).setCellValue("GRANDEZZA");
      //  h.createCell(3).setCellValue("CREAZIONE");

        String conn = FMT.format(java.time.Instant.now());
        
        CellStyle left = wb.createCellStyle();
        left.setAlignment(HorizontalAlignment.LEFT);

        for (FileInfo f : list) {
            Row r = sheet.createRow(rowIdx++);
            //r.createCell(0).setCellValue(conn);
            r.createCell(0).setCellValue(f.name.replaceAll(dir, "").replace("/",""));r.getCell(0).setCellStyle(left);
            r.createCell(2).setCellValue(f.size);r.getCell(2).setCellStyle(left);
            r.createCell(1).setCellValue(f.modify != null ? FMT.format(f.modify) : "");r.getCell(1).setCellStyle(left);
           // r.createCell(3).setCellValue(f.create != null ? FMT.format(f.create) : "");
        }
     // auto-size columns
        for (int i = 0; i < 5; i++) {
            sheet.autoSizeColumn(i);
        }

        try (FileOutputStream fos = new FileOutputStream(path)) {
            wb.write(fos);
        }
        wb.close();
    }
}
