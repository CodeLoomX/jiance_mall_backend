package com.jiance.business.course.service.impl;

import java.util.List;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.jiance.business.content.service.ContentCacheService;
import com.jiance.business.course.dto.CategorySaveDTO;
import com.jiance.business.course.mapper.CategoryMapper;
import com.jiance.business.course.service.CategoryService;
import com.jiance.business.course.vo.CategoryVO;
import com.jiance.common.exception.ServiceException;

@Service
public class CategoryServiceImpl implements CategoryService
{
    private final CategoryMapper mapper;
    private final ContentCacheService cache;

    public CategoryServiceImpl(CategoryMapper mapper, ContentCacheService cache)
    {
        this.mapper = mapper;
        this.cache = cache;
    }

    public List<CategoryVO> list(boolean enabled)
    {
        return mapper.list(enabled);
    }

    private void checkReferences(String code, boolean all)
    {
        List<String> refs = mapper.referencesTo(code, all);
        if (!refs.isEmpty())
        {
            throw new ServiceException("请先迁移课程或解除关联：" + String.join("、", refs));
        }
    }

    @Transactional
    public int save(String code, CategorySaveDTO item)
    {
        if ("0".equals(item.status()) && item.shortcut() != null)
        {
            throw new ServiceException("请先解除首页快捷位 " + item.shortcut());
        }
        // 与排序使用相同锁顺序，避免并发新增同名类别。
        mapper.lockAllCodesOrdered();
        if (mapper.countSameName(item.name().trim(), code) > 0)
            throw new ServiceException("认证类别名称已存在，请换一个名称");
        if (code != null)
        {
            if (mapper.lockStatus(code) == null) throw new ServiceException("认证类别不存在");
            if ("0".equals(item.status())) checkReferences(code, false);
        }
        try
        {
            int rows;
            if (code == null)
            {
                String generated = "C" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
                rows = mapper.insert(generated, item);
                normalizeOrder();
            }
            else
            {
                rows = mapper.update(code, item);
                if (item.sortOrder() != null) normalizeOrder();
            }
            cache.evictHomeInit();
            return rows;
        }
        catch (DuplicateKeyException ex)
        {
            throw new ServiceException("首页快捷位已被占用，请先解绑原类别");
        }
    }

    @Transactional
    public int remove(String code)
    {
        if (mapper.lockStatus(code) == null) throw new ServiceException("认证类别不存在");
        checkReferences(code, true);
        int rows = mapper.remove(code);
        normalizeOrder();
        cache.evictHomeInit();
        return rows;
    }

    @Transactional
    public int move(String code, String direction)
    {
        List<String> codes = new java.util.ArrayList<>(mapper.lockAllCodesOrdered());
        int idx = codes.indexOf(code);
        if (idx < 0) throw new ServiceException("认证类别不存在");
        int target = switch (direction == null ? "" : direction)
        {
            case "top" -> 0;
            case "up" -> Math.max(0, idx - 1);
            case "down" -> Math.min(codes.size() - 1, idx + 1);
            default -> throw new ServiceException("不支持的调序方向");
        };
        if (target != idx)
        {
            String item = codes.remove(idx);
            codes.add(target, item);
        }
        for (int i = 0; i < codes.size(); i++)
        {
            mapper.updateSortOrder(codes.get(i), i + 1);
        }
        cache.evictHomeInit();
        return 1;
    }

    private void normalizeOrder()
    {
        List<String> codes = mapper.lockAllCodesOrdered();
        for (int i = 0; i < codes.size(); i++)
        {
            mapper.updateSortOrder(codes.get(i), i + 1);
        }
    }
}
