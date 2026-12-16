package com.jiance.business.order;

import com.jiance.common.exception.ServiceException;
import com.jiance.common.utils.SecurityUtils;
import java.util.ArrayList;

/** 课程、商品和到访权限独立，可叠加。只拼接固定 SQL 常量。 */
public record TradeScope(boolean courses, boolean products, boolean visits) {
    public static TradeScope current() {
        return new TradeScope(SecurityUtils.hasPermi("business:scope:course"),
            SecurityUtils.hasPermi("business:scope:product"), SecurityUtils.hasPermi("business:scope:visit"));
    }

    public void require(Object type) {
        if (!(courses && "course".equals(type) || products && "product".equals(type) || visits && "visit".equals(type)))
            throw new ServiceException("没有该业务的操作权限",403);
    }

    public String orders(String prefix) {
        return condition(prefix + "biz_type",false);
    }

    public String inquiries(String prefix) {
        return condition(prefix + "kind",true);
    }

    private String condition(String column, boolean inquiry) {
        var values = new ArrayList<String>();
        if (courses) values.add("'course'");
        if (products) values.add("'product'");
        if (inquiry && visits) values.add("'visit'");
        return values.isEmpty() ? "1=0" : column + " in (" + String.join(",",values) + ")";
    }

    public String events() {
        return "(subject='member' or (subject='order' and exists (select 1 from trade_order o where o.id=trade_event.target_id and "
            + orders("o.") + ")) or (subject='inquiry' and exists (select 1 from trade_inquiry i where i.id=trade_event.target_id and "
            + inquiries("i.") + ")))";
    }
}
