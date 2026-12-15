package com.jiance.business.content.constant;

import java.util.Set;

/**
 * 内容展示模块常量
 */
public final class ContentConstants
{
    private ContentConstants()
    {
    }

    /** 逻辑删除标志：正常 */
    public static final String DEL_FLAG_NORMAL = "0";

    /** 逻辑删除标志：已删除 */
    public static final String DEL_FLAG_DELETED = "2";

    /** 轮播状态：启用 */
    public static final String BANNER_STATUS_ENABLED = "1";

    /** 轮播状态：停用 */
    public static final String BANNER_STATUS_DISABLED = "0";

    /** 轮播默认样式主题 */
    public static final String DEFAULT_THEME_STYLE = "blue";

    /** 轮播默认排序号 */
    public static final int DEFAULT_SORT_ORDER = 1;

    /** 公告状态：草稿/已撤回 */
    public static final String NOTICE_STATUS_DRAFT = "0";

    /** 公告状态：已发布 */
    public static final String NOTICE_STATUS_PUBLISHED = "1";

    /** 公告置顶标志：是 */
    public static final int TOP_YES = 1;

    /** 公告置顶标志：否 */
    public static final int TOP_NO = 0;

    /** 介绍配置唯一键：企业简介与联系我们 */
    public static final String INTRO_KEY_COMPANY = "company_profile";

    /** 介绍配置唯一键：南京工匠学院介绍 */
    public static final String INTRO_KEY_ACADEMY = "craftsman_academy";

    /** 允许的介绍配置 Key 集合 */
    public static final Set<String> VALID_INTRO_KEYS = Set.of(
        INTRO_KEY_COMPANY,
        INTRO_KEY_ACADEMY
    );

    /** 允许的轮播跳转类型集合 */
    public static final Set<String> VALID_JUMP_TYPES = Set.of(
        "company_intro",
        "craftsman_intro",
        "course_tab",
        "product_tab",
        "product_detail",
        "course_category",
        "course_detail",
        "notice_detail",
        "custom"
    );

    /** 允许的公告分类集合 */
    public static final Set<String> VALID_NOTICE_CATEGORIES = Set.of(
        "class_open",
        "academy_news",
        "platform"
    );

    /** 首页聚合 Redis 缓存 Key */
    public static final String CACHE_KEY_HOME_INIT = "miniapp:content:home:init:v3";

    /** 首页聚合缓存 TTL（秒） */
    public static final int CACHE_TTL_HOME_INIT_SECONDS = 60;

    /** 首页有效公告展示条数上限 */
    public static final int HOME_NOTICE_LIMIT = 5;

    /** 首页热门课程展示条数上限 */
    public static final int HOME_COURSE_LIMIT = 2;

    /** 首页推荐商品展示条数上限（2x2） */
    public static final int HOME_PRODUCT_LIMIT = 4;

    /** 全局搜索每个分类返回条数上限 */
    public static final int SEARCH_RESULT_LIMIT = 20;
}
