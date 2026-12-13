package com.jiance.business.content.service;

import com.jiance.business.content.vo.HomeInitVO;
import com.jiance.business.content.vo.HomeSearchVO;

/**
 * 小程序首页聚合与全局搜索服务
 */
public interface ContentHomeService
{
    /** 获取首页聚合数据（轮播、有效公告、热门课程、推荐商品，带 60s Redis 缓存） */
    HomeInitVO getHomeInit(boolean refresh);

    /** 全局关键字模糊检索认证课程、商城商品与工匠视频 */
    HomeSearchVO search(String keyword);
}
