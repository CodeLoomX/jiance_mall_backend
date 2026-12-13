package com.jiance.business.content.mapper;

import java.util.Date;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.jiance.business.content.domain.CmsNotice;
import com.jiance.business.content.dto.NoticeQueryDTO;

/**
 * 面向小程序的公告 Mapper
 */
public interface CmsNoticeMapper
{
    /** 管理端分页查询公告列表 */
    List<CmsNotice> selectNoticeList(NoticeQueryDTO query);

    /** 小程序查询有效公告（已发布且未过期，置顶优先） */
    List<CmsNotice> selectActiveNotices(@Param("limit") int limit);

    /** 按主键查询公告（管理端） */
    CmsNotice selectNoticeById(Long id);

    /** 按主键查询小程序可见的有效公告 */
    CmsNotice selectActiveNoticeById(Long id);

    /** 新增公告 */
    int insertNotice(CmsNotice notice);

    /** 更新公告 */
    int updateNotice(CmsNotice notice);

    /** 更新发布/撤回状态 */
    int updateNoticeStatus(@Param("id") Long id,
                           @Param("status") String status,
                           @Param("publishTime") Date publishTime,
                           @Param("updateBy") String updateBy);

    /** 逻辑删除公告（批量） */
    int deleteNoticeByIds(@Param("ids") Long[] ids, @Param("updateBy") String updateBy);

    java.util.Map<String, Object> stats();
    CmsNotice lockNotice(@Param("id") Long id);

}
