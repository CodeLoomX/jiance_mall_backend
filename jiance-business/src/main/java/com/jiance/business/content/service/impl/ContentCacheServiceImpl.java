package com.jiance.business.content.service.impl;

import java.util.concurrent.TimeUnit;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import com.jiance.business.content.constant.ContentConstants;
import com.jiance.business.content.service.ContentCacheService;
import com.jiance.business.content.vo.HomeInitVO;
import com.jiance.common.core.redis.RedisCache;

/**
 * 首页聚合缓存服务实现（Redis 异常时自动降级直查数据库）
 */
@Service
public class ContentCacheServiceImpl implements ContentCacheService
{
    private static final Logger log = LoggerFactory.getLogger(ContentCacheServiceImpl.class);

    private final RedisCache redisCache;

    public ContentCacheServiceImpl(RedisCache redisCache)
    {
        this.redisCache = redisCache;
    }

    @Override
    public HomeInitVO getHomeInit()
    {
        try
        {
            return redisCache.getCacheObject(ContentConstants.CACHE_KEY_HOME_INIT);
        }
        catch (Exception ex)
        {
            log.warn("读取首页聚合缓存失败，降级直查数据库: {}", ex.getMessage());
            return null;
        }
    }

    @Override
    public void putHomeInit(HomeInitVO homeInit)
    {
        if (homeInit == null)
        {
            return;
        }
        try
        {
            redisCache.setCacheObject(
                ContentConstants.CACHE_KEY_HOME_INIT,
                homeInit,
                ContentConstants.CACHE_TTL_HOME_INIT_SECONDS,
                TimeUnit.SECONDS
            );
        }
        catch (Exception ex)
        {
            log.warn("写入首页聚合缓存失败: {}", ex.getMessage());
        }
    }

    @Override
    public void evictHomeInit()
    {
        if (TransactionSynchronizationManager.isSynchronizationActive())
        {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization()
            {
                @Override
                public void afterCommit() { clearHome(); }
            });
            return;
        }
        clearHome();
    }

    private void clearHome()
    {
        try
        {
            redisCache.deleteObject(ContentConstants.CACHE_KEY_HOME_INIT);
        }
        catch (Exception ex)
        {
            log.warn("失效首页聚合缓存失败: {}", ex.getMessage());
        }
    }
}
