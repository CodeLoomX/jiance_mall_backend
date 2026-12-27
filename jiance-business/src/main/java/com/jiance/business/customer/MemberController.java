package com.jiance.business.customer;

import static com.jiance.common.core.domain.AjaxResult.success;
import com.jiance.business.customer.MemberSessions.Session;
import com.jiance.business.order.TradeData;
import com.jiance.business.order.PaymentMode;
import com.jiance.business.wechat.WeChatIdentity;
import com.jiance.common.core.domain.AjaxResult;
import com.jiance.common.exception.ServiceException;
import com.jiance.business.storage.ImageStorage;
import jakarta.servlet.http.HttpServletRequest;
import java.util.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/miniapp")
public class MemberController {
    public record Login(String code,String localKey) {}
    private final MemberService service;
    private final CustomerRecords records;
    private final MemberSessions sessions;
    private final WeChatIdentity wechat;
    private final TradeData db;
    private final boolean local;
    private final PaymentMode payment;
    private final ImageStorage images;

    public MemberController(MemberService service, MemberSessions sessions, WeChatIdentity wechat, TradeData db,
                            CustomerRecords records, ImageStorage images, PaymentMode payment) {
        this.payment=payment;
        this.images=images;
        this.service=service;
        this.records=records;
        this.sessions=sessions;
        this.wechat=wechat;
        this.db=db;
        this.local=payment.local() && !wechat.configured();
    }

    private boolean localLogin(HttpServletRequest req) {
        return local && Set.of("127.0.0.1","0:0:0:0:0:0:0:1","::1").contains(req.getRemoteAddr())
            && req.getHeader("X-Forwarded-For")==null && req.getHeader("Forwarded")==null;
    }

    @GetMapping("/auth/options")
    public AjaxResult options(HttpServletRequest req) {
        return success(Map.of("wechat",wechat.configured(),"local",localLogin(req),"mockPayment",payment.available()));
    }

    @PostMapping("/auth/wx-login")
    public AjaxResult login(@RequestBody Login body,HttpServletRequest req) {
        sessions.limit("login",req.getRemoteAddr(),30);
        if (localLogin(req)) {
            String key=body.localKey();
            if (key==null || key.isBlank()) key=UUID.randomUUID().toString().replace("-","");
            if (!key.matches("[a-f0-9]{32}")) throw new ServiceException("请重新登录",400);
            var data=new HashMap<>(service.login(new WeChatIdentity.Identity("local-demo",key,null),req.getRemoteAddr()));
            data.put("localKey",key);
            return success(data);
        }
        return success(service.login(wechat.exchange(body.code()),req.getRemoteAddr()));
    }

    @PostMapping("/auth/logout")
    public AjaxResult logout(@RequestAttribute Session mp,HttpServletRequest req) {
        sessions.logout(mp.id(),req.getHeader(MemberSessions.HEADER));
        db.event("member",mp.id(),mp.id(),"本人","退出","");
        return success();
    }

    @PostMapping("/member/heartbeat")
    public AjaxResult heartbeat(@RequestAttribute Session mp) {
        sessions.heartbeat(mp);
        return success();
    }

    @GetMapping("/member/summary")
    public AjaxResult summary(@RequestAttribute Session mp) {
        return success(records.summary(mp.id()));
    }

    @GetMapping("/member/records")
    public AjaxResult records(@RequestAttribute Session mp, @RequestParam String kind,
                              @RequestParam(defaultValue="all") String group,
                              @RequestParam(defaultValue="1") int pageNum, @RequestParam(defaultValue="10") int pageSize) {
        return records.mine(mp.id(),kind,group,pageNum,pageSize);
    }

    @GetMapping("/member/profile")
    public AjaxResult profile(@RequestAttribute Session mp) {
        return success(service.profile(mp,false));
    }

    @PutMapping("/member/profile")
    public AjaxResult save(@RequestAttribute Session mp,@RequestBody MemberService.Profile body) {
        return success(service.save(mp,body));
    }

    @PostMapping("/member/phone")
    public AjaxResult phone(@RequestAttribute Session mp,@RequestBody Login body) {
        sessions.limit("phone",String.valueOf(mp.id()),6);
        String phone=wechat.phone(body.code());
        return success(Map.of("phone",phone,"ticket",sessions.phoneTicket(mp,phone)));
    }

    @PostMapping("/member/avatar")
    public AjaxResult avatar(@RequestAttribute Session mp,@RequestParam MultipartFile file) throws java.io.IOException {
        sessions.limit("avatar",String.valueOf(mp.id()),6);
        if (file.isEmpty() || file.getSize()>3*1024*1024) throw new ServiceException("请选择 3 MB 以内的头像",400);
        BufferedImage img;
        try (var source=file.getInputStream(); var stream=ImageIO.createImageInputStream(source)) {
            var readers=ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) throw new ServiceException("请选择图片",400);
            var reader=readers.next();
            try {
                reader.setInput(stream);
                if ((long)reader.getWidth(0)*reader.getHeight(0)>12000000) throw new ServiceException("图片尺寸过大",400);
                img=reader.read(0);
            } finally {
                reader.dispose();
            }
        }
        if (img==null) throw new ServiceException("请选择有效头像",400);
        BufferedImage small=new BufferedImage(256,256,BufferedImage.TYPE_INT_ARGB);
        var g=small.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        int edge=Math.min(img.getWidth(),img.getHeight()),x=(img.getWidth()-edge)/2,y=(img.getHeight()-edge)/2;
        g.drawImage(img,0,0,256,256,x,y,x+edge,y+edge,null);
        g.dispose();
        return success(Map.of("url",images.memberAvatar(small)));
    }
}
