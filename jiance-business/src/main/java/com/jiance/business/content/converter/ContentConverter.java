package com.jiance.business.content.converter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.TypeReference;
import com.jiance.business.content.constant.ContentConstants;
import com.jiance.business.content.domain.CmsBanner;
import com.jiance.business.content.domain.CmsIntroConfig;
import com.jiance.business.content.domain.CmsNotice;
import com.jiance.business.content.dto.BannerSaveDTO;
import com.jiance.business.content.dto.NoticeSaveDTO;
import com.jiance.business.content.vo.BannerVO;
import com.jiance.business.content.vo.HomeCourseCardVO;
import com.jiance.business.content.vo.IntroVO;
import com.jiance.business.content.vo.NoticeDetailVO;
import com.jiance.business.content.vo.NoticeSummaryVO;
import com.jiance.common.utils.StringUtils;

/**
 * 内容模块对象转换器（统一承接 Domain ↔ DTO / VO 映射）
 */
public final class ContentConverter
{
    private static final BigDecimal FEN_DIVISOR = new BigDecimal("100");

    private ContentConverter()
    {
    }

    public static CmsBanner toBannerEntity(BannerSaveDTO dto)
    {
        CmsBanner banner = new CmsBanner();
        banner.setId(dto.getId());
        banner.setTitle(defaultEmpty(dto.getTitle()));
        banner.setSubtitle(defaultEmpty(dto.getSubtitle()));
        banner.setBadgeText(defaultEmpty(dto.getBadgeText()));
        banner.setImageUrl(dto.getImageUrl().trim());
        banner.setThemeStyle(StringUtils.isNotBlank(dto.getThemeStyle())
            ? dto.getThemeStyle().trim() : ContentConstants.DEFAULT_THEME_STYLE);
        banner.setJumpType(dto.getJumpType().trim());
        banner.setJumpTarget(defaultEmpty(dto.getJumpTarget()));
        banner.setSortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : ContentConstants.DEFAULT_SORT_ORDER);
        banner.setStatus(StringUtils.isNotBlank(dto.getStatus())
            ? dto.getStatus().trim() : ContentConstants.BANNER_STATUS_ENABLED);
        return banner;
    }

    public static BannerVO toBannerVO(CmsBanner banner)
    {
        BannerVO vo = new BannerVO();
        vo.setId(banner.getId());
        vo.setTitle(banner.getTitle());
        vo.setSubtitle(banner.getSubtitle());
        vo.setBadgeText(banner.getBadgeText());
        vo.setImageUrl(banner.getImageUrl());
        vo.setThemeStyle(banner.getThemeStyle());
        vo.setJumpType(banner.getJumpType());
        vo.setJumpTarget(banner.getJumpTarget());
        vo.setSortOrder(banner.getSortOrder());
        return vo;
    }

    public static List<BannerVO> toBannerVOList(List<CmsBanner> banners)
    {
        if (banners == null || banners.isEmpty())
        {
            return Collections.emptyList();
        }
        return banners.stream().map(ContentConverter::toBannerVO).collect(Collectors.toList());
    }

    public static IntroVO toIntroVO(CmsIntroConfig config)
    {
        IntroVO vo = new IntroVO();
        vo.setConfigKey(config.getConfigKey());
        vo.setTitle(config.getTitle());
        vo.setContent(parseJsonObject(config.getContentJson()));
        vo.setUpdateTime(config.getUpdateTime() != null ? config.getUpdateTime() : config.getCreateTime());
        return vo;
    }

    public static CmsNotice toNoticeEntity(NoticeSaveDTO dto)
    {
        CmsNotice notice = new CmsNotice();
        notice.setId(dto.getId());
        notice.setTitle(dto.getTitle().trim());
        notice.setCategory(dto.getCategory().trim());
        notice.setSummary(defaultEmpty(dto.getSummary()));
        notice.setContent(dto.getContent());
        notice.setIsTop(dto.getIsTop() != null ? dto.getIsTop() : ContentConstants.TOP_NO);
        notice.setPublishTime(dto.getPublishTime());
        notice.setExpireTime(dto.getExpireTime());
        notice.setStatus(StringUtils.isNotBlank(dto.getStatus())
            ? dto.getStatus().trim() : ContentConstants.NOTICE_STATUS_DRAFT);
        return notice;
    }

    public static NoticeSummaryVO toNoticeSummaryVO(CmsNotice notice)
    {
        NoticeSummaryVO vo = new NoticeSummaryVO();
        vo.setId(notice.getId());
        vo.setTitle(notice.getTitle());
        vo.setCategory(notice.getCategory());
        vo.setCategoryName(notice.getCategoryName());
        vo.setSummary(notice.getSummary());
        vo.setIsTop(notice.getIsTop());
        vo.setPublishTime(notice.getPublishTime());
        return vo;
    }

    public static List<NoticeSummaryVO> toNoticeSummaryVOList(List<CmsNotice> notices)
    {
        if (notices == null || notices.isEmpty())
        {
            return Collections.emptyList();
        }
        return notices.stream().map(ContentConverter::toNoticeSummaryVO).collect(Collectors.toList());
    }

    public static NoticeDetailVO toNoticeDetailVO(CmsNotice notice)
    {
        NoticeDetailVO vo = new NoticeDetailVO();
        vo.setId(notice.getId());
        vo.setTitle(notice.getTitle());
        vo.setCategory(notice.getCategory());
        vo.setCategoryName(notice.getCategoryName());
        vo.setSummary(notice.getSummary());
        vo.setContent(notice.getContent());
        vo.setIsTop(notice.getIsTop());
        vo.setPublishTime(notice.getPublishTime());
        vo.setExpireTime(notice.getExpireTime());
        return vo;
    }

    /**
     * 补齐课程卡片的元展示字段（严禁在数据库存元，仅在展示层格式化）
     */
    public static List<HomeCourseCardVO> enrichCoursePriceYuan(List<HomeCourseCardVO> courses)
    {
        if (courses == null || courses.isEmpty())
        {
            return Collections.emptyList();
        }
        for (HomeCourseCardVO course : courses)
        {
            course.setPriceYuan(formatFenToYuan(course.getPriceFen()));
        }
        return courses;
    }

    public static String formatFenToYuan(Integer fen)
    {
        if (fen == null)
        {
            return "0.00";
        }
        return BigDecimal.valueOf(fen).divide(FEN_DIVISOR, 2, RoundingMode.HALF_UP).toPlainString();
    }

    public static String toJsonString(Map<String, Object> content)
    {
        return content == null ? "{}" : JSON.toJSONString(content);
    }

    private static Map<String, Object> parseJsonObject(String json)
    {
        if (StringUtils.isBlank(json))
        {
            return Collections.emptyMap();
        }
        Map<String, Object> parsed = JSON.parseObject(json, new TypeReference<Map<String, Object>>() {});
        return parsed != null ? parsed : Collections.emptyMap();
    }

    private static String defaultEmpty(String value)
    {
        return value == null ? "" : value.trim();
    }
}
