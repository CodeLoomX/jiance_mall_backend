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

    public PaymentMode(Environment environment, @Value("${jiance.payment.mock-enabled:true}") boolean enabled) {
        var profiles=Arrays.asList(environment.getActiveProfiles());
        local=profiles.contains("local") && Set.of("local","druid").containsAll(profiles);
        mock=local && enabled;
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
