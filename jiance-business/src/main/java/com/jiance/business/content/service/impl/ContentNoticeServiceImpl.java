package com.jiance.business.content.service.impl;

import java.util.Date;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.jiance.business.content.constant.ContentConstants;
import com.jiance.business.content.converter.ContentConverter;
import com.jiance.business.content.domain.CmsNotice;
import com.jiance.business.content.dto.NoticeQueryDTO;
import com.jiance.business.content.dto.NoticeSaveDTO;
import com.jiance.business.content.mapper.CmsNoticeMapper;
import com.jiance.business.content.service.ContentCacheService;
import com.jiance.business.content.service.ContentNoticeService;
import com.jiance.business.content.vo.NoticeDetailVO;
import com.jiance.business.content.vo.NoticeSummaryVO;
import com.jiance.common.exception.ServiceException;
import com.jiance.common.utils.StringUtils;

/**
 * 面向小程序的公告业务服务实现
 */
@Service
public class ContentNoticeServiceImpl implements ContentNoticeService
{
    private final CmsNoticeMapper noticeMapper;
    private final ContentCacheService cacheService;

    public ContentNoticeServiceImpl(CmsNoticeMapper noticeMapper, ContentCacheService cacheService)
    {
        this.noticeMapper = noticeMapper;
        this.cacheService = cacheService;
    }

    @Override
    public List<CmsNotice> listNotices(NoticeQueryDTO query)
    {
        return noticeMapper.selectNoticeList(query == null ? new NoticeQueryDTO() : query);
    }

    @Override
    public CmsNotice getNoticeById(Long id)
    {
        CmsNotice notice = noticeMapper.selectNoticeById(id);
        if (notice == null)
        {
            throw new ServiceException("公告不存在或已删除");
        }
        return notice;
    }

    @Override
    public List<NoticeSummaryVO> listActiveNoticeSummaries(int limit)
    {
        int effectiveLimit = limit > 0 ? limit : ContentConstants.HOME_NOTICE_LIMIT;
        return ContentConverter.toNoticeSummaryVOList(noticeMapper.selectActiveNotices(effectiveLimit));
    }

    @Override
    public NoticeDetailVO getActiveNoticeDetail(Long id)
    {
        CmsNotice notice = noticeMapper.selectActiveNoticeById(id);
        if (notice == null)
        {
            throw new ServiceException("公告不存在或已下线");
        }
        return ContentConverter.toNoticeDetailVO(notice);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int createNotice(NoticeSaveDTO dto, String operator)
    {
        validateNotice(dto);
        CmsNotice entity = ContentConverter.toNoticeEntity(dto);
        fillPublishTimeIfNeeded(entity, null);
        entity.setCreateBy(operator);
        int rows = noticeMapper.insertNotice(entity);
        cacheService.evictHomeInit();
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateNotice(NoticeSaveDTO dto, String operator)
    {
        if (dto.getId() == null)
        {
            throw new ServiceException("修改公告时 ID 不能为空");
        }
        CmsNotice existing = getNoticeById(dto.getId());
        validateNotice(dto);

        CmsNotice entity = ContentConverter.toNoticeEntity(dto);
        fillPublishTimeIfNeeded(entity, existing.getPublishTime());
        entity.setUpdateBy(operator);
        int rows = noticeMapper.updateNotice(entity);
        cacheService.evictHomeInit();
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int changeNoticeStatus(Long id, String status, String operator)
    {
        validateStatus(status);
        CmsNotice existing = getNoticeById(id);
        Date publishTime = ContentConstants.NOTICE_STATUS_PUBLISHED.equals(status) && existing.getPublishTime() == null
            ? new Date() : null;
        int rows = noticeMapper.updateNoticeStatus(id, status, publishTime, operator);
        cacheService.evictHomeInit();
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteNotices(Long[] ids, String operator)
    {
        if (ids == null || ids.length == 0)
        {
            throw new ServiceException("请选择要删除的公告");
        }
        int rows = noticeMapper.deleteNoticeByIds(ids, operator);
        cacheService.evictHomeInit();
        return rows;
    }

    private void validateNotice(NoticeSaveDTO dto)
    {
        String category = dto.getCategory().trim();
        if (!ContentConstants.VALID_NOTICE_CATEGORIES.contains(category))
        {
            throw new ServiceException("不支持的公告分类: " + category);
        }
        if (StringUtils.isNotBlank(dto.getStatus()))
        {
            validateStatus(dto.getStatus().trim());
        }
        if (dto.getIsTop() != null
            && dto.getIsTop() != ContentConstants.TOP_NO
            && dto.getIsTop() != ContentConstants.TOP_YES)
        {
            throw new ServiceException("置顶标识只能为 0 或 1");
        }
        if (dto.getPublishTime() != null && dto.getExpireTime() != null
            && dto.getExpireTime().before(dto.getPublishTime()))
        {
            throw new ServiceException("有效期截止时间不能早于发布时间");
        }
    }

    private void validateStatus(String status)
    {
        if (!ContentConstants.NOTICE_STATUS_DRAFT.equals(status)
            && !ContentConstants.NOTICE_STATUS_PUBLISHED.equals(status))
        {
            throw new ServiceException("公告状态只能为 0（草稿/已撤回）或 1（已发布）");
        }
    }

    private void fillPublishTimeIfNeeded(CmsNotice entity, Date existingPublishTime)
    {
        if (ContentConstants.NOTICE_STATUS_PUBLISHED.equals(entity.getStatus()) && entity.getPublishTime() == null)
        {
            entity.setPublishTime(existingPublishTime != null ? existingPublishTime : new Date());
        }
    }
}
