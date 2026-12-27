package com.jiance.business.content.service.impl;

import java.util.List;
import org.springframework.stereotype.Service;
import com.jiance.business.academy.AcademyVideoService;
import com.jiance.business.content.constant.ContentConstants;
import com.jiance.business.content.converter.ContentConverter;
import com.jiance.business.content.mapper.ContentHomeMapper;
import com.jiance.business.content.service.ContentBannerService;
import com.jiance.business.content.service.ContentCacheService;
import com.jiance.business.content.service.ContentHomeService;
import com.jiance.business.content.service.ContentNoticeService;
import com.jiance.business.content.vo.HomeCourseCardVO;
import com.jiance.business.content.vo.HomeInitVO;
import com.jiance.business.content.vo.HomeSearchVO;
import com.jiance.business.order.PaymentMode;
import com.jiance.common.utils.StringUtils;

@Service
public class ContentHomeServiceImpl implements ContentHomeService
{
    private final ContentBannerService bannerService;
    private final ContentNoticeService noticeService;
    private final ContentHomeMapper homeMapper;
    private final ContentCacheService cacheService;
    private final AcademyVideoService academyVideos;

    private final PaymentMode payment;

    public ContentHomeServiceImpl(ContentBannerService bannerService,
                                  ContentNoticeService noticeService,
                                  ContentHomeMapper homeMapper,
                                  ContentCacheService cacheService, PaymentMode payment, AcademyVideoService academyVideos)
    {
        this.payment=payment;
        this.bannerService = bannerService;
        this.noticeService = noticeService;
        this.homeMapper = homeMapper;
        this.cacheService = cacheService;
        this.academyVideos = academyVideos;
    }

    @Override
    public HomeInitVO getHomeInit(boolean refresh)
    {
        HomeInitVO result = refresh ? null : cacheService.getHomeInit();
        if (result == null)
        {
            result = new HomeInitVO();
            result.setHotCourses(ContentConverter.enrichCoursePriceYuan(
                homeMapper.selectHomeHotCourses(ContentConstants.HOME_COURSE_LIMIT)));
            result.setRecommendProducts(homeMapper.selectHomeRecommendProducts(ContentConstants.HOME_PRODUCT_LIMIT));
            result.setProductShortcuts(homeMapper.selectProductShortcuts());
            cacheService.putHomeInit(result);
        }
        if (!payment.available()) {
            result.getHotCourses().forEach(c -> c.setOnlinePayEnabled(false));
            result.getRecommendProducts().forEach(c -> c.setOnlinePayEnabled(false));
            result.getProductShortcuts().forEach(c -> c.setOnlinePayEnabled(false));
        }
        // 时效性内容不读缓存，避免轮播关联公告跨过截止时间。
        result.setBanners(bannerService.listEnabledBanners());
        result.setNotices(noticeService.listActiveNoticeSummaries(ContentConstants.HOME_NOTICE_LIMIT));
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
        result.setProducts(homeMapper.searchProducts(normalized, limit));
        result.setVideos(academyVideos.publishedVideos(normalized, limit));

        List<HomeCourseCardVO> courses = homeMapper.searchCourses(normalized, limit);
        result.setCourses(ContentConverter.enrichCoursePriceYuan(courses));
        if (!payment.available()) {
            result.getCourses().forEach(c -> c.setOnlinePayEnabled(false));
            result.getProducts().forEach(c -> c.setOnlinePayEnabled(false));
        }
        return result;
    }
}
