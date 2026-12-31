package com.jiance.business.wechat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jiance.common.exception.ServiceException;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class WeChatIdentity {
    public record Identity(String appid, String openid, String unionid) {}

    private final String appid;
    private final String secret;
    private final ObjectMapper json;
    private final HttpClient http;
    private static final Duration TIMEOUT = Duration.ofSeconds(8);

    @Autowired
    public WeChatIdentity(@Value("${JIANCE_WX_APPID:}") String appid,
                          @Value("${JIANCE_WX_SECRET:}") String secret, ObjectMapper json) {
        this(appid, secret, json, HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NEVER).build());
    }

    WeChatIdentity(String appid, String secret, ObjectMapper json, HttpClient http) {
        this.appid = appid;
        this.secret = secret;
        this.json = json;
        this.http = http;
    }

    public boolean configured() {
        return !appid.isBlank() && !secret.isBlank();
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private String accessToken;
    private long refreshAt;

    private JsonNode post(String url, Object body, Duration timeout) throws IOException, InterruptedException {
        var request=HttpRequest.newBuilder(URI.create(url)).header("Content-Type","application/json")
            .timeout(timeout).POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body))).build();
        return send(request);
    }

    private JsonNode send(HttpRequest request) throws IOException, InterruptedException {
        var response=http.send(request,HttpResponse.BodyHandlers.ofString());
        if (response.statusCode()!=200) throw new IOException();
        var data=json.readTree(response.body());
        if (data==null || !data.isObject()) throw new IOException();
        return data;
    }

    private static Duration remaining(long deadline) throws HttpTimeoutException {
        long nanos=deadline-System.nanoTime();
        if (nanos<=0) throw new HttpTimeoutException("微信服务请求超时");
        return Duration.ofNanos(nanos);
    }

    private synchronized String token(long deadline) throws IOException, InterruptedException {
        if (System.currentTimeMillis()>=refreshAt) {
            var data=post("https://api.weixin.qq.com/cgi-bin/stable_token",
                Map.of("grant_type","client_credential","appid",appid,"secret",secret,"force_refresh",false),remaining(deadline));
            String value=data.path("access_token").textValue();
            int expiry=data.path("expires_in").asInt();
            if (data.path("errcode").asInt()!=0 || value==null || value.isBlank() || expiry<=0) throw new IOException();
            accessToken=value;
            refreshAt=System.currentTimeMillis()+Math.max(0,expiry-300)*1000L;
        }
        return accessToken;
    }

    private synchronized void discardToken(String rejected) {
        if (rejected.equals(accessToken)) {
            accessToken=null;
            refreshAt=0;
        }
    }

    /** 管理员主动查询。只缓存调用凭据，不保留客服名单、统计或错误结果。 */
    public Map<String,Integer> customerServiceAccounts() {
        if (!configured()) throw new ServiceException("请先配置微信小程序",503);
        long deadline=System.nanoTime()+TIMEOUT.toNanos();
        try {
            for (int attempt=0; attempt<2; attempt++) {
                String value=token(deadline);
                var url=URI.create("https://api.weixin.qq.com/cgi-bin/customservice/getkflist?access_token="+encode(value));
                var data=send(HttpRequest.newBuilder(url).timeout(remaining(deadline)).GET().build());
                int code=data.has("errcode") ? data.get("errcode").asInt(-1) : 0;
                if (code==0) return accountCounts(data);
                if (code==65400) throw new ServiceException("请在微信公众平台开通或升级客服功能（65400）",503);
                if (code==48001) throw new ServiceException("当前小程序没有查询微信客服的权限",503);
                if (code!=40001 && code!=40014 && code!=42001) break;
                // 仅清除本次被拒的本地凭据，避免并发请求清掉刚更新的凭据。
                discardToken(value);
            }
        } catch (HttpTimeoutException e) {
            throw new ServiceException("查询微信客服超时，请重试",503);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IOException | IllegalArgumentException e) {
            // 微信请求地址和原始响应中可能含凭据或个人信息，不透传给控制器及日志。
            throw new ServiceException("微信客服服务暂不可用，请稍后重试",503);
        }
        throw new ServiceException("微信客服查询失败，请稍后重试",503);
    }

    private static Map<String,Integer> accountCounts(JsonNode data) {
        // 官方文档的返回字段与示例命名不同，优先取全量列表。
        var rows=data.has("kf_list") ? data.get("kf_list") : data.path("kf_online_list");
        if (!rows.isArray()) throw new ServiceException("微信未返回客服列表，请稍后重试",503);
        int bound=0;
        for (var row: rows) {
            var wx=row.path("kf_wx");
            if (!row.isObject() || (row.hasNonNull("kf_wx") && !wx.isTextual()))
                throw new ServiceException("微信返回的客服资料格式异常，请稍后重试",503);
            if (wx.isTextual() && !wx.textValue().isBlank()) bound++;
        }
        return Map.of("total",rows.size(),"bound",bound);
    }

    public String appId() { return appid; }

    public int sendSchedule(Map<String,Object> body) throws IOException, InterruptedException {
        long deadline=System.nanoTime()+TIMEOUT.toNanos();
        for (int attempt=0;attempt<2;attempt++) {
            var access=token(deadline);
            var result=post("https://api.weixin.qq.com/cgi-bin/message/subscribe/send?access_token="+encode(access),
                body,remaining(deadline));
            int code=result.path("errcode").asInt(-1);
            if (code!=40001 && code!=40014 && code!=42001) return code;
            discardToken(access);
        }
        return 40001;
    }

    public String phone(String code) {
        if (!configured() || code==null || code.isBlank() || code.length()>512)
            throw new ServiceException("请重新授权或手动填写手机号",400);
        try {
            var data=post("https://api.weixin.qq.com/wxa/business/getuserphonenumber?access_token="+encode(token(System.nanoTime()+TIMEOUT.toNanos())),
                Map.of("code",code),TIMEOUT);
            var info=data.path("phone_info");
            String phone=info.path("purePhoneNumber").asText("");
            if (data.path("errcode").asInt(-1)==0 && appid.equals(info.path("watermark").path("appid").asText())
                && "86".equals(info.path("countryCode").asText()) && phone.matches("1[3-9][0-9]{9}")) return phone;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (java.io.IOException e) {
            throw new ServiceException("微信服务暂不可用，请手动填写手机号",400);
        }
        throw new ServiceException("请重新授权或手动填写手机号",400);
    }

    public Identity exchange(String code) {
        if (!configured()) throw new ServiceException("微信登录尚未配置", 503);
        if (code == null || code.isBlank() || code.length() > 256) throw new ServiceException("请重新微信登录", 400);
        try {
            URI url = URI.create("https://api.weixin.qq.com/sns/jscode2session?grant_type=authorization_code&appid="
                +encode(appid)+"&secret="+encode(secret)+"&js_code="+encode(code));
            var response = http.send(HttpRequest.newBuilder(url).timeout(Duration.ofSeconds(8)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
            JsonNode data = json.readTree(response.body());
            String openid = data.path("openid").asText("");
            if (response.statusCode()==200 && !openid.isBlank() && data.path("errcode").asInt()==0)
                return new Identity(appid,openid,data.path("unionid").asText(null));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (java.io.IOException e) {
            throw new ServiceException("微信服务暂时不可用，请重试",503);
        }
        throw new ServiceException("微信登录未成功，请重试",400);
    }
}
