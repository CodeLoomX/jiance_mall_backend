package com.jiance.business.customer;

import com.jiance.business.order.TradeData;
import com.jiance.business.order.PaymentMode;
import com.jiance.common.exception.ServiceException;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import java.util.*;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

@Service
public class MemberSessions {
    public static final String HEADER = "X-Mp-Token";
    private static final String KEY = "jiance:mp:session:";
    private static final DefaultRedisScript<Long> VERIFY_PHONE = new DefaultRedisScript<>("""
        if redis.call('get', KEYS[1]) == ARGV[1] then
            return redis.call('del', KEYS[1])
        end
        return 0
        """, Long.class);
    private static final String ACTIVE = "jiance:mp:active:";
    private final StringRedisTemplate redis;
    private final TradeData db;
    private final boolean local;

    public MemberSessions(StringRedisTemplate redis, TradeData db, PaymentMode payment) {
        this.local=payment.local();
        this.redis=redis;
        this.db=db;
    }

    public record Session(long id, int version) {}

    public String issue(long id, int version) {
        String token = UUID.randomUUID().toString().replace("-","")+UUID.randomUUID().toString().replace("-","");
        redis.opsForValue().set(KEY+token,id+":"+version,Duration.ofDays(7));
        touch(id,token);
        return token;
    }

    private void touch(long id, String token) {
        String key = ACTIVE+id;
        redis.opsForZSet().add(key,token,System.currentTimeMillis());
        redis.opsForZSet().removeRangeByScore(key,0,System.currentTimeMillis()-180000);
        redis.expire(key,Duration.ofMinutes(3));
    }

    public boolean online(long id) {
        return redis.opsForZSet().count(ACTIVE+id,System.currentTimeMillis()-180000,Double.POSITIVE_INFINITY)>0;
    }

    public void revoke(long id) {
        var tokens=redis.opsForZSet().range(ACTIVE+id,0,-1);
        if (tokens!=null && !tokens.isEmpty()) redis.delete(tokens.stream().map(t -> KEY+t).toList());
        redis.delete(ACTIVE+id);
    }

    public void logout(long id, String token) {
        redis.delete(KEY+token);
        redis.opsForZSet().remove(ACTIVE+id,token);
    }

    public Session current(HttpServletRequest request) {
        String token=request.getHeader(HEADER);
        if (token==null || !token.matches("[a-f0-9]{64}")) return null;
        String value=redis.opsForValue().get(KEY+token);
        if (value==null) return null;
        String[] pair=value.split(":");
        Session session=new Session(Long.parseLong(pair[0]),Integer.parseInt(pair[1]));
        if (db.count("""
                select count(*) from trade_member where id=? and customer_source='wechat' and status='1' and del_flag='0'
                and session_version=? and (? or appid<>'local-demo')
                """,session.id(),session.version(),local)!=1) {
            logout(session.id(),token);
            return null;
        }
        touch(session.id(),token);
        return session;
    }

    public void heartbeat(Session session) {
        db.update("""
            update trade_member set last_active_time=now() where id=? and session_version=?
            and (last_active_time is null or last_active_time<date_sub(now(),interval 1 minute))
            """,session.id(),session.version());
    }

    public String phoneTicket(Session user, String phone) {
        String ticket=UUID.randomUUID().toString();
        redis.opsForValue().set("jiance:mp:phone:"+user.id()+":"+ticket,phone,Duration.ofMinutes(5));
        return ticket;
    }

    public void verifyPhone(Session user,String ticket,String phone) {
        String key="jiance:mp:phone:"+user.id()+":"+ticket;
        if (ticket.length()!=36 || !Long.valueOf(1L).equals(redis.execute(VERIFY_PHONE,List.of(key),phone)))
            throw new ServiceException("手机号授权已失效，请重新授权或手动填写",400);
    }

    public void limit(String group, String address, int limit) {
        String key="jiance:mp:limit:"+group+":"+address;
        Long n=redis.opsForValue().increment(key);
        if (n!=null && n==1) redis.expire(key,Duration.ofMinutes(1));
        if (n!=null && n>limit) throw new ServiceException("操作频繁，请稍后重试",429);
    }
}
