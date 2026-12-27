package com.jiance.business.academy;

import com.jiance.business.academy.mapper.AcademyVideoMapper;
import com.jiance.business.academy.mapper.AcademyVideoMapper.Asset;
import com.jiance.business.academy.mapper.AcademyVideoMapper.Entry;
import com.jiance.business.academy.mapper.AcademyVideoMapper.Published;
import com.jiance.common.core.redis.RedisCache;
import com.jiance.common.exception.ServiceException;
import java.nio.file.Files;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AcademyVideoService
{
    private static final String MEDIA = "/miniapp/academy/media/";
    private static final String PREVIEW_CACHE = "academy_video_preview:";
    private final AcademyVideoMapper mapper;
    private final AcademyVideoFiles files;
    private final RedisCache redis;

    AcademyVideoService(AcademyVideoMapper mapper, AcademyVideoFiles files, RedisCache redis)
    {
        this.mapper = mapper;
        this.files = files;
        this.redis = redis;
    }

    public record Card(String id, String title, int durationSec, String coverUrl) {}
    public record Playback(Card video, String hlsUrl, String mp4Url) {}

    public List<Entry> adminList()
    {
        return mapper.listAdmin();
    }

    @Transactional
    public String enqueue(String id, String title, String assetId, String user)
    {
        if (id == null)
        {
            id = AcademyVideoFiles.newId();
            mapper.create(id, validTitle(title), user);
        }
        else
        {
            Entry current = mapper.lockEntry(id);
            if (current == null) throw new ServiceException("视频不存在");
            if ("QUEUED".equals(current.pendingStatus()) || "PROCESSING".equals(current.pendingStatus()))
                throw new ServiceException("该视频正在处理，请稍后再替换");
        }
        mapper.addAsset(assetId, id);
        mapper.setPending(id, assetId, user);
        return id;
    }

    public void rename(String id, String title, String user)
    {
        mapper.rename(id, validTitle(title), user);
    }

    public void retry(String id, String assetId)
    {
        if (!AcademyVideoFiles.validId(assetId) || !Files.isRegularFile(files.source(assetId))
                || mapper.retry(id, assetId) != 1)
            throw new ServiceException("无法重试，请重新上传视频");
    }

    public void publish(String id, String assetId, String user)
    {
        Asset asset = readyAsset(id, assetId);
        if (asset == null || !Files.isRegularFile(files.output(asset.id(), asset.runId()).resolve("index.m3u8"))
                || mapper.publish(id, assetId, user) != 1)
            throw new ServiceException("该视频版本尚未就绪，请刷新列表后重试");
    }

    public void unpublish(String id, String user)
    {
        mapper.unpublish(id, user);
    }

    public List<Card> publishedVideos(String keyword, Integer limit)
    {
        return mapper.listPublished(keyword, limit).stream().map(AcademyVideoService::card).toList();
    }

    public Playback playback(String id)
    {
        Published entry = mapper.findPublished(id);
        if (entry == null) return null;
        String directory = publicDirectory(entry);
        return new Playback(card(entry), directory + "index.m3u8", directory + "video.mp4");
    }

    String previewUrl(String id, String assetId)
    {
        if (readyAsset(id, assetId) == null) throw new ServiceException("视频处理完成后可预览");
        String token = AcademyVideoFiles.newId();
        redis.setCacheObject(PREVIEW_CACHE + token, assetId, 15, TimeUnit.MINUTES);
        return "/miniapp/academy/preview/" + token + "/video.mp4";
    }

    Asset previewAsset(String token)
    {
        if (!AcademyVideoFiles.validId(token)) return null;
        String id = redis.getCacheObject(PREVIEW_CACHE + token);
        return id == null ? null : mapper.findAsset(id);
    }

    Asset publicAsset(String id, String assetId)
    {
        return mapper.findPublicAsset(id, assetId);
    }

    private Asset readyAsset(String id, String assetId)
    {
        Asset asset = mapper.findAsset(assetId);
        return asset != null && id.equals(asset.videoId()) && "READY".equals(asset.status()) ? asset : null;
    }

    private static Card card(Published entry)
    {
        return new Card(entry.id(), entry.title(), entry.durationSec(), publicDirectory(entry) + "cover.jpg");
    }

    private static String publicDirectory(Published entry)
    {
        return MEDIA + entry.id() + "/" + entry.assetId() + "/";
    }

    static String validTitle(String title)
    {
        String value = title == null ? "" : title.strip();
        if (value.isBlank() || value.length() > 100) throw new ServiceException("请输入 1 至 100 字的视频名称");
        return value;
    }
}
