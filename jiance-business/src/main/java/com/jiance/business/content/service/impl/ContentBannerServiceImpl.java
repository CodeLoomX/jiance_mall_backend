package com.jiance.business.content.service.impl;

import java.util.List;
import java.util.Map;
import java.util.HashMap;
import com.jiance.business.course.mapper.CategoryMapper;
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

    private final CategoryMapper categories;

    public ContentBannerServiceImpl(CmsBannerMapper bannerMapper, ContentCacheService cacheService, CategoryMapper categories)
    {
        this.bannerMapper = bannerMapper;
        this.categories = categories;
        this.cacheService = cacheService;
    }

    @Override
    public List<CmsBanner> listBanners(BannerQueryDTO query)
    {
        List<CmsBanner> rows = bannerMapper.selectBannerList(query == null ? new BannerQueryDTO() : query);
        resolve(rows);
        return rows;
    }

    @Override
    public CmsBanner getBannerById(Long id)
    {
        CmsBanner banner = bannerMapper.selectBannerById(id);
        if (banner == null)
        {
            throw new ServiceException("轮播图不存在或已删除");
        }
        resolve(List.of(banner));
        return banner;
    }

    @Override
    public List<BannerVO> listEnabledBanners()
    {
        return ContentConverter.toBannerVOList(visibleBanners());
    }

    private List<CmsBanner> visibleBanners()
    {
        List<CmsBanner> rows = bannerMapper.selectEnabledBanners();
        resolve(rows);
        return rows.stream().filter(b -> b.getInvalidReason() == null).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int createBanner(BannerSaveDTO dto, String operator)
    {
        validateBanner(dto);
        CmsBanner entity = ContentConverter.toBannerEntity(dto);
        if (dto.getSortOrder() == null) entity.setSortOrder(999999);
        entity.setCreateBy(operator);
        int rows = bannerMapper.insertBanner(entity);
        normalizeBannerOrder(operator);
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
        CmsBanner existing = getBannerById(dto.getId());
        validateBanner(dto);

        CmsBanner entity = ContentConverter.toBannerEntity(dto);
        if (dto.getSortOrder() == null) entity.setSortOrder(existing.getSortOrder());
        entity.setUpdateBy(operator);
        int rows = bannerMapper.updateBanner(entity);
        if (dto.getSortOrder() != null) normalizeBannerOrder(operator);
        cacheService.evictHomeInit();
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int changeBannerStatus(Long id, String status, String operator)
    {
        validateStatus(status);
        CmsBanner row = getBannerById(id);
        if ("1".equals(status)) requireTarget(row);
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
        normalizeBannerOrder(operator);
        cacheService.evictHomeInit();
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int moveBanner(Long id, String direction, String operator)
    {
        List<Long> ordered = new java.util.ArrayList<>(bannerMapper.lockAllBannerIdsOrdered());
        int idx = ordered.indexOf(id);
        if (idx < 0) throw new ServiceException("轮播图不存在或已删除");
        int target = switch (direction == null ? "" : direction)
        {
            case "top" -> 0;
            case "up" -> Math.max(0, idx - 1);
            case "down" -> Math.min(ordered.size() - 1, idx + 1);
            default -> throw new ServiceException("不支持的调序方向");
        };
        if (target != idx)
        {
            Long item = ordered.remove(idx);
            ordered.add(target, item);
        }
        for (int i = 0; i < ordered.size(); i++)
        {
            bannerMapper.updateBannerSortOrder(ordered.get(i), i + 1, operator);
        }
        cacheService.evictHomeInit();
        return 1;
    }

    private void normalizeBannerOrder(String operator)
    {
        List<Long> ordered = bannerMapper.lockAllBannerIdsOrdered();
        for (int i = 0; i < ordered.size(); i++)
        {
            bannerMapper.updateBannerSortOrder(ordered.get(i), i + 1, operator);
        }
    }

    private void validateBanner(BannerSaveDTO dto)
    {
        CmsBanner row = ContentConverter.toBannerEntity(dto);
        resolve(List.of(row));
        requireTarget(row);
        dto.setJumpType(row.getJumpType());
        dto.setJumpTarget(row.getJumpTarget());
        if (!java.util.Set.of("blue","red","teal","indigo").contains(row.getThemeStyle()))
            throw new ServiceException("请选择有效主题");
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

    public Map<String, Object> stats()
    {
        Map<String, Object> stats = bannerMapper.stats();
        List<CmsBanner> visible = visibleBanners();
        stats.put("enabled", visible.size());
        if (!visible.isEmpty()) stats.put("firstSort", visible.get(0).getSortOrder());
        List<String> first = visible.stream()
            .limit(2).map(CmsBanner::getTargetLabel).toList();
        stats.put("firstScreenOrder", first.isEmpty() ? "暂无展示" : String.join(" → ", first));
        return stats;
    }
    public List<Map<String, String>> targets() { return bannerMapper.targets(); }

    private void requireTarget(CmsBanner row)
    {
        if (row.getInvalidReason() != null) throw new ServiceException(row.getInvalidReason());
        if ("course_category".equals(row.getJumpType()) && !"1".equals(categories.lockStatus(row.getJumpTarget())))
            throw new ServiceException("类别已停用，请重新选择");
    }

    private void resolve(List<CmsBanner> rows)
    {
        if (rows.isEmpty()) return;
        Map<String, String> labels = new HashMap<>();
        for (var option : targets())
            labels.put(option.get("kind") + ":" + option.get("target"), option.get("label"));
        for (CmsBanner row : rows)
        {
            if ("custom".equals(row.getJumpType())) parseLegacy(row);
            String label = labels.get(row.getJumpType() + ":" + StringUtils.defaultString(row.getJumpTarget()));
            row.setTargetLabel(label);
            if (label == null) row.setInvalidReason(switch (row.getJumpType())
            {
                case "product_detail" -> "商品已下架或不存在";
                case "course_detail" -> "课程已下架或不存在";
                case "course_category" -> "类别已停用或不存在";
                case "notice_detail" -> "公告未生效、已过期或已撤回";
                case "company_intro", "craftsman_intro" -> "请先维护介绍";
                default -> "历史目标无法访问，请重新选择";
            });
        }
    }

    private void parseLegacy(CmsBanner row)
    {
        String path = StringUtils.defaultString(row.getJumpTarget()).replaceFirst("^/", "");
        String[] parts = path.split("[?]", 2);
        String arg = parts.length == 2 ? parts[1] : "";
        String type = switch (parts[0])
        {
            case "pages/home/company-intro" -> arg.isEmpty() ? "company_intro" : null;
            case "pages/home/academy-intro" -> arg.isEmpty() ? "craftsman_intro" : null;
            case "pages/course/index" -> arg.isEmpty() ? "course_tab" : arg.matches("category=[A-Za-z0-9_-]+") ? "course_category" : null;
            case "pages/course/detail" -> arg.matches("id=[0-9]+") ? "course_detail" : null;
            case "pages/home/notice-detail" -> arg.matches("id=[0-9]+") ? "notice_detail" : null;
            default -> null;
        };
        if (type != null)
        {
            row.setJumpType(type);
            row.setJumpTarget(arg.substring(arg.indexOf('=') + 1));
        }
    }

}
