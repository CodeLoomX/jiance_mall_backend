package com.jiance.business.course.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.jiance.business.course.dto.CategorySaveDTO;
import com.jiance.business.course.vo.CategoryVO;

public interface CategoryMapper
{
    int countSameName(@Param("name") String name, @Param("code") String code);

    List<CategoryVO> list(@Param("enabled") boolean enabled);
    String lockStatus(@Param("code") String code);
    List<String> referencesTo(@Param("code") String code, @Param("all") boolean all);
    int insert(@Param("code") String code, @Param("item") CategorySaveDTO item);
    int update(@Param("code") String code, @Param("item") CategorySaveDTO item);
    int remove(@Param("code") String code);
    List<String> lockAllCodesOrdered();
    int updateSortOrder(@Param("code") String code, @Param("sortOrder") int sortOrder);
}
