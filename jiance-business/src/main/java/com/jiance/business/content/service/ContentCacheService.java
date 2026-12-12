package com.jiance.business.content.service;

import com.jiance.business.content.vo.HomeInitVO;

/**
 * 首页聚合缓存服务（独立抽离缓存读写与失效策略）
 */
public interface ContentCacheService
{
    /** 读取首页聚合缓存，未命中或缓存异常返回 null */
    HomeInitVO getHomeInit();

    /** 写入首页聚合缓存（60s 过期） */
    void putHomeInit(HomeInitVO homeInit);

    /** 主动失效首页聚合缓存（轮播/公告变更时触发） */
    void evictHomeInit();
}
