package com.jiance.business.wechat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jiance.common.exception.ServiceException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class WeChatIdentity {
    public record Identity(String appid, String openid, String unionid) {}

    private final String appid;
    private final String secret;
    private final ObjectMapper json;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    public WeChatIdentity(@Value("${JIANCE_WX_APPID:}") String appid,
                          @Value("${JIANCE_WX_SECRET:}") String secret, ObjectMapper json) {
        this.appid = appid;
        this.secret = secret;
        this.json = json;
    }

    public boolean configured() {
        return !appid.isBlank() && !secret.isBlank();
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private String accessToken;
    private long refreshAt;

    private JsonNode post(String url, Object body) throws java.io.IOException, InterruptedException {
        var request=HttpRequest.newBuilder(URI.create(url)).header("Content-Type","application/json")
            .timeout(Duration.ofSeconds(8)).POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body))).build();
        var response=http.send(request,HttpResponse.BodyHandlers.ofString());
        if (response.statusCode()!=200) throw new java.io.IOException();
        return json.readTree(response.body());
    }

    private synchronized String token() throws java.io.IOException, InterruptedException {
        if (System.currentTimeMillis()>=refreshAt) {
            var data=post("https://api.weixin.qq.com/cgi-bin/stable_token",
                java.util.Map.of("grant_type","client_credential","appid",appid,"secret",secret));
            accessToken=data.path("access_token").asText("");
            if (accessToken.isEmpty()) throw new java.io.IOException();
            refreshAt=System.currentTimeMillis()+Math.max(0,data.path("expires_in").asInt()-300)*1000L;
        }
        return accessToken;
    }

    public String phone(String code) {
        if (!configured() || code==null || code.isBlank() || code.length()>512)
            throw new ServiceException("请重新授权或手动填写手机号",400);
        try {
            var data=post("https://api.weixin.qq.com/wxa/business/getuserphonenumber?access_token="+encode(token()),
                java.util.Map.of("code",code));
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
