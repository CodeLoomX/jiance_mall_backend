package com.jiance.business.content.service.impl;

import java.util.Date;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.jiance.business.content.constant.ContentConstants;
import com.jiance.business.content.converter.ContentConverter;
import com.jiance.business.content.domain.CmsNotice;
import com.jiance.business.content.domain.CmsNoticeCategory;
import com.jiance.business.content.dto.NoticeQueryDTO;
import com.jiance.business.content.dto.NoticeSaveDTO;
import com.jiance.business.content.mapper.CmsNoticeCategoryMapper;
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
    private final CmsNoticeCategoryMapper categoryMapper;
    private final ContentCacheService cacheService;

    public ContentNoticeServiceImpl(CmsNoticeMapper noticeMapper,
                                    CmsNoticeCategoryMapper categoryMapper,
                                    ContentCacheService cacheService)
    {
        this.noticeMapper = noticeMapper;
        this.categoryMapper = categoryMapper;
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
            throw new ServiceException("公告不存在或已下线", 404);
        }
        return ContentConverter.toNoticeDetailVO(notice);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int createNotice(NoticeSaveDTO dto, String operator)
    {
        validateNotice(dto, null);
        CmsNotice entity = ContentConverter.toNoticeEntity(dto);
        prepare(entity, null, dto.getPublishMode());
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
        CmsNotice existing = lock(dto.getId());
        validateNotice(dto, existing);

        CmsNotice entity = ContentConverter.toNoticeEntity(dto);
        prepare(entity, existing, dto.getPublishMode());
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
        CmsNotice existing = lock(id);
        existing.setStatus(status);
        if ("1".equals(status)) prepare(existing, null, "now");
        Date publishTime = existing.getPublishTime();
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

    private void validateNotice(NoticeSaveDTO dto, CmsNotice existing)
    {
        String category = dto.getCategory().trim();
        CmsNoticeCategory cat = categoryMapper.selectByCode(category);
        if (cat == null)
        {
            throw new ServiceException("公告分类不存在: " + category);
        }
        boolean unchanged = existing != null && category.equals(existing.getCategory());
        if (!unchanged && !"1".equals(cat.getStatus()))
        {
            throw new ServiceException("公告分类已停用，请选择其他分类: " + cat.getName());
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
    }

    private void validateStatus(String status)
    {
        if (!ContentConstants.NOTICE_STATUS_DRAFT.equals(status)
            && !ContentConstants.NOTICE_STATUS_PUBLISHED.equals(status))
        {
            throw new ServiceException("公告状态只能为 0（草稿/已撤回）或 1（已发布）");
        }
    }

    private CmsNotice lock(Long id)
    {
        CmsNotice existing = noticeMapper.lockNotice(id);
        if (existing == null) throw new ServiceException("公告不存在或已删除");
        return existing;
    }

    private void prepare(CmsNotice entity, CmsNotice previous, String mode)
    {
        if (!"1".equals(entity.getStatus()))
        {
            entity.setPublishTime(null);
            return;
        }
        CmsNoticeCategory category = categoryMapper.selectByCode(entity.getCategory());
        if (category == null || !"1".equals(category.getStatus()))
            throw new ServiceException("请先选择已启用的公告分类");
        // MySQL DATETIME 精度为秒，避免舍入到下一秒使立即发布短暂显示为待生效。
        Date now = Date.from(java.time.Instant.now().truncatedTo(java.time.temporal.ChronoUnit.SECONDS));
        Date start = entity.getPublishTime();
        if ("scheduled".equals(mode))
        {
            if (start == null || !start.after(now)) throw new ServiceException("定时发布请选择未来的生效时间");
        }
        else if (!"now".equals(mode) && previous != null && "active".equals(previous.getPhase()))
        {
            start = previous.getPublishTime();
        }
        else if ("now".equals(mode) || start == null || !start.after(now))
        {
            start = now;
        }
        if (entity.getExpireTime() != null &&
            (!entity.getExpireTime().after(start) || !entity.getExpireTime().after(now)))
            throw new ServiceException("请修改截止时间，须晚于生效时间和当前时间");
        entity.setPublishTime(start);
    }

    public java.util.Map<String, Object> stats() { return noticeMapper.stats(); }
    public List<CmsNotice> activePage() { return noticeMapper.selectActiveNotices(0); }
}
