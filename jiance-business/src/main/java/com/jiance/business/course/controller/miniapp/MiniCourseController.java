package com.jiance.business.course.controller.miniapp;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.jiance.business.course.service.BizCourseService;
import com.jiance.business.course.service.CategoryService;
import com.jiance.common.annotation.Anonymous;
import com.jiance.common.core.controller.BaseController;
import com.jiance.common.core.domain.AjaxResult;

/**
 * 微信小程序认证课程公开接口（只读浏览课程与班期，不涉及支付）
 */
@RestController
@RequestMapping("/miniapp/course")
public class MiniCourseController extends BaseController
{
    private final BizCourseService courseService;

    private final CategoryService categories;

    @Anonymous
    @GetMapping("/categories")
    public AjaxResult categories()
    {
        return success(categories.list(true));
    }

    public MiniCourseController(BizCourseService courseService, CategoryService categories)
    {
        this.courseService = courseService;
        this.categories = categories;
    }

    /** 获取已上架认证课程列表（支持按类别编码与关键词筛选） */
    @Anonymous
    @GetMapping("/list")
    public AjaxResult list(
        @RequestParam(value = "category", required = false) String category,
        @RequestParam(value = "keyword", required = false) String keyword)
    {
        return success(courseService.listMiniappCourses(category, keyword));
    }

    /** 获取已上架认证课程详情及关联线下班期列表 */
    @Anonymous
    @GetMapping("/{id}")
    public AjaxResult detail(@PathVariable Long id)
    {
        return success(courseService.getMiniappCourseDetail(id));
    }
}
