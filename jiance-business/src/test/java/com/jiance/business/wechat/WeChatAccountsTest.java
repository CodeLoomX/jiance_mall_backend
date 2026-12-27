package com.jiance.business.wechat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jiance.business.content.controller.admin.CustomerServiceController;
import com.jiance.common.exception.ServiceException;
import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.access.prepost.PreAuthorize;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class WeChatAccountsTest {
    private static final String TOKEN = """
        {"access_token":"test-token","expires_in":7200}
        """;
    private final HttpClient http = mock(HttpClient.class);
    private final WeChatIdentity wechat = new WeChatIdentity("test-app","test-secret",new ObjectMapper(),http);

    @SuppressWarnings("unchecked")
    private HttpResponse<String> reply(String body) {
        HttpResponse<String> response=mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn(body);
        return response;
    }

    private void responses(String... bodies) throws IOException, InterruptedException {
        var replies=java.util.Arrays.stream(bodies).map(this::reply).iterator();
        when(http.send(any(), any(HttpResponse.BodyHandler.class))).thenAnswer(invocation -> replies.next());
    }

    @Test
    void onlyAdminWithListPermissionGetsCountsAndInvitationsAreExcluded() throws Exception {
        responses(TOKEN, """
            {"kf_list":[{"kf_wx":"bound","kf_openid":"private-id"},{"invite_wx":"invited"},
                        {"kf_wx":""},{"kf_wx":" "},{"kf_wx":null}],"kf_online_list":[]}
            """, """
            {"kf_online_list":[{"kf_wx":"bound"}, {"status":1}]}
            """);
        var admin=new CustomerServiceController(null,wechat);
        assertEquals("@ss.hasPermi('business:contact:list')",
            CustomerServiceController.class.getMethod("accounts").getAnnotation(PreAuthorize.class).value());
        assertEquals(Map.of("total",5,"bound",1), admin.accounts().get("data"));
        assertEquals(Map.of("total",2,"bound",1), admin.accounts().get("data"));
        var captor=ArgumentCaptor.forClass(HttpRequest.class);
        verify(http,times(3)).send(captor.capture(),any());
        var requests=captor.getAllValues();
        assertEquals("POST",requests.get(0).method());
        assertEquals("/cgi-bin/stable_token",requests.get(0).uri().getPath());
        assertTrue(requests.stream().allMatch(r -> "https".equals(r.uri().getScheme())
            && "api.weixin.qq.com".equals(r.uri().getHost()) && r.timeout().orElseThrow().compareTo(Duration.ofSeconds(8))<=0));
        assertEquals("GET",requests.get(1).method());
        assertEquals("/cgi-bin/customservice/getkflist",requests.get(1).uri().getPath());
        assertEquals("access_token=test-token",requests.get(1).uri().getRawQuery());
    }

    @Test
    void distinguishesEmptyAccountsFromErrorsAndDoesNotCacheErrors() throws Exception {
        responses(TOKEN, "{\"errcode\":65400,\"errmsg\":\"test-secret\",\"kf_list\":[]}",
            "{\"errcode\":0}","{\"kf_list\":{}}","{\"kf_list\":[null]}","{\"kf_list\":[]}");
        var error=assertThrows(ServiceException.class,wechat::customerServiceAccounts);
        assertEquals(503,error.getCode());
        assertTrue(error.getMessage().contains("65400"));
        assertFalse(error.getMessage().contains("test-secret"));
        for (int i=0; i<3; i++)
            assertEquals(503,assertThrows(ServiceException.class,wechat::customerServiceAccounts).getCode());
        assertEquals(Map.of("total",0,"bound",0),wechat.customerServiceAccounts());
    }

    @Test
    void retriesExpiredTokenOnlyOnceAndKeepsErrorsPrivate() throws Exception {
        responses(TOKEN,"{\"errcode\":42001}",TOKEN,"{\"errcode\":40014,\"errmsg\":\"test-token\"}",
            TOKEN,"{\"kf_list\":[{\"kf_wx\":\"success\"}]}");
        var error=assertThrows(ServiceException.class,wechat::customerServiceAccounts);
        assertFalse(error.getMessage().contains("test-token"));
        verify(http,times(4)).send(any(),any());
        assertEquals(Map.of("total",1,"bound",1),wechat.customerServiceAccounts());
    }

    @Test
    void noCredentialsOrNetworkFailureNeverExposesTheRequest() throws Exception {
        var disabled=new WeChatIdentity("","",new ObjectMapper(),http);
        assertEquals(503,assertThrows(ServiceException.class,disabled::customerServiceAccounts).getCode());
        verifyNoInteractions(http);
        when(http.send(any(),any())).thenThrow(new HttpTimeoutException("test-secret")).thenThrow(new IOException("test-token"));
        for (int i=0; i<2; i++) {
            var error=assertThrows(ServiceException.class,wechat::customerServiceAccounts);
            assertEquals(503,error.getCode());
            assertFalse(error.getMessage().contains("test-"));
            assertNull(error.getCause());
        }
    }
}
