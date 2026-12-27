package com.jiance.business.academy;

import com.jiance.business.academy.mapper.AcademyVideoMapper.Asset;
import com.jiance.common.core.domain.AjaxResult;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/miniapp/academy")
public class AcademyVideoPublicController
{
    private final AcademyVideoService service;
    private final AcademyVideoFiles files;

    AcademyVideoPublicController(AcademyVideoService service, AcademyVideoFiles files)
    {
        this.service = service;
        this.files = files;
    }

    @GetMapping("/videos")
    public AjaxResult videos()
    {
        return AjaxResult.success(service.publishedVideos(null, null));
    }

    @GetMapping("/videos/{id}")
    public ResponseEntity<AjaxResult> video(@PathVariable String id)
    {
        var playback = service.playback(id);
        return playback == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(AjaxResult.success(playback));
    }

    @GetMapping("/media/{id}/{assetId}/{file}")
    public ResponseEntity<Resource> media(@PathVariable String id, @PathVariable String assetId, @PathVariable String file)
    {
        String mime = switch (file)
        {
            case "index.m3u8" -> "application/vnd.apple.mpegurl";
            case "video.mp4" -> "video/mp4";
            case "cover.jpg" -> "image/jpeg";
            default -> AcademyVideoFiles.isSegment(file) ? "video/mp2t" : null;
        };
        if (mime == null) return ResponseEntity.notFound().build();
        return mediaFile(service.publicAsset(id, assetId), file, mime);
    }

    @GetMapping("/preview/{token}/video.mp4")
    public ResponseEntity<Resource> preview(@PathVariable String token)
    {
        return mediaFile(service.previewAsset(token), "video.mp4", "video/mp4");
    }

    private ResponseEntity<Resource> mediaFile(Asset asset, String file, String mime)
    {
        if (asset == null || !"READY".equals(asset.status())) return ResponseEntity.notFound().build();
        Path path = files.output(asset.id(), asset.runId()).resolve(file);
        if (!Files.isRegularFile(path)) return ResponseEntity.notFound().build();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType(mime)).body(new FileSystemResource(path));
    }
}
