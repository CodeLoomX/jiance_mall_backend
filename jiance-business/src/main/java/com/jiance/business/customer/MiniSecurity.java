package com.jiance.business.customer;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.CorsFilter;

@Configuration
public class MiniSecurity {
    @Bean
    @Order(1)
    SecurityFilterChain memberFilterChain(HttpSecurity http, MemberSessions sessions, CorsFilter cors) throws Exception {
        String[] videoMedia = {"/miniapp/academy/media/*/*/*", "/miniapp/academy/preview/*/video.mp4"};
        return http.securityMatcher("/miniapp/**")
            .csrf(c -> c.disable())
            .addFilterBefore(cors,UsernamePasswordAuthenticationFilter.class)
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.GET,"/miniapp/content/**","/miniapp/course/**","/miniapp/product/**",
                    "/miniapp/auth/options","/miniapp/academy/videos","/miniapp/academy/videos/*").permitAll()
                .requestMatchers(HttpMethod.GET, videoMedia).permitAll()
                .requestMatchers(HttpMethod.HEAD, videoMedia).permitAll()
                .requestMatchers(HttpMethod.POST,"/miniapp/auth/wx-login","/miniapp/inquiry","/miniapp/traffic").permitAll()
                .anyRequest().access((authentication,context) -> {
                    HttpServletRequest request=context.getRequest();
                    var session=sessions.current(request);
                    if (session!=null) request.setAttribute("mp",session);
                    return new AuthorizationDecision(session!=null);
                }))
            .exceptionHandling(e -> e.authenticationEntryPoint((req,res,ex) -> {
                res.setStatus(401);
                res.setContentType("application/json;charset=UTF-8");
                res.getWriter().write("{\"code\":401,\"msg\":\"登录已失效，请重新登录\"}");
            })).build();
    }
}
