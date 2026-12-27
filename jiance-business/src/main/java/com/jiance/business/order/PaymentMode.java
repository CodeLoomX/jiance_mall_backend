package com.jiance.business.order;

import com.jiance.common.exception.ServiceException;
import java.util.Arrays;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

@Component
public final class PaymentMode {
    private final boolean local;
    private final boolean mock;

    public PaymentMode(Environment environment, @Value("${jiance.payment.mock-enabled:#{null}}") Boolean enabled) {
        var profiles = Set.copyOf(Arrays.asList(environment.getActiveProfiles()));
        local = profiles.equals(Set.of("local")) || profiles.equals(Set.of("druid", "local"));
        // 本机联调沿用默认开启的约定。独立体验服须显式开启，且不允许本机登录。
        boolean trial = profiles.equals(Set.of("druid", "trial"));
        mock = local ? !Boolean.FALSE.equals(enabled) : trial && Boolean.TRUE.equals(enabled);
    }

    public boolean local() {
        return local;
    }

    public boolean available() {
        return mock;
    }

    public void requireCheckout() {
        if (!mock) throw new ServiceException("当前请联系顾问办理",410);
    }
}
