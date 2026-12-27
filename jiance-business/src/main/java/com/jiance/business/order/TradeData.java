package com.jiance.business.order;

import com.jiance.common.core.domain.AjaxResult;
import com.jiance.common.exception.ServiceException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.JdbcUtils;
import org.springframework.stereotype.Repository;

@Repository
public class TradeData {
    private final JdbcTemplate jdbc;

    public TradeData(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public int update(String sql, Object... values) {
        return jdbc.update(sql, values);
    }

    private Map<String,Object> row(ResultSet rs, int index) throws SQLException {
        var meta = rs.getMetaData();
        Map<String,Object> result = new LinkedHashMap<>();
        for (int i = 1; i <= meta.getColumnCount(); i++) {
            String key = JdbcUtils.convertUnderscoreNameToPropertyName(meta.getColumnLabel(i));
            Object value = rs.getObject(i);
            if (value instanceof Timestamp || value instanceof java.time.LocalDateTime)
                value = rs.getString(i).substring(0, 19);
            else if (value instanceof java.sql.Date || value instanceof java.sql.Time)
                value = rs.getString(i);
            result.put(key, value);
        }
        // 订单表用 0 占位以兼容既有非空列。返回订单明细时，未登记金额及其撤销记录仍表示为空。
        if ("offline".equals(result.get("payMethod")) && Integer.valueOf(0).equals(result.get("paidFen"))
                && ("unrecorded".equals(result.get("payStatus")) || "voided".equals(result.get("payStatus")))) {
            result.replace("amountFen", null);
            result.put("paidFen", null);
        }
        return result;
    }

    public List<Map<String,Object>> list(String sql, Object... args) {
        return jdbc.query(sql, this::row, args);
    }

    public Map<String,Object> one(String sql, Object... args) {
        var rows = list(sql, args);
        return rows.isEmpty() ? null : rows.get(0);
    }

    public long count(String sql, Object... args) {
        return jdbc.queryForObject(sql, Long.class, args);
    }

    public static long number(Map<String,Object> row, String key) {
        return ((Number)row.get(key)).longValue();
    }

    public static boolean enabled(Map<String,Object> row) {
        Object flag = row.get("onlinePayEnabled");
        return Boolean.TRUE.equals(flag) || "1".equals(String.valueOf(flag));
    }

    public static String clean(String value, int max) {
        String text = value == null ? "" : value.strip();
        if (text.length() > max) throw new ServiceException("内容超过 " + max + " 个字符", 400);
        return text;
    }

    public static String required(String value, int max, String field) {
        String text = clean(value, max);
        if (text.isEmpty()) throw new ServiceException("请填写" + field, 400);
        return text;
    }

    public static String mask(Object phone) {
        return phone == null ? "" : phone.toString().replaceAll("(?<=.{3}).(?=.{4})", "*");
    }

    public static void maskFields(Map<String,Object> row, String... fields) {
        for (String key:fields) {
            if (row.get(key) instanceof String text) row.put(key,maskText(text));
        }
    }

    public static String maskText(String text) {
        return text.replaceAll("(?<![0-9])(1[3-9][0-9])[ -]?[0-9]{4}[ -]?([0-9]{4})(?![0-9])","$1****$2");
    }

    public void event(String subject, long id, Long member, String actor, String action, String detail, String nextTime) {
        update("""
            insert into trade_event(subject,target_id,member_id,actor,action,detail,next_time)
            values(?,?,?,?,?,?,?)
            """, subject,id,member,actor,action,maskText(clean(detail,500)),nextTime);
    }

    public void event(String subject, long id, Long member, String actor, String action, String detail) {
        event(subject,id,member,actor,action,detail,null);
    }

    public static class Filter {
        private final StringJoiner clauses = new StringJoiner(" and ", " where ", "").setEmptyValue("");
        private final List<Object> values = new ArrayList<>();

        public Filter where(String predicate, Object... params) {
            clauses.add(predicate);
            Collections.addAll(values,params);
            return this;
        }

        public Filter equal(String column, String value) {
            if (value != null && !value.isBlank()) where(column+"=?", value);
            return this;
        }

        public Filter search(String text, String... columns) {
            if (text != null && !text.isBlank()) {
                String clause = Arrays.stream(columns).map(c -> c+" like ?").collect(Collectors.joining(" or ","(",")"));
                where(clause,Collections.nCopies(columns.length,"%"+clean(text,100)+"%").toArray());
            }
            return this;
        }
    }

    public void scan(String fields, String from, Filter filter, String order,
                     java.util.function.Consumer<Map<String,Object>> consumer) {
        String sql="select "+fields+" from "+from+filter.clauses+" order by "+order;
        jdbc.query(connection -> {
            var stmt=connection.prepareStatement(sql,ResultSet.TYPE_FORWARD_ONLY,ResultSet.CONCUR_READ_ONLY);
            // MySQL Connector/J 逐行读取，批量导出不将整个结果集加载到内存。
            stmt.setFetchSize(Integer.MIN_VALUE);
            for (int i=0; i<filter.values.size(); i++) stmt.setObject(i+1,filter.values.get(i));
            return stmt;
        },(org.springframework.jdbc.core.RowCallbackHandler)rs -> consumer.accept(row(rs,0)));
    }

    public AjaxResult page(String fields, String from, Filter filter, String order, int page, int size) {
        size = Math.min(Math.max(size,1),100);
        String query = " from " + from + filter.clauses;
        long total = count("select count(*)"+query,filter.values.toArray());
        String limit = " limit " + size + " offset " + (long)Math.max(page-1,0)*size;
        var rows = list("select "+fields+query+" order by "+order+limit,filter.values.toArray());
        return AjaxResult.success().put("rows",rows).put("total",total);
    }
}
