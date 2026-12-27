package com.jiance.business.customer;

import com.jiance.common.annotation.Log;
import com.jiance.common.core.domain.AjaxResult;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
public class TrafficController {
    private final TrafficService traffic;
    private final MemberSessions sessions;

    public TrafficController(TrafficService traffic, MemberSessions sessions) {
        this.traffic = traffic;
        this.sessions = sessions;
    }

    @PostMapping("/miniapp/traffic")
    public AjaxResult report(@RequestBody TrafficService.Visit body, HttpServletRequest request) {
        // 代理在可信边界覆盖转发头，应用使用容器解析的来源地址，不接收客户端声明的 IP 或会员编号。
        String ip = request.getRemoteAddr();
        sessions.limit("traffic",ip,300);
        traffic.report(body,sessions.current(request),ip);
        return AjaxResult.success();
    }

    @GetMapping("/admin/customer/traffic")
    @PreAuthorize("@ss.hasPermi('business:customer:list') and @ss.hasPermi('business:customer:log')")
    public AjaxResult list(@RequestParam(required=false) String from, @RequestParam(required=false) String to,
                            @RequestParam(defaultValue="all") String kind,
                            @RequestParam(defaultValue="1") int pageNum, @RequestParam(defaultValue="10") int pageSize) {
        return traffic.visits(from,to,kind,pageNum,pageSize);
    }

    @PostMapping("/admin/customer/traffic/{id}/ip")
    @PreAuthorize("@ss.hasPermi('business:customer:list') and @ss.hasPermi('business:customer:log') and @ss.hasPermi('business:customer:ip')")
    @Log(title="查看小程序完整 IP",isSaveRequestData=false,isSaveResponseData=false)
    public AjaxResult ip(@PathVariable long id, HttpServletResponse response) {
        response.setHeader("Cache-Control","no-store");
        return AjaxResult.success(traffic.readIp(id));
    }
}
