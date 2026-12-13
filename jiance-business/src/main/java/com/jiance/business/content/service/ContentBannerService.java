package com.jiance.business.content.service;

import java.util.List;
import com.jiance.business.content.domain.CmsBanner;
import com.jiance.business.content.dto.BannerQueryDTO;
import com.jiance.business.content.dto.BannerSaveDTO;
import com.jiance.business.content.vo.BannerVO;

/**
 * 首页轮播图业务服务
 */
public interface ContentBannerService
{
    /** 管理端查询轮播列表 */
    List<CmsBanner> listBanners(BannerQueryDTO query);

    /** 管理端查询轮播详情 */
    CmsBanner getBannerById(Long id);

    /** 小程序查询已启用轮播（按 sort_order 升序） */
    List<BannerVO> listEnabledBanners();

    /** 新增轮播 */
    int createBanner(BannerSaveDTO dto, String operator);

    /** 修改轮播 */
    int updateBanner(BannerSaveDTO dto, String operator);

    /** 启停轮播 */
    int changeBannerStatus(Long id, String status, String operator);

    /** 批量逻辑删除轮播 */
    int deleteBanners(Long[] ids, String operator);

    int moveBanner(Long id, String direction, String operator);

    java.util.Map<String, Object> stats();
    List<java.util.Map<String, String>> targets();

}
