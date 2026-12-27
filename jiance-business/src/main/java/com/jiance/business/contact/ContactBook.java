package com.jiance.business.contact;

import com.jiance.business.order.TradeData;
import com.jiance.business.order.PaymentMode;
import com.jiance.common.exception.ServiceException;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.jiance.business.order.TradeData.*;

/** 公司选择默认客服。课程和商品只保存专属顾问的引用。 */
@Service
public class ContactBook {
    public record Entry(Long id, Integer version, String name, String phone, String wechat, String qrcodeUrl) {}
    public record Advisor(String advisorName, String advisorPhone, String advisorWechat, String qrcodeUrl) {}
    private final TradeData db;
    private final PaymentMode payment;

    public ContactBook(TradeData db, PaymentMode payment) {
        this.db = db;
        this.payment = payment;
    }

    public static String dialNumber(String phone) {
        String digits = phone.replaceAll("[ ()（）-]", "");
        if (!phone.isEmpty() && (!phone.matches("[0-9 ()（）-]+")
            || !digits.matches("1[3-9][0-9]{9}|0(?:10|2[0-9])[0-9]{8}|0[3-9][0-9]{2}[0-9]{7,8}|[48]00[0-9]{7}")))
            throw new ServiceException("请填写手机号、含区号的座机或 400/800 服务号", 400);
        return digits;
    }

    public void save(Entry entry, String actor) {
        String name = required(entry.name(), 80, "联系人或客服名称");
        String phone = clean(entry.phone(), 32);
        String wechat = clean(entry.wechat(), 80);
        String qr = clean(entry.qrcodeUrl(), 500);
        dialNumber(phone);
        if (phone.isEmpty() && wechat.isEmpty() && qr.isEmpty())
            throw new ServiceException("请填写电话、微信号或上传二维码", 400);
        if (!qr.isEmpty() && !qr.matches("(?:/profile/(?:eos/)?(?:upload|banner)/|/static/images/|https?://)[^\\s]+"))
            throw new ServiceException("请在图库选择二维码", 400);
        if (entry.id() == null) {
            db.update("insert into biz_contact(name,phone,wechat,qrcode_url,create_by) values(?,?,?,?,?)",
                name,phone,wechat,qr,actor);
        } else if (db.update("""
            update biz_contact set name=?,phone=?,wechat=?,qrcode_url=?,update_by=?,version=version+1
            where id=? and version=?
            """, name,phone,wechat,qr,actor,entry.id(),entry.version()) != 1) {
            throw new ServiceException("联系方式已变更，请刷新后重试", 409);
        }
    }

    public Advisor advisor(Long id) {
        if (id == null) return null;
        var r = db.one("select name,phone,wechat,qrcode_url from biz_contact where id=?",id);
        return r == null ? null : new Advisor((String) r.get("name"),(String) r.get("phone"),
            (String) r.get("wechat"),(String) r.get("qrcodeUrl"));
    }

    public void fillCompany(Map<String,Object> content) {
        if (!(content.get("contactId") instanceof Number id)) return;
        var contact = advisor(id.longValue());
        if (contact == null) return;
        content.put("advisorName",contact.advisorName());
        content.put("hotline",contact.advisorPhone());
        content.put("dialNumber",contact.advisorPhone().replaceAll("[^0-9]", ""));
        content.put("wechat",contact.advisorWechat());
        content.put("qrcodeUrl",contact.qrcodeUrl());
    }

    // 支付未开放时，前台统一显示「联系顾问」，即使单个项目已开启支付。
    public void checkForSale(Long id, boolean onlinePayEnabled) {
        check(id, !onlinePayEnabled || !payment.available());
    }

    // 保存引用时加共享锁，和删除互斥，避免检查通过后留下失效引用。
    public void check(Long id, boolean required) {
        if (id != null) {
            if (db.one("select id from biz_contact where id=? for share",id) == null)
                throw new ServiceException("联系方式已删除，请重新选择",409);
        } else if (required && db.one("""
            select c.id from cms_intro_config i join biz_contact c on c.id=i.content_json->>'$.contactId'
            where i.config_key='company_profile' and i.del_flag='0'
            """) == null) {
            throw new ServiceException("请指定顾问或先在公司介绍中选择默认客服",400);
        }
    }

    @Transactional
    public void remove(long id) {
        if (db.one("select id from biz_contact where id=? for update",id) == null)
            throw new ServiceException("联系方式不存在",404);
        if (db.one("""
            select 1 where exists(select 1 from cms_intro_config where config_key='company_profile'
              and del_flag='0' and content_json->>'$.contactId'=?)
              or exists(select 1 from biz_course where del_flag='0' and contact_id=?)
              or exists(select 1 from biz_product where del_flag='0' and contact_id=?)
            """,id,id,id) != null)
            throw new ServiceException("请先到公司介绍、课程或商品中更换已引用的联系方式",409);
        db.update("delete from biz_contact where id=?",id);
    }
}
