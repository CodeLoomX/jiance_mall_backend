package com.jiance.business.content.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.jiance.business.content.domain.CmsBanner;
import com.jiance.business.content.dto.BannerQueryDTO;

/**
 * 首页轮播 Mapper
 */
public interface CmsBannerMapper
{
    /** 管理端分页查询轮播列表 */
    List<CmsBanner> selectBannerList(BannerQueryDTO query);

    /** 小程序查询启用状态轮播（按 sort_order 升序） */
    List<CmsBanner> selectEnabledBanners();

    /** 按主键查询有效轮播 */
    CmsBanner selectBannerById(Long id);

    /** 新增轮播 */
    int insertBanner(CmsBanner banner);

    /** 更新轮播 */
    int updateBanner(CmsBanner banner);

    /** 更新启停状态 */
    int updateBannerStatus(@Param("id") Long id, @Param("status") String status, @Param("updateBy") String updateBy);

    /** 逻辑删除轮播（批量） */
    int deleteBannerByIds(@Param("ids") Long[] ids, @Param("updateBy") String updateBy);

    java.util.Map<String, Object> stats();
    List<java.util.Map<String, String>> targets();
    List<Long> lockAllBannerIdsOrdered();
    int updateBannerSortOrder(@Param("id") Long id, @Param("sortOrder") int sortOrder, @Param("updateBy") String updateBy);

}
