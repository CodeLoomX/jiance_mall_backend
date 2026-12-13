package com.jiance.business.content.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.jiance.business.content.domain.CmsNoticeCategory;

/**
 * 小程序公告分类 Mapper
 */
public interface CmsNoticeCategoryMapper
{
    List<CmsNoticeCategory> selectList();

    CmsNoticeCategory selectByCode(@Param("code") String code);

    CmsNoticeCategory selectAnyByCode(@Param("code") String code);

    CmsNoticeCategory lockByCode(@Param("code") String code);

    int countByName(@Param("name") String name, @Param("excludeCode") String excludeCode);

    int countNoticesByCode(@Param("code") String code);

    int insert(CmsNoticeCategory category);

    int restore(CmsNoticeCategory category);

    int update(CmsNoticeCategory category);

    int logicDelete(@Param("code") String code, @Param("updateBy") String updateBy);

    List<String> lockAllCodesOrdered();

    int updateSortOrder(@Param("code") String code, @Param("sortOrder") int sortOrder, @Param("updateBy") String updateBy);
}
