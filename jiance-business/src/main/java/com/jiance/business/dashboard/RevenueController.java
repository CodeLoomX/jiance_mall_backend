package com.jiance.business.dashboard;

import com.jiance.business.order.PaymentMode;
import com.jiance.business.order.TradeData;
import com.jiance.business.order.TradeScope;
import com.jiance.common.core.domain.AjaxResult;
import com.jiance.common.exception.ServiceException;
import com.jiance.common.utils.SecurityUtils;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 按实际收款日、退款日分别入账。按天聚合，保留跨月、跨年退款。 */
@RestController
public class RevenueController {
    private final TradeData db;
    private final PaymentMode payment;

    public RevenueController(TradeData db, PaymentMode payment) {
        this.db = db;
        this.payment = payment;
    }

    @GetMapping("/admin/dashboard/revenue")
    @PreAuthorize("@ss.hasPermi('dashboard:view')")
    @Transactional(readOnly = true)
    public AjaxResult revenue(@RequestParam(required = false) Integer year) {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Shanghai"));
        int selected = year == null ? today.getYear() : year;
        if (selected < 1900 || selected > today.getYear()) throw new ServiceException("请选择有效的统计年份", 400);
        LocalDate from = LocalDate.of(selected, 1, 1);
        LocalDate until = selected == today.getYear() ? today.plusDays(1) : from.plusYears(1);
        var scope = TradeScope.current();
        boolean canSimulate = payment.rehearsal() && SecurityUtils.hasPermi("business:order:list")
            && (scope.courses() || scope.products());
        String allowed = "del_flag='0' and paid_fen>0 and " + scope.orders("")
            + (canSimulate ? "" : " and pay_method<>'mock'");
        // 全额退款后仍保留原单 paid_fen，不能用当前 paid 状态反推往期收款。
        var cash = db.list("""
            select date(pay_time) day_key, biz_type, if(pay_method='mock',1,0) simulated,
                   sum(paid_fen) receipts, count(*) orders, 0 refunds
            from trade_order where %s and pay_status in ('paid','refunding','refunded')
              and pay_time>=? and pay_time<? group by day_key,biz_type,simulated
            union all
            select date(refund_time) day_key, biz_type, if(pay_method='mock',1,0) simulated,
                   0 receipts, 0 orders, sum(paid_fen) refunds
            from trade_order where %s and pay_status='refunded'
              and refund_time>=? and refund_time<? group by day_key,biz_type,simulated
            """.formatted(allowed, allowed), from, until, from, until);
        var customers = db.list("""
            select date(create_time) day_key, count(*) additions,
                   count(case when customer_source='wechat' then 1 end) wechat
            from trade_member where del_flag='0' and create_time>=? and create_time<?
            group by day_key
            """, from, until);
        return AjaxResult.success(Map.of("today", today.toString(), "year", selected,
            "cash", cash, "customers", customers, "canSimulate", canSimulate));
    }
}
