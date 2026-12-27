package com.jiance.business.content.controller.miniapp;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.jiance.business.content.service.ContentHomeService;
import com.jiance.business.content.service.ContentIntroService;
import com.jiance.business.content.service.ContentNoticeService;
import com.jiance.business.content.service.CustomerServiceSettings;
import com.jiance.business.content.service.TabBarService;
import com.jiance.common.annotation.Anonymous;
import com.jiance.common.core.controller.BaseController;
import com.jiance.common.core.domain.AjaxResult;

/**
 * 小程序端内容与首页聚合接口（公开浏览）
 */
@Anonymous
@RestController
@RequestMapping("/miniapp/content")
public class MiniContentController extends BaseController
{
    private final ContentHomeService homeService;
    private final ContentIntroService introService;
    private final ContentNoticeService noticeService;
    private final TabBarService tabBar;
    private final CustomerServiceSettings customerService;

    public MiniContentController(ContentHomeService homeService,
                                 ContentIntroService introService,
                                 ContentNoticeService noticeService,
                                 TabBarService tabBar,
                                 CustomerServiceSettings customerService)
    {
        this.homeService = homeService;
        this.introService = introService;
        this.noticeService = noticeService;
        this.tabBar = tabBar;
        this.customerService = customerService;
    }

    @GetMapping("/tabbar")
    public AjaxResult tabBar()
    {
        return success(tabBar.get());
    }

    @GetMapping("/customer-service")
    public AjaxResult customerService()
    {
        return success(customerService.get());
    }

    /** 首页聚合初始化（轮播、有效公告、热门课程、首页推荐商品，Redis 缓存 60s） */
    @GetMapping("/home/init")
    public AjaxResult homeInit(@RequestParam(defaultValue = "false") boolean refresh)
    {
        return success(homeService.getHomeInit(refresh));
    }

    /** 全局关键字搜索（认证课程、商城商品、工匠视频） */
    @GetMapping("/home/search")
    public AjaxResult homeSearch(@RequestParam(value = "q", required = false) String keyword)
    {
        return success(homeService.search(keyword));
    }

    /** 获取企业简介（company_profile）或南京工匠学院介绍（craftsman_academy） */
    @GetMapping("/intro/{key}")
    public AjaxResult getIntro(@PathVariable("key") String key)
    {
        return success(introService.getIntroByKey(key));
    }

    /** 获取有效公告详情（校验已发布且未过期） */
    @GetMapping("/notice/{id}")
    public AjaxResult getNoticeDetail(@PathVariable Long id)
    {
        return success(noticeService.getActiveNoticeDetail(id));
    }

    @Anonymous
    @GetMapping("/notice/list")
    public com.jiance.common.core.page.TableDataInfo notices()
    {
        startPage();
        var page = noticeService.activePage();
        var result = getDataTable(page);
        result.setRows(com.jiance.business.content.converter.ContentConverter.toNoticeSummaryVOList(page));
        return result;
    }

}
