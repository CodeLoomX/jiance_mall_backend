package com.jiance.business.course.constant;

import java.util.Set;

/**
 * 认证课程与开班计划业务常量
 */
public final class CourseConstants
{
    private CourseConstants()
    {
    }

    /** 逻辑删除标志 */
    public static final String DEL_FLAG_NORMAL = "0";
    public static final String DEL_FLAG_DELETED = "2";

    /** 上下架状态 */
    public static final String STATUS_OFF = "0";
    public static final String STATUS_ON = "1";

    /** 班期招生状态 */
    public static final String ENROLL_OPEN = "open";
    public static final String ENROLL_NEARLY_FULL = "nearly_full";
    public static final String ENROLL_FULL = "full";
    public static final String ENROLL_CLOSED = "closed";
    public static final String ENROLL_ARCHIVED = "archived";

    public static final Set<String> ALLOWED_ENROLL_STATUSES = Set.of(
        ENROLL_OPEN,
        ENROLL_NEARLY_FULL,
        ENROLL_FULL,
        ENROLL_CLOSED,
        ENROLL_ARCHIVED
    );

    /** 剩余名额小于等于此阈值时自动标记为「即将满班」 */
    public static final int NEARLY_FULL_THRESHOLD = 3;
}
