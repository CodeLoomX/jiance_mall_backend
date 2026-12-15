package com.jiance.business.content.vo;

import java.io.Serializable;
import java.util.Collections;
import java.util.List;

/**
 * 小程序首页聚合数据 VO（Redis 缓存 60s）
 */
public class HomeInitVO implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 有效轮播列表 */
    private List<BannerVO> banners = Collections.emptyList();

    /** 有效公告摘要列表 */
    private List<NoticeSummaryVO> notices = Collections.emptyList();

    /** 热门认证课程 */
    private List<HomeCourseCardVO> hotCourses = Collections.emptyList();

    /** 首页 2x2 推荐商品 */
    private List<HomeProductCardVO> recommendProducts = Collections.emptyList();

    public List<BannerVO> getBanners()
    {
        return banners;
    }

    public void setBanners(List<BannerVO> banners)
    {
        this.banners = banners;
    }

    public List<NoticeSummaryVO> getNotices()
    {
        return notices;
    }

    public void setNotices(List<NoticeSummaryVO> notices)
    {
        this.notices = notices;
    }

    public List<HomeCourseCardVO> getHotCourses()
    {
        return hotCourses;
    }

    public void setHotCourses(List<HomeCourseCardVO> hotCourses)
    {
        this.hotCourses = hotCourses;
    }

    public List<HomeProductCardVO> getRecommendProducts()
    {
        return recommendProducts;
    }

    public void setRecommendProducts(List<HomeProductCardVO> recommendProducts)
    {
        this.recommendProducts = recommendProducts;
    }

    private List<HomeProductCardVO> productShortcuts;
    public List<HomeProductCardVO> getProductShortcuts() { return productShortcuts; }
    public void setProductShortcuts(List<HomeProductCardVO> value) { productShortcuts = value; }
}
