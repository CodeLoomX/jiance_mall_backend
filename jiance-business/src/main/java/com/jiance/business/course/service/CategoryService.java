package com.jiance.business.course.service;

import java.util.List;
import com.jiance.business.course.dto.CategorySaveDTO;
import com.jiance.business.course.vo.CategoryVO;

public interface CategoryService
{
    List<CategoryVO> list(boolean enabled);
    int save(String code, CategorySaveDTO item);
    int remove(String code);
    int move(String code, String direction);
}
