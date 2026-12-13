package com.jiance.business.content.service;

import java.util.List;
import com.jiance.business.content.domain.CmsNotice;
import com.jiance.business.content.dto.NoticeQueryDTO;
import com.jiance.business.content.dto.NoticeSaveDTO;
import com.jiance.business.content.vo.NoticeDetailVO;
import com.jiance.business.content.vo.NoticeSummaryVO;

/**
 * 面向小程序的公告业务服务
 */
public interface ContentNoticeService
{
    /** 管理端查询公告列表 */
    List<CmsNotice> listNotices(NoticeQueryDTO query);

    /** 管理端查询公告详情 */
    CmsNotice getNoticeById(Long id);

    /** 小程序查询有效公告摘要列表（已发布且未过期，置顶优先） */
    List<NoticeSummaryVO> listActiveNoticeSummaries(int limit);

    /** 小程序查询有效公告详情（校验已发布且在有效期内） */
    NoticeDetailVO getActiveNoticeDetail(Long id);

    /** 新增公告 */
    int createNotice(NoticeSaveDTO dto, String operator);

    /** 修改公告 */
    int updateNotice(NoticeSaveDTO dto, String operator);

    /** 发布或撤回公告 */
    int changeNoticeStatus(Long id, String status, String operator);

    /** 批量逻辑删除公告 */
    int deleteNotices(Long[] ids, String operator);

    java.util.Map<String, Object> stats();
    List<com.jiance.business.content.domain.CmsNotice> activePage();

}
