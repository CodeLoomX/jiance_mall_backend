package com.jiance.business.customer;

import static com.jiance.business.order.TradeData.*;
import com.jiance.business.customer.MemberSessions.Session;
import com.jiance.business.order.TradeData;
import com.jiance.business.storage.ImageStorage;
import com.jiance.business.wechat.WeChatIdentity.Identity;
import com.jiance.common.exception.ServiceException;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MemberService {
    public record Profile(Integer profileVersion, String nickname, String realName, String phone, String gender, String company, String avatarUrl, String phoneTicket) {}
    private static final String FIELDS = "id,nickname,real_name,phone,gender,company,avatar_url,profile_version,phone_source,create_time,last_login_time";
    private final TradeData db;
    private final MemberSessions sessions;

    public MemberService(TradeData db, MemberSessions sessions) {
        this.db=db;
        this.sessions=sessions;
    }

    @Transactional
    public Map<String,Object> login(Identity user) {
        db.update("""
            insert into trade_member(appid,openid,unionid,last_login_time,last_active_time)
            values(?,?,?,now(),now()) on duplicate key update id=id
            """,user.appid(),user.openid(),user.unionid());
        var member = db.one("select id,status,del_flag,session_version from trade_member where appid=? and openid=? for update",
            user.appid(),user.openid());
        long id=number(member,"id");
        if (!"1".equals(member.get("status")) || !"0".equals(member.get("delFlag")))
            throw new ServiceException("账号已停用，请联系客服",403);
        db.update("update trade_member set unionid=coalesce(?,unionid),last_login_time=now(),last_active_time=now() where id=?",user.unionid(),id);
        var session=new Session(id,(int)number(member,"sessionVersion"));
        db.event("member",id,id,"本人","登录","");
        return Map.of("profile",profile(session,false),"token",sessions.issue(id,session.version()),"expiresIn",604800);
    }

    public Map<String,Object> profile(Session session, boolean lock) {
        var row=db.one("select "+FIELDS+" from trade_member where id=? and customer_source='wechat' and status='1' and del_flag='0' and session_version=?"
            +(lock?" for update":""),session.id(),session.version());
        if (row==null) throw new ServiceException("请重新登录",401);
        return row;
    }

    @Transactional
    public Map<String,Object> save(Session session,Profile change) {
        var old=profile(session,true);
        if (change.profileVersion()==null || change.profileVersion()!=number(old,"profileVersion"))
            throw new ServiceException("资料已更新，请重新确认",409);
        Contact contact=new Contact(change.realName(),change.phone());
        boolean verified=change.phoneTicket()!=null && !change.phoneTicket().isBlank();
        String avatar=clean(change.avatarUrl(),500);
        if (!avatar.isEmpty() && !ImageStorage.isMemberAvatar(avatar))
            throw new ServiceException("请重新选择头像",400);
        String gender=clean(change.gender(),10);
        if (!List.of("","男","女","未设置").contains(gender)) throw new ServiceException("请选择性别",400);
        String nickname=clean(change.nickname(),60);
        if (verified) sessions.verifyPhone(session,change.phoneTicket(),contact.phone());
        db.update("""
            update trade_member set real_name=?,nickname=?,gender=?,company=?,avatar_url=?,
              phone_source=if(?,'wechat',if(phone<=>?,phone_source,if(?='','', 'manual'))),
              phone_verified_at=if(?,now(),if(phone<=>?,phone_verified_at,null)),phone=?,profile_version=profile_version+1,update_time=now()
            where id=?
            """,contact.name(),nickname,gender,change.company()==null?old.get("company"):clean(change.company(),120),avatar,verified,contact.phone(),contact.phone(),verified,contact.phone(),contact.phone(),session.id());
        db.event("member",session.id(),session.id(),"本人","更新资料","");
        return profile(session,false);
    }
}
