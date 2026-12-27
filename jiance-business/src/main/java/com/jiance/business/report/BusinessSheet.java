package com.jiance.business.report;

import com.jiance.common.utils.file.FileUtils;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.Objects;
import static com.jiance.business.order.TradeData.maskText;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;

public final class BusinessSheet implements AutoCloseable {
    private final SXSSFWorkbook book = new SXSSFWorkbook(100);
    private final CellStyle heading = book.createCellStyle();
    private final CellStyle amount = book.createCellStyle();
    private final String title;
    private final String[] columns;
    private Sheet sheet;
    private int position;

    public BusinessSheet(String title, String... columns) {
        this.title = title;
        this.columns = columns;
        book.setCompressTempFiles(true);
        Font bold = book.createFont();
        bold.setBold(true);
        bold.setColor(IndexedColors.WHITE.getIndex());
        heading.setFont(bold);
        heading.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        heading.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        amount.setDataFormat(book.createDataFormat().getFormat("#,##0.00"));
        startSheet();
    }

    private void startSheet() {
        sheet = book.createSheet(book.getNumberOfSheets()==0 ? title : title + (book.getNumberOfSheets()+1));
        sheet.createFreezePane(0,1);
        position=0;
        Row header=sheet.createRow(position++);
        header.setHeightInPoints(22);
        for (int i=0;i<columns.length;i++) {
            String label=columns[i];
            Cell cell=header.createCell(i);
            cell.setCellValue(label);
            cell.setCellStyle(heading);
            int width=switch(label) {
                case "订单号","项目","公司或单位","班期","客户标签","需求","备注","课程","接待地址","接待说明" -> 38;
                case "收款时间","退款时间","撤销时间","创建时间","注册时间","最近登录","回访时间","开班时间","接待时间","建档时间" -> 23;
                default -> 18;
            };
            sheet.setColumnWidth(i,width*256);
        }
    }

    private void finishSheet() {
        sheet.setAutoFilter(new CellRangeAddress(0,position-1,0,columns.length-1));
    }

    public void append(Object... values) {
        if (values.length!=columns.length) throw new IllegalArgumentException("导出字段数量不匹配");
        if (position>=1_048_576) {
            finishSheet();
            startSheet();
        }
        Row row=sheet.createRow(position++);
        for (int i=0; i<values.length; i++) {
            Object value=values[i];
            if (value==null) continue;
            Cell cell=row.createCell(i);
            if (value instanceof BigDecimal money) {
                cell.setCellValue(money.doubleValue());
                cell.setCellStyle(amount);
            } else if (value instanceof Number count) {
                cell.setCellValue(count.doubleValue());
            } else {
                // 所有用户文本均写成字符串单元格。备注中的手机号也按导出规则脱敏。
                String text=value.toString();
                if (!columns[i].equals("订单号") && !columns[i].endsWith(" ID")) text=maskText(text);
                cell.setCellValue(text);
            }
        }
    }

    public void write(HttpServletResponse res) throws IOException {
        finishSheet();
        res.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        res.setHeader("Cache-Control","no-store");
        FileUtils.setAttachmentResponseHeader(res,title+".xlsx");
        book.write(res.getOutputStream());
    }

    public static BigDecimal yuan(Object fen) {
        return fen==null ? null : BigDecimal.valueOf(((Number)fen).longValue(),2);
    }

    public static String label(Object key) {
        return switch (Objects.toString(key,"")) {
            case "course" -> "课程";
            case "product" -> "商品";
            case "visit" -> "到访预约";
            case "pending_schedule" -> "待排班";
            case "pending_confirm" -> "待确认";
            case "pending_delivery" -> "待交付";
            case "scheduled" -> "已排班";
            case "completed" -> "已完成";
            case "mock" -> "模拟支付";
            case "offline" -> "线下收款";
            case "wx_pay" -> "微信支付";
            case "paid" -> "已支付";
            case "unrecorded" -> "金额未登记";
            case "refunding" -> "退款审核中";
            case "refunded" -> "已退款";
            case "voided" -> "已撤销";
            case "pending" -> "待跟进";
            case "confirmed" -> "已确认";
            case "arrived" -> "已到访";
            case "cancelled" -> "已取消";
            case "contacted" -> "已联系";
            case "callback" -> "待回访";
            case "closed" -> "已结束";
            default -> Objects.toString(key,"");
        };
    }

    @Override
    public void close() throws IOException {
        book.close();
    }
}
