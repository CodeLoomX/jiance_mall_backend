package com.jiance.business.content.service;

import java.util.List;
import com.jiance.business.content.domain.CmsNoticeCategory;
import com.jiance.business.content.dto.NoticeCategorySaveDTO;

/**
 * 小程序公告分类服务接口
 */
public interface ContentNoticeCategoryService
{
    List<CmsNoticeCategory> listCategories();

    int createCategory(NoticeCategorySaveDTO dto, String operator);

    int updateCategory(String code, NoticeCategorySaveDTO dto, String operator);

    int moveCategory(String code, String direction, String operator);

    int deleteCategory(String code, String operator);
}
