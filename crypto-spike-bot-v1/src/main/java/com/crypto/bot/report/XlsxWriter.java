package com.crypto.bot.report;

import java.io.FileOutputStream;
import java.io.IOException;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import com.crypto.bot.model.PortfolioSnapshot;
import com.crypto.bot.model.Position;
import com.crypto.bot.model.TradeClosed;

public class XlsxWriter {

    private XSSFWorkbook wb;
    private Sheet openSheet;
    private Sheet closedSheet;
    private Sheet equitySheet;

    private int rowOpen = 1;
    private int rowClosed = 1;
    private int rowEquity = 1;

    private final String file;

    public XlsxWriter(String file) {
        this.file = file;
        this.wb = new XSSFWorkbook();
    }

    public void initSheets() {
        openSheet = wb.createSheet("OPEN");
        closedSheet = wb.createSheet("CLOSED");
        equitySheet = wb.createSheet("EQUITY");

        // OPEN
        Row o = openSheet.createRow(0);
        o.createCell(0).setCellValue("Symbol");
        o.createCell(1).setCellValue("Qty");
        o.createCell(2).setCellValue("EntryPrice");
        o.createCell(3).setCellValue("EntryTime");

        // CLOSED
        Row c = closedSheet.createRow(0);
        c.createCell(0).setCellValue("Symbol");
        c.createCell(1).setCellValue("Qty");
        c.createCell(2).setCellValue("EntryPrice");
        c.createCell(3).setCellValue("ExitPrice");
        c.createCell(4).setCellValue("PnL");
        c.createCell(5).setCellValue("Reason");
        c.createCell(6).setCellValue("EntryTime");
        c.createCell(7).setCellValue("ExitTime");

        // EQUITY
        Row e = equitySheet.createRow(0);
        e.createCell(0).setCellValue("Timestamp");
        e.createCell(1).setCellValue("Cash");
        e.createCell(2).setCellValue("Unrealized");
        e.createCell(3).setCellValue("Equity");
        e.createCell(4).setCellValue("Exposure%");
    }

    public void appendOpen(Position p) {
        Row r = openSheet.createRow(rowOpen++);
        r.createCell(0).setCellValue(p.symbol);
        r.createCell(1).setCellValue(p.qty);
        r.createCell(2).setCellValue(p.entryPrice);
        r.createCell(3).setCellValue(p.entryTime);
    }

    public void appendClosed(TradeClosed c) {
        Row r = closedSheet.createRow(rowClosed++);
        r.createCell(0).setCellValue(c.symbol);
        r.createCell(1).setCellValue(c.qty);
        r.createCell(2).setCellValue(c.entryPrice);
        r.createCell(3).setCellValue(c.exitPrice);
        r.createCell(4).setCellValue(c.pnl);
        r.createCell(5).setCellValue(c.reason);
        r.createCell(6).setCellValue(c.entryTime);
        r.createCell(7).setCellValue(c.exitTime);
    }

    public void appendEquity(PortfolioSnapshot s) {
        Row r = equitySheet.createRow(rowEquity++);
        r.createCell(0).setCellValue(s.timestamp);
        r.createCell(1).setCellValue(s.cash);
        r.createCell(2).setCellValue(s.unrealized);
        r.createCell(3).setCellValue(s.equity);
        r.createCell(4).setCellValue(s.exposurePct);
    }

    public void close() {
        try (FileOutputStream out = new FileOutputStream(file)) {
            wb.write(out);
        } catch (IOException e) {
            e.printStackTrace();
        }
        try {
            wb.close();
        } catch (Exception ignore) {}
    }
}