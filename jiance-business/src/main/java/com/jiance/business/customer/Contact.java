package com.jiance.business.customer;

import static com.jiance.business.order.TradeData.clean;
import com.jiance.common.exception.ServiceException;

public record Contact(String name, String phone) {
    public Contact {
        name = clean(name, 50);
        phone = clean(phone, 24).replaceAll("[ -]", "");
        if (!name.isEmpty() && (!name.matches("[\\p{L}][\\p{L} .·•'’-]{0,49}") ||
                name.matches("微信用户|未填写|未知|游客|暂无")))
            throw new ServiceException("请填写真实姓名", 400);
        if (!phone.isEmpty() && !phone.matches("1[3-9][0-9]{9}"))
            throw new ServiceException("请填写正确的 11 位手机号", 400);
    }

    public void requireBoth() {
        if (name.isBlank() || phone.isBlank()) throw new ServiceException("请补充姓名和联系电话", 422);
    }
}
