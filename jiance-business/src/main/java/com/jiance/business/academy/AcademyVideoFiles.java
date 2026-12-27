package com.jiance.business.academy;

import com.jiance.common.exception.ServiceException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
class AcademyVideoFiles
{
    private static final Pattern ID = Pattern.compile("[0-9a-f]{32}");
    private static final Pattern SEGMENT = Pattern.compile("segment_[0-9]{5}\\.ts");
    private final Path root;
    private final Path publicProfile;
    private final long maxBytes;

    AcademyVideoFiles(@Value("${jiance.profile}") String profile,
                      @Value("${jiance.academy-video.root:${JIANCE_VIDEO_ROOT:}}") String directory,
                      @Value("${jiance.academy-video.max-size-mb:${JIANCE_VIDEO_MAX_SIZE_MB:200}}") int maxSizeMb)
    {
        publicProfile = Path.of(profile).toAbsolutePath().normalize();
        root = (directory.isBlank()
                ? publicProfile.resolveSibling(publicProfile.getFileName() + "-academy-videos")
                : Path.of(directory)).toAbsolutePath().normalize();
        verifySeparate(root, publicProfile);
        maxBytes = maxSizeMb * 1024L * 1024L;
    }

    static String newId()
    {
        return UUID.randomUUID().toString().replace("-", "");
    }

    static boolean validId(String id)
    {
        return id != null && ID.matcher(id).matches();
    }

    static boolean isSegment(String file)
    {
        return SEGMENT.matcher(file).matches();
    }

    Path asset(String id)
    {
        if (!validId(id)) throw new IllegalArgumentException("视频文件标识无效");
        return root.resolve(id);
    }

    Path source(String id)
    {
        return asset(id).resolve("source");
    }

    Path output(String id, String runId)
    {
        if (!validId(runId)) throw new IllegalArgumentException("视频任务标识无效");
        return asset(id).resolve(runId);
    }

    void receive(String id, long length, InputStream input) throws IOException
    {
        if (length == 0) throw new ServiceException("请选择视频文件");
        if (length > maxBytes) throw tooLarge();
        Files.createDirectories(root);
        verifySeparate(root.toRealPath(), Files.exists(publicProfile) ? publicProfile.toRealPath() : publicProfile);
        Path directory = Files.createDirectory(asset(id));
        Path partial = directory.resolve("upload.part");
        try
        {
            long received = 0;
            try (var file = Files.newOutputStream(partial))
            {
                byte[] buffer = new byte[64 * 1024];
                for (int size; (size = input.read(buffer)) != -1; )
                {
                    received += size;
                    if (received > maxBytes) throw tooLarge();
                    file.write(buffer, 0, size);
                }
            }
            if (received == 0 || (length >= 0 && received != length))
                throw new ServiceException("视频文件未上传完整，请重新上传");
            Files.move(partial, source(id), StandardCopyOption.ATOMIC_MOVE);
        }
        finally
        {
            Files.deleteIfExists(partial);
            if (!Files.exists(source(id))) Files.deleteIfExists(directory);
        }
    }

    private ServiceException tooLarge()
    {
        return new ServiceException("视频大小不能超过 " + maxBytes / (1024L * 1024L) + " MB");
    }

    private static void verifySeparate(Path media, Path profile)
    {
        if (media.startsWith(profile) || profile.startsWith(media))
            throw new IllegalStateException("学院视频目录须与 /profile 对应的公开目录分开");
    }

    static void removeDirectory(Path directory) throws IOException
    {
        if (!Files.exists(directory)) return;
        try (var entries = Files.walk(directory))
        {
            for (Path entry : entries.sorted(Comparator.reverseOrder()).toList())
                Files.deleteIfExists(entry);
        }
    }
}
