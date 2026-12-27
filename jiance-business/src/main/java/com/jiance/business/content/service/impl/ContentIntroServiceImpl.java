package com.jiance.business.content.service.impl;

import com.jiance.business.contact.ContactBook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.jiance.business.content.constant.ContentConstants;
import com.jiance.business.content.converter.ContentConverter;
import com.jiance.business.content.domain.CmsIntroConfig;
import com.jiance.business.content.dto.IntroSaveDTO;
import com.jiance.business.content.mapper.CmsIntroConfigMapper;
import com.jiance.business.content.service.ContentIntroService;
import com.jiance.business.content.vo.IntroVO;
import com.jiance.common.exception.ServiceException;
import com.jiance.common.utils.StringUtils;

/**
 * 企业简介与南京工匠学院介绍配置服务实现
 */
@Service
public class ContentIntroServiceImpl implements ContentIntroService
{
    private final ContactBook contacts;
    private final CmsIntroConfigMapper introConfigMapper;

    public ContentIntroServiceImpl(CmsIntroConfigMapper introConfigMapper, ContactBook contacts)
    {
        this.contacts = contacts;
        this.introConfigMapper = introConfigMapper;
    }

    @Override
    public IntroVO getIntroByKey(String configKey)
    {
        String normalizedKey = normalizeAndValidateKey(configKey);
        CmsIntroConfig config = introConfigMapper.selectByConfigKey(normalizedKey);
        if (config == null)
        {
            IntroVO empty = new IntroVO();
            empty.setConfigKey(normalizedKey);
            empty.setTitle("");
            empty.setContent(new java.util.HashMap<>());
            return empty;
        }
        IntroVO result = ContentConverter.toIntroVO(config);
        if (ContentConstants.INTRO_KEY_COMPANY.equals(normalizedKey)) {
            IntroFields.readLegacy(result.getContent());
            contacts.fillCompany(result.getContent());
        } else {
            IntroFields.removeAcademyStats(result.getContent());
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int saveIntro(String configKey, IntroSaveDTO dto, String operator)
    {
        String normalizedKey = normalizeAndValidateKey(configKey);
        CmsIntroConfig existing = introConfigMapper.selectByConfigKey(normalizedKey);

        if (ContentConstants.INTRO_KEY_COMPANY.equals(normalizedKey)) {
            Object id = dto.getContent().get("contactId");
            if (!(id instanceof Integer || id instanceof Long))
                throw new ServiceException("请选择公司默认客服",400);
            contacts.check(((Number) id).longValue(),true);
        }
        CmsIntroConfig entity = new CmsIntroConfig();
        entity.setConfigKey(normalizedKey);
        entity.setTitle(dto.getTitle().trim());
        entity.setContentJson(ContentConverter.toJsonString(IntroFields.merge(
            ContentConstants.INTRO_KEY_COMPANY.equals(normalizedKey),
            existing == null ? java.util.Map.of() : ContentConverter.toIntroVO(existing).getContent(), dto.getContent())));

        if (existing == null)
        {
            entity.setCreateBy(operator);
            return introConfigMapper.insertIntroConfig(entity);
        }
        entity.setUpdateBy(operator);
        return introConfigMapper.updateIntroConfig(entity);
    }

    private String normalizeAndValidateKey(String configKey)
    {
        if (StringUtils.isBlank(configKey))
        {
            throw new ServiceException("介绍配置标识不能为空");
        }
        String key = configKey.trim();
        if (!ContentConstants.VALID_INTRO_KEYS.contains(key))
        {
            throw new ServiceException("不支持的介绍配置标识: " + key);
        }
        return key;
    }
}
