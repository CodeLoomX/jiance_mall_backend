package com.jiance.business.order;

import static com.jiance.common.core.domain.AjaxResult.success;
import com.jiance.business.customer.MemberSessions.Session;
import com.jiance.common.core.domain.AjaxResult;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/miniapp")
public class OrderController {
    private final CheckoutService checkout;
    private final OrderService orders;

    private final ScheduleMessenger messenger;
    public OrderController(CheckoutService checkout, OrderService orders, ScheduleMessenger messenger) {
        this.messenger=messenger;
        this.checkout=checkout;
        this.orders=orders;
    }

    @PostMapping("/order/preview")
    public AjaxResult preview(@RequestBody CheckoutService.Checkout request) {
        return success(checkout.preview(request));
    }

    @PostMapping("/order/create")
    public AjaxResult create(@RequestAttribute Session mp,@RequestBody CheckoutService.Checkout request) {
        return success(checkout.create(mp,request));
    }

    @GetMapping("/member/order-request")
    public AjaxResult lookup(@RequestAttribute Session mp,@RequestParam String key) {
        return success(orders.lookup(mp.id(),key));
    }

    @GetMapping("/member/orders")
    public AjaxResult mine(@RequestAttribute Session mp) {
        return success(orders.mine(mp.id()));
    }

    @GetMapping("/member/course-purchases")
    public AjaxResult purchases(@RequestAttribute Session mp,@RequestParam long courseId) {
        return success(orders.purchases(mp.id(),courseId));
    }

    @GetMapping({"/order/{no}","/order/{no}/pay-status"})
    public AjaxResult order(@RequestAttribute Session mp,@PathVariable String no) {
        var row=orders.mine(mp.id(),no);
        if (messenger.enabled()) row.put("reminderTemplate",messenger.template());
        return success(row);
    }

    @PostMapping("/order/{no}/refund")
    public AjaxResult refund(@RequestAttribute Session mp,@PathVariable String no) {
        orders.requestRefund(mp.id(),no);
        return success();
    }
}
