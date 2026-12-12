package com.jiance.business.content.service.impl;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.jiance.business.content.constant.ContentConstants;
import com.jiance.business.content.converter.ContentConverter;
import com.jiance.business.content.domain.CmsBanner;
import com.jiance.business.content.dto.BannerQueryDTO;
import com.jiance.business.content.dto.BannerSaveDTO;
import com.jiance.business.content.mapper.CmsBannerMapper;
import com.jiance.business.content.service.ContentBannerService;
import com.jiance.business.content.service.ContentCacheService;
import com.jiance.business.content.vo.BannerVO;
import com.jiance.common.exception.ServiceException;
import com.jiance.common.utils.StringUtils;

/**
 * 首页轮播图业务服务实现
 */
@Service
public class ContentBannerServiceImpl implements ContentBannerService
{
    private final CmsBannerMapper bannerMapper;
    private final ContentCacheService cacheService;

    public ContentBannerServiceImpl(CmsBannerMapper bannerMapper, ContentCacheService cacheService)
    {
        this.bannerMapper = bannerMapper;
        this.cacheService = cacheService;
    }

    @Override
    public List<CmsBanner> listBanners(BannerQueryDTO query)
    {
        return bannerMapper.selectBannerList(query == null ? new BannerQueryDTO() : query);
    }

    @Override
    public CmsBanner getBannerById(Long id)
    {
        CmsBanner banner = bannerMapper.selectBannerById(id);
        if (banner == null)
        {
            throw new ServiceException("轮播图不存在或已删除");
        }
        return banner;
    }

    @Override
    public List<BannerVO> listEnabledBanners()
    {
        return ContentConverter.toBannerVOList(bannerMapper.selectEnabledBanners());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int createBanner(BannerSaveDTO dto, String operator)
    {
        validateBanner(dto);
        CmsBanner entity = ContentConverter.toBannerEntity(dto);
        entity.setCreateBy(operator);
        int rows = bannerMapper.insertBanner(entity);
        cacheService.evictHomeInit();
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateBanner(BannerSaveDTO dto, String operator)
    {
        if (dto.getId() == null)
        {
            throw new ServiceException("修改轮播图时 ID 不能为空");
        }
        getBannerById(dto.getId());
        validateBanner(dto);

        CmsBanner entity = ContentConverter.toBannerEntity(dto);
        entity.setUpdateBy(operator);
        int rows = bannerMapper.updateBanner(entity);
        cacheService.evictHomeInit();
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int changeBannerStatus(Long id, String status, String operator)
    {
        validateStatus(status);
        getBannerById(id);
        int rows = bannerMapper.updateBannerStatus(id, status, operator);
        cacheService.evictHomeInit();
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteBanners(Long[] ids, String operator)
    {
        if (ids == null || ids.length == 0)
        {
            throw new ServiceException("请选择要删除的轮播图");
        }
        int rows = bannerMapper.deleteBannerByIds(ids, operator);
        cacheService.evictHomeInit();
        return rows;
    }

    private void validateBanner(BannerSaveDTO dto)
    {
        String jumpType = dto.getJumpType().trim();
        if (!ContentConstants.VALID_JUMP_TYPES.contains(jumpType))
        {
            throw new ServiceException("不支持的跳转类型: " + jumpType);
        }
        if (("course_detail".equals(jumpType) || "product_detail".equals(jumpType) || "custom".equals(jumpType))
            && StringUtils.isBlank(dto.getJumpTarget()))
        {
            throw new ServiceException("当前跳转类型必须填写跳转目标");
        }
        if (StringUtils.isNotBlank(dto.getStatus()))
        {
            validateStatus(dto.getStatus().trim());
        }
    }

    private void validateStatus(String status)
    {
        if (!ContentConstants.BANNER_STATUS_ENABLED.equals(status)
            && !ContentConstants.BANNER_STATUS_DISABLED.equals(status))
        {
            throw new ServiceException("轮播状态只能为 0（停用）或 1（启用）");
        }
    }
}
