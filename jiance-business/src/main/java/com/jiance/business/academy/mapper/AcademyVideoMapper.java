package com.jiance.business.academy.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface AcademyVideoMapper
{
    record Entry(String id, String title, boolean published, String activeAssetId,
                 String pendingAssetId, String pendingStatus, String errorMsg) {}

    record Asset(String id, String videoId, String status, String runId, Integer durationSec) {}

    record Published(String id, String title, String assetId, int durationSec) {}

    List<Entry> listAdmin();
    Entry lockEntry(String id);
    Asset findAsset(String id);
    int create(@Param("id") String id, @Param("title") String title, @Param("user") String user);
    int rename(@Param("id") String id, @Param("title") String title, @Param("user") String user);
    int addAsset(@Param("id") String id, @Param("videoId") String videoId);
    int setPending(@Param("id") String id, @Param("assetId") String assetId, @Param("user") String user);
    int publish(@Param("id") String id, @Param("assetId") String assetId, @Param("user") String user);
    int unpublish(@Param("id") String id, @Param("user") String user);
    int retry(@Param("videoId") String videoId, @Param("assetId") String assetId);

    List<Published> listPublished(@Param("keyword") String keyword, @Param("limit") Integer limit);
    Published findPublished(String id);
    Asset findPublicAsset(@Param("videoId") String videoId, @Param("assetId") String assetId);

    String nextAsset();
    int claim(@Param("id") String id, @Param("runId") String runId);
    int renew(@Param("id") String id, @Param("runId") String runId);
    int ready(@Param("id") String id, @Param("runId") String runId, @Param("duration") int duration);
    int fail(@Param("id") String id, @Param("runId") String runId, @Param("message") String message);
    List<String> obsoleteAssets();
    int forgetObsolete(String id);
}
