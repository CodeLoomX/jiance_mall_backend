package com.jiance.business.order;

/** 看板、列表和导出共用最新一次跟进的到期条件。 */
public final class TradeTasks {
    private TradeTasks() {}

    private static final String OPEN_ORDER =
        "t.pay_status in ('paid','unrecorded') and t.order_status in ('pending_schedule','pending_confirm','scheduled','pending_delivery')";
    // 线下登记和历史补录已有经办人。只有明确安排了回访时才提醒这两类单据。
    public static final String FIRST_CONTACT =
        "("+OPEN_ORDER+" and t.pay_method<>'offline' and t.historical=0 and e.id is null)";
    public static final String ORDER_DUE = "("+OPEN_ORDER+" and e.next_time<=now())";
    public static final String ORDER_CONTACT = "("+FIRST_CONTACT+" or "+ORDER_DUE+")";
    public static final String INQUIRY_DUE = "(t.status='callback' and e.next_time<=now())";
    public static final String ORDER_TODO =
        "(t.pay_status='refunding' or (t.pay_status in ('paid','unrecorded') and t.order_status in ('pending_schedule','pending_confirm','pending_delivery')) or "
        +ORDER_CONTACT+")";
    public static final String INQUIRY_TODO = "(t.status='pending' or "+INQUIRY_DUE+
        " or (t.kind='visit' and t.status='confirmed' and t.reception_time<date_add(curdate(),interval 1 day)))";

    public static String followJoin(String kind) {
        String subject = "order".equals(kind) ? "order" : "inquiry";
        String actions = "order".equals(kind) ? "action='联系跟进'"
            : "action in ('联系跟进','确认接待','调整接待','登记到访','取消预约')";
        return " t left join trade_event e on e.id=(select max(id) from trade_event where subject='"
            + subject + "' and target_id=t.id and "+actions+") ";
    }
}
