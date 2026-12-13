package com.jiance.business.content.service.impl;

import java.sql.SQLException;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import com.jiance.business.content.constant.ContentConstants;
import com.jiance.business.content.converter.ContentConverter;
import com.jiance.business.content.mapper.ContentHomeMapper;
import com.jiance.business.content.service.ContentBannerService;
import com.jiance.business.content.service.ContentCacheService;
import com.jiance.business.content.service.ContentHomeService;
import com.jiance.business.content.service.ContentNoticeService;
import com.jiance.business.content.vo.HomeCourseCardVO;
import com.jiance.business.content.vo.HomeInitVO;
import com.jiance.business.content.vo.HomeProductCardVO;
import com.jiance.business.content.vo.HomeSearchVO;
import com.jiance.business.content.vo.HomeVideoCardVO;
import com.jiance.common.utils.StringUtils;

/**
 * 小程序首页聚合与全局搜索服务实现
 */
@Service
public class ContentHomeServiceImpl implements ContentHomeService
{
    private static final Logger log = LoggerFactory.getLogger(ContentHomeServiceImpl.class);
    private final Map<String, Long> missingTables = new ConcurrentHashMap<>();

    private final ContentBannerService bannerService;
    private final ContentNoticeService noticeService;
    private final ContentHomeMapper homeMapper;
    private final ContentCacheService cacheService;

    public ContentHomeServiceImpl(ContentBannerService bannerService,
                                  ContentNoticeService noticeService,
                                  ContentHomeMapper homeMapper,
                                  ContentCacheService cacheService)
    {
        this.bannerService = bannerService;
        this.noticeService = noticeService;
        this.homeMapper = homeMapper;
        this.cacheService = cacheService;
    }

    @Override
    public HomeInitVO getHomeInit()
    {
        HomeInitVO cached = cacheService.getHomeInit();
        if (cached != null)
        {
            return cached;
        }

        HomeInitVO result = new HomeInitVO();
        result.setBanners(bannerService.listEnabledBanners());
        result.setNotices(noticeService.listActiveNoticeSummaries(ContentConstants.HOME_NOTICE_LIMIT));

        List<HomeCourseCardVO> hotCourses = safeCrossDomainQuery("biz_course",
            () -> homeMapper.selectHomeHotCourses(ContentConstants.HOME_COURSE_LIMIT));
        result.setHotCourses(ContentConverter.enrichCoursePriceYuan(hotCourses));

        List<HomeProductCardVO> recommendProducts = safeCrossDomainQuery("biz_product",
            () -> homeMapper.selectHomeRecommendProducts(ContentConstants.HOME_PRODUCT_LIMIT));
        result.setRecommendProducts(recommendProducts);

        cacheService.putHomeInit(result);
        return result;
    }

    @Override
    public HomeSearchVO search(String keyword)
    {
        if (StringUtils.isBlank(keyword))
        {
            return HomeSearchVO.empty("");
        }
        String normalized = keyword.trim();
        int limit = ContentConstants.SEARCH_RESULT_LIMIT;

        HomeSearchVO result = new HomeSearchVO();
        result.setKeyword(normalized);

        List<HomeCourseCardVO> courses = safeCrossDomainQuery("biz_course",
            () -> homeMapper.searchCourses(normalized, limit));
        result.setCourses(ContentConverter.enrichCoursePriceYuan(courses));

        List<HomeProductCardVO> products = safeCrossDomainQuery("biz_product",
            () -> homeMapper.searchProducts(normalized, limit));
        result.setProducts(products);

        List<HomeVideoCardVO> videos = safeCrossDomainQuery("biz_craftsman_video",
            () -> homeMapper.searchVideos(normalized, limit));
        result.setVideos(videos);

        return result;
    }

    /**
     * 跨业务域只读查询容错封装：当其他业务域表尚未初始化时降级返回空列表，避免阻塞首页可用性
     */
    private <T> List<T> safeCrossDomainQuery(String table, Supplier<List<T>> supplier)
    {
        // 商品和视频模块可分期部署。只对 MySQL 已确认缺表的查询短暂退避。
        Long failedAt = missingTables.get(table);
        if (failedAt != null && System.nanoTime() - failedAt < TimeUnit.SECONDS.toNanos(60))
        {
            return Collections.emptyList();
        }
        try
        {
            List<T> data = supplier.get();
            if (failedAt != null)
            {
                missingTables.remove(table, failedAt);
            }
            return data != null ? data : Collections.emptyList();
        }
        catch (DataAccessException ex)
        {
            if (ex.getMostSpecificCause() instanceof SQLException sql && sql.getErrorCode() == 1146)
            {
                missingTables.put(table, System.nanoTime());
                log.warn("小程序查询表 {} 尚未初始化，60 秒后重试", table);
            }
            else
            {
                log.warn("小程序查询 {} 失败，返回空列表: {}", table, ex.getMessage());
            }
            return Collections.emptyList();
        }
    }
}
