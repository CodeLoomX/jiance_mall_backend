package com.jiance.business.order;

import com.jiance.common.exception.ServiceException;
import java.util.Arrays;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@Component
public final class PaymentMode {
    private final boolean local;
    private final boolean mock;
    private final boolean trial;

    public PaymentMode(Environment environment, @Value("${jiance.payment.mock-enabled:#{null}}") Boolean enabled) {
        var profiles = Set.copyOf(Arrays.asList(environment.getActiveProfiles()));
        local = profiles.equals(Set.of("local")) || profiles.equals(Set.of("druid", "local"));
        // 本机联调沿用默认开启的约定。独立体验服须显式开启，且不允许本机登录。
        trial = profiles.equals(Set.of("druid", "trial"));
        mock = local ? !Boolean.FALSE.equals(enabled) : trial && Boolean.TRUE.equals(enabled);
    }

    @Autowired
    void verifyStore(JdbcTemplate jdbc, @Value("${spring.data.redis.database:0}") int redis) {
        checkStore(jdbc.queryForObject("select database()", String.class),redis);
    }

    void checkStore(String schema, int redis) {
        boolean reserved = schema != null && schema.toLowerCase(java.util.Locale.ROOT).endsWith("_rehearsal");
        boolean valid = rehearsal() ? reserved && redis == (local ? 13 : 14) : !reserved && redis != 13 && redis != 14;
        if (!valid) throw new IllegalStateException("演练环境须连接独立的 _rehearsal 数据库及 Redis 13（local）或 14（trial），正式环境不能使用这些库");
    }

    public boolean rehearsal() { return local || trial; }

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
