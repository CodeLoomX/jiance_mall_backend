package com.jiance.business.content.vo;

import java.io.Serializable;
import java.util.Collections;
import java.util.List;

/**
 * 小程序全局关键字搜索结果 VO
 */
public class HomeSearchVO implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 搜索关键字 */
    private String keyword;

    /** 匹配的认证课程 */
    private List<HomeCourseCardVO> courses = Collections.emptyList();

    /** 匹配的商城商品 */
    private List<HomeProductCardVO> products = Collections.emptyList();

    /** 匹配的工匠视频课程 */
    private List<HomeVideoCardVO> videos = Collections.emptyList();

    public static HomeSearchVO empty(String keyword)
    {
        HomeSearchVO vo = new HomeSearchVO();
        vo.setKeyword(keyword);
        return vo;
    }

    public String getKeyword()
    {
        return keyword;
    }

    public void setKeyword(String keyword)
    {
        this.keyword = keyword;
    }

    public List<HomeCourseCardVO> getCourses()
    {
        return courses;
    }

    public void setCourses(List<HomeCourseCardVO> courses)
    {
        this.courses = courses;
    }

    public List<HomeProductCardVO> getProducts()
    {
        return products;
    }

    public void setProducts(List<HomeProductCardVO> products)
    {
        this.products = products;
    }

    public List<HomeVideoCardVO> getVideos()
    {
        return videos;
    }

    public void setVideos(List<HomeVideoCardVO> videos)
    {
        this.videos = videos;
    }
}
