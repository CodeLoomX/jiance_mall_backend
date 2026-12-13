package com.jiance.business.content.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.jiance.business.content.domain.CmsNoticeCategory;
import com.jiance.business.content.dto.NoticeCategorySaveDTO;
import com.jiance.business.content.mapper.CmsNoticeCategoryMapper;
import com.jiance.business.content.service.ContentCacheService;
import com.jiance.business.content.service.ContentNoticeCategoryService;
import com.jiance.common.exception.ServiceException;
import com.jiance.common.utils.StringUtils;

/**
 * 小程序公告分类服务实现
 */
@Service
public class ContentNoticeCategoryServiceImpl implements ContentNoticeCategoryService
{
    private final CmsNoticeCategoryMapper categoryMapper;
    private final ContentCacheService cacheService;

    public ContentNoticeCategoryServiceImpl(CmsNoticeCategoryMapper categoryMapper, ContentCacheService cacheService)
    {
        this.categoryMapper = categoryMapper;
        this.cacheService = cacheService;
    }

    @Override
    public List<CmsNoticeCategory> listCategories()
    {
        return categoryMapper.selectList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int createCategory(NoticeCategorySaveDTO dto, String operator)
    {
        String name = dto.getName().trim();
        if (categoryMapper.countByName(name, null) > 0)
        {
            throw new ServiceException("公告分类名称已存在：" + name);
        }
        String code = StringUtils.isNotBlank(dto.getCode())
            ? dto.getCode().trim()
            : "cat_" + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        CmsNoticeCategory any = categoryMapper.selectAnyByCode(code);
        CmsNoticeCategory entity = new CmsNoticeCategory();
        entity.setCode(code);
        entity.setName(name);
        entity.setSortOrder(999999);
        entity.setStatus("0".equals(dto.getStatus()) ? "0" : "1");
        entity.setCreateBy(operator);
        entity.setUpdateBy(operator);
        int rows;
        if (any != null)
        {
            if ("0".equals(any.getDelFlag()))
            {
                throw new ServiceException("公告分类编码已存在：" + code);
            }
            rows = categoryMapper.restore(entity);
        }
        else
        {
            rows = categoryMapper.insert(entity);
        }
        normalizeOrder(operator);
        cacheService.evictHomeInit();
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateCategory(String code, NoticeCategorySaveDTO dto, String operator)
    {
        CmsNoticeCategory existing = categoryMapper.lockByCode(code);
        if (existing == null)
        {
            throw new ServiceException("公告分类不存在");
        }
        String name = dto.getName().trim();
        if (categoryMapper.countByName(name, code) > 0)
        {
            throw new ServiceException("公告分类名称已存在：" + name);
        }
        existing.setName(name);
        if (StringUtils.isNotBlank(dto.getStatus()))
        {
            existing.setStatus("0".equals(dto.getStatus()) ? "0" : "1");
        }
        existing.setUpdateBy(operator);
        int rows = categoryMapper.update(existing);
        cacheService.evictHomeInit();
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int moveCategory(String code, String direction, String operator)
    {
        List<String> ordered = new ArrayList<>(categoryMapper.lockAllCodesOrdered());
        int idx = ordered.indexOf(code);
        if (idx < 0)
        {
            throw new ServiceException("公告分类不存在");
        }
        int target = switch (direction == null ? "" : direction)
        {
            case "top" -> 0;
            case "up" -> Math.max(0, idx - 1);
            case "down" -> Math.min(ordered.size() - 1, idx + 1);
            default -> throw new ServiceException("不支持的调序方向");
        };
        if (target != idx)
        {
            String item = ordered.remove(idx);
            ordered.add(target, item);
        }
        for (int i = 0; i < ordered.size(); i++)
        {
            categoryMapper.updateSortOrder(ordered.get(i), i + 1, operator);
        }
        cacheService.evictHomeInit();
        return 1;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteCategory(String code, String operator)
    {
        CmsNoticeCategory existing = categoryMapper.lockByCode(code);
        if (existing == null)
        {
            throw new ServiceException("公告分类不存在");
        }
        int count = categoryMapper.countNoticesByCode(code);
        if (count > 0)
        {
            throw new ServiceException("该分类下还有 " + count + " 条公告，请先修改对应公告的分类或删除公告后再删除此分类");
        }
        int rows = categoryMapper.logicDelete(code, operator);
        normalizeOrder(operator);
        cacheService.evictHomeInit();
        return rows;
    }

    private void normalizeOrder(String operator)
    {
        List<String> ordered = categoryMapper.lockAllCodesOrdered();
        for (int i = 0; i < ordered.size(); i++)
        {
            categoryMapper.updateSortOrder(ordered.get(i), i + 1, operator);
        }
    }
}
