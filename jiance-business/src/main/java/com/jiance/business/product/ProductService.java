package com.jiance.business.product;

import static com.jiance.business.order.TradeData.*;
import com.alibaba.fastjson2.JSON;
import com.jiance.business.content.service.ContentCacheService;
import com.jiance.business.order.TradeData;
import com.jiance.common.core.domain.AjaxResult;
import com.jiance.common.exception.ServiceException;
import com.jiance.business.contact.ContactBook;
import java.util.*;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {
    public record Spec(String name,String value) {}
    public record Product(Long id,Integer version,String name,String category,String intro,String content,
        String homeTag,String tags,String subLabel,String iconUrl,String iconType,String priceLabel,
        @com.fasterxml.jackson.databind.annotation.JsonDeserialize(using=com.jiance.business.course.dto.StrictInteger.class)
        Integer priceFen,String unit,String deliveryDesc,boolean onlinePayEnabled,Long contactId,
        List<Spec> specs,Integer shortcut,
        int isHomeRecommend,int sortOrder,String changeReason) {}
    public record Publish(int version,String status) {}
    private final ContactBook contacts;
    private final TradeData db;
    private final ContentCacheService cache;
    private static final String PUBLIC = """
        id,name,category,intro,home_tag,sub_label,icon_url,icon_type,price_label,price_fen,unit,
        delivery_desc,online_pay_enabled,tags,shortcut,specs,sale_version,is_home_recommend
        """;

    public ProductService(TradeData db,ContentCacheService cache,ContactBook contacts) {
        this.contacts=contacts;
        this.db=db;
        this.cache=cache;
    }

    private Map<String,Object> decode(Map<String,Object> row) {
        row.put("specs",JSON.parseArray((String)row.get("specs"),Spec.class));
        row.put("onlinePayEnabled",enabled(row));
        return row;
    }

    public List<Map<String,Object>> catalog() {
        var rows=db.list("select "+PUBLIC+" from biz_product where del_flag='0' and status='1' order by sort_order,id desc");
        rows.forEach(this::decode);
        return rows;
    }

    public Map<String,Object> detail(long id,boolean admin,boolean lock) {
        String fields=admin?"*":PUBLIC+",content,contact_id";
        var row=db.one("select "+fields+" from biz_product where del_flag='0' and id=?"+
            (admin?"":" and status='1'")+(lock?" for update":""),id);
        if (row==null) throw new ServiceException("商品已下架或不存在",404);
        if (!admin) {
            var advisor = contacts.advisor((Long) row.remove("contactId"));
            if (advisor != null) {
                row.put("advisorName",advisor.advisorName());
                row.put("advisorPhone",advisor.advisorPhone());
                row.put("advisorWechat",advisor.advisorWechat());
                row.put("qrcodeUrl",advisor.qrcodeUrl());
            }
        }
        return decode(row);
    }

    public AjaxResult list(Map<String,String> q,int page,int size) {
        var f=new Filter().where("del_flag='0'").search(q.get("keyword"),"id","name","tags","category")
            .equal("status",q.get("status")).equal("online_pay_enabled",q.get("pay"))
            .equal("category",q.get("category")).equal("is_home_recommend",q.get("recommended"));
        var pageResult=db.page("""
            id,name,category,price_fen,price_label,unit,icon_url,online_pay_enabled,is_home_recommend,
            status,sort_order,version,update_time
            ""","biz_product",f,"sort_order,id desc",page,size);
        pageResult.put("categories",db.list("select distinct category from biz_product where del_flag='0' order by category")
            .stream().map(r -> r.get("category")).toList());
        return pageResult;
    }

    private static void validatePrice(Integer price, String unit, String delivery) {
        if (price==null || price<=0 || unit.isBlank() || delivery.isBlank())
            throw new ServiceException("开启支付请填写收款金额、计价单位和交付说明",400);
    }

    private static void checkVersion(Map<String,Object> row,Integer version) {
        if (version==null || version!=number(row,"version")) throw new ServiceException("商品已更新，请刷新后重试",409);
    }

    @Transactional
    public void save(Product item,String operator) {
        String name=required(item.name(),100,"商品名称"), category=required(item.category(),40,"分类");
        String unit=clean(item.unit(),30), delivery=clean(item.deliveryDesc(),500), price=clean(item.priceLabel(),60);
        if (item.shortcut()!=null && !Set.of(1,2).contains(item.shortcut())) throw new ServiceException("快捷位无效");
        if (item.priceFen()!=null && item.priceFen()<0) throw new ServiceException("金额不能为负数");
        if (item.onlinePayEnabled()) validatePrice(item.priceFen(),unit,delivery);
        List<Spec> specs=item.specs()==null?List.of():item.specs().stream()
            .map(s -> new Spec(clean(s.name(),40),required(s.value(),200,"参数值"))).toList();
        if (specs.size()>40) throw new ServiceException("最多 40 行参数");
        var values=new ArrayList<>(Arrays.asList(name,category,clean(item.intro(),800),clean(item.content(),10000),
            clean(item.homeTag(),60),clean(item.tags(),250),clean(item.subLabel(),100),clean(item.iconUrl(),500),
            clean(item.iconType(),30),price,item.priceFen(),unit,delivery,item.onlinePayEnabled(),item.contactId(),
            JSON.toJSONString(specs),item.shortcut(),
            item.isHomeRecommend()==1?1:0,item.sortOrder(),operator));
        String fields="""
            name=?,category=?,intro=?,content=?,home_tag=?,tags=?,sub_label=?,icon_url=?,icon_type=?,
            price_label=?,price_fen=?,unit=?,delivery_desc=?,online_pay_enabled=?,contact_id=?,
            advisor_name='',advisor_phone='',advisor_wechat='',qrcode_url='',specs=?,shortcut=?,is_home_recommend=?,sort_order=?,update_by=?
            """;
        try {
            if (item.id()==null) {
                contacts.check(item.contactId(),false);
                values.add(operator);
                db.update("insert into biz_product set "+fields+",create_by=?",values.toArray());
                db.event("product",db.count("select last_insert_id()"),null,operator,"新增商品",name);
            } else {
                var row=detail(item.id(),true,true);
                checkVersion(row,item.version());
                boolean terms=!Objects.equals(item.priceFen(),row.get("priceFen")) || !price.equals(row.get("priceLabel"))
                    || !unit.equals(row.get("unit")) || !specs.equals(row.get("specs"));
                if ("1".equals(row.get("status")) && terms) throw new ServiceException("请先下架商品再调整价格或配置");
                if ("1".equals(row.get("status"))) contacts.checkForSale(item.contactId(),item.onlinePayEnabled());
                else contacts.check(item.contactId(),false);
                boolean changed=terms || !name.equals(row.get("name")) || enabled(row)!=item.onlinePayEnabled() || !delivery.equals(row.get("deliveryDesc"));
                values.add(changed?1:0);
                values.add(item.id());
                db.update("update biz_product set "+fields+",version=version+1,sale_version=sale_version+? where id=?",values.toArray());
                db.event("product",item.id(),null,operator,"修改商品",name);
                if (enabled(row)!=item.onlinePayEnabled())
                    db.event("product",item.id(),null,operator,item.onlinePayEnabled()?"开启在线支付":"关闭在线支付",clean(item.changeReason(),300));
                if (terms) db.event("product",item.id(),null,operator,"调整价格或配置",
                    Objects.toString(row.get("priceFen"),"—")+" → "+Objects.toString(item.priceFen(),"—")+" 分 · "+price);
            }
        } catch (DuplicateKeyException ex) {
            throw new ServiceException("快捷位已被其他商品使用");
        }
        cache.evictHomeInit();
    }

    @Transactional
    public void publish(long id,Publish body,String actor) {
        var row=detail(id,true,true);
        checkVersion(row,body.version());
        if (!"1".equals(body.status()) && !"0".equals(body.status())) throw new ServiceException("请选择发布状态");
        if ("1".equals(body.status()) && enabled(row))
            validatePrice((Integer)row.get("priceFen"),(String)row.get("unit"),(String)row.get("deliveryDesc"));
        if ("1".equals(body.status()))
            contacts.checkForSale((Long) row.get("contactId"),enabled(row));
        db.update("update biz_product set status=?,version=version+1,sale_version=sale_version+1,update_by=? where id=?",body.status(),actor,id);
        db.event("product",id,null,actor,"1".equals(body.status())?"上架":"下架","");
        cache.evictHomeInit();
    }

    @Transactional
    public void remove(long id,String actor) {
        var row=detail(id,true,true);
        if ("1".equals(row.get("status"))) throw new ServiceException("请先下架商品");
        if (db.count("select count(*) from trade_order where product_id=?",id)>0)
            throw new ServiceException("商品已有历史订单，请保留下架记录");
        db.update("update biz_product set del_flag='2',shortcut=null,update_by=? where id=?",actor,id);
        db.event("product",id,null,actor,"删除商品",row.get("name").toString());
        cache.evictHomeInit();
    }
}
