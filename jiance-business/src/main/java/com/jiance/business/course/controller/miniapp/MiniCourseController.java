package com.jiance.business.course.controller.miniapp;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.jiance.business.order.PaymentMode;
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
    private final PaymentMode payment;

    @Anonymous
    @GetMapping("/categories")
    public AjaxResult categories()
    {
        return success(categories.list(true));
    }

    public MiniCourseController(BizCourseService courseService, CategoryService categories, PaymentMode payment)
    {
        this.payment=payment;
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
        var courses=courseService.listMiniappCourses(category, keyword);
        if (!payment.available()) courses.forEach(course -> course.setOnlinePayEnabled(false));
        return success(courses);
    }

    /** 获取已上架认证课程详情和支付方式 */
    @Anonymous
    @GetMapping("/{id}")
    public AjaxResult detail(@PathVariable Long id)
    {
        var course=courseService.getMiniappCourseDetail(id);
        if (!payment.available()) course.setOnlinePayEnabled(false);
        return success(course);
    }
}
