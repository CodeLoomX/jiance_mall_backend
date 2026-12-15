package com.jiance.business.report;

import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.WriteListener;
import jakarta.servlet.http.HttpServletResponse;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

class BusinessSheetTest {
    @Test
    void exportKeepsTextMasksPhonesAndStoresNumericAmountsAcrossFlushes() throws Exception {
        var res=mock(HttpServletResponse.class);
        var bytes=new ByteArrayOutputStream();
        when(res.getOutputStream()).thenReturn(new ServletOutputStream() {
            @Override public boolean isReady() { return true; }
            @Override public void setWriteListener(WriteListener listener) {}
            @Override public void write(int b) { bytes.write(b); }
        });
        try (var writer=new BusinessSheet("订单","订单号","备注","实收（元）")) {
            for (int i=0;i<135;i++)
                writer.append("L13800000001a","=联系13800000001",BusinessSheet.yuan(1005));
            writer.write(res);
        }
        try (var book=new XSSFWorkbook(new ByteArrayInputStream(bytes.toByteArray()))) {
            var sheet=book.getSheetAt(0);
            assertEquals(135,sheet.getLastRowNum());
            assertEquals("L13800000001a",sheet.getRow(1).getCell(0).getStringCellValue());
            var note=sheet.getRow(1).getCell(1);
            assertEquals(CellType.STRING,note.getCellType());
            assertEquals("=联系138****0001",note.getStringCellValue());
            assertEquals(10.05,sheet.getRow(135).getCell(2).getNumericCellValue());
        }
    }
}
