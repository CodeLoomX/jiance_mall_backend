package com.jiance.business.academy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jiance.common.exception.ServiceException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
class AcademyVideoTranscoder
{
    private final ObjectMapper json;
    private final String ffmpeg;
    private final String ffprobe;
    private final int maxSeconds;

    AcademyVideoTranscoder(ObjectMapper json,
                           @Value("${jiance.academy-video.ffmpeg:${JIANCE_VIDEO_FFMPEG:ffmpeg}}") String ffmpeg,
                           @Value("${jiance.academy-video.ffprobe:${JIANCE_VIDEO_FFPROBE:ffprobe}}") String ffprobe,
                           @Value("${jiance.academy-video.max-duration-seconds:${JIANCE_VIDEO_MAX_DURATION_SECONDS:600}}") int maxSeconds)
    {
        this.json = json;
        this.ffmpeg = ffmpeg;
        this.ffprobe = ffprobe;
        this.maxSeconds = maxSeconds;
    }

    int encode(Path source, Path output, Runnable heartbeat) throws IOException, InterruptedException
    {
        Files.createDirectories(output);
        Path probe = output.resolve("probe.json");
        run(ffprobe, List.of("-f", "mov", "-select_streams", "V:0", "-show_entries", "format=duration:stream=index",
                "-of", "json", source.toString()), output, probe, Duration.ofSeconds(30), heartbeat,
                "无法读取视频，请上传有效的 MP4 或 MOV");
        var metadata = json.readTree(probe.toFile());
        double duration = metadata.path("format").path("duration").asDouble(0);
        if (metadata.path("streams").isEmpty() || !Double.isFinite(duration) || duration <= 0)
            throw new ServiceException("文件没有可播放的视频画面");
        if (duration > maxSeconds) throw new ServiceException("视频时长不能超过 " + maxSeconds + " 秒");

        String scale = "scale=w='min(iw,if(gte(iw,ih),1280,720))':h='min(ih,if(gte(iw,ih),720,1280))'"
                + ":force_original_aspect_ratio=decrease:force_divisible_by=2";
        run(ffmpeg, List.of("-f", "mov", "-i", source.toString(), "-map", "0:V:0", "-map", "0:a:0?",
                "-vf", scale, "-fpsmax", "30", "-pix_fmt", "yuv420p", "-c:v", "libx264", "-threads", "2",
                "-preset", "veryfast", "-crf", "23", "-maxrate", "2M", "-bufsize", "4M",
                "-force_key_frames", "expr:gte(t,n_forced*6)", "-c:a", "aac", "-b:a", "96k", "-ac", "2",
                "-map_metadata", "-1", "-map_chapters", "-1", "-movflags", "+faststart", "video.mp4"),
                output, null, Duration.ofMinutes(30), heartbeat, "视频转码失败，请检查源文件后重试");
        run(ffmpeg, List.of("-i", "video.mp4", "-c", "copy", "-f", "hls", "-hls_time", "6",
                "-hls_playlist_type", "vod", "-hls_flags", "independent_segments",
                "-hls_segment_filename", "segment_%05d.ts", "index.m3u8"),
                output, null, Duration.ofMinutes(3), heartbeat, "视频切片失败，请重试");
        run(ffmpeg, List.of("-i", "video.mp4", "-frames:v", "1", "-vf",
                "scale='min(640,iw)':-2", "-update", "1", "cover.jpg"),
                output, null, Duration.ofMinutes(1), heartbeat, "视频封面生成失败，请重试");
        verifyOutput(output);
        Files.deleteIfExists(probe);
        Files.deleteIfExists(output.resolve("ffmpeg.log"));
        return (int) Math.ceil(duration);
    }

    private static void verifyOutput(Path output) throws IOException
    {
        var lines = Files.readAllLines(output.resolve("index.m3u8"));
        var segments = lines.stream().filter(line -> !line.startsWith("#") && !line.isBlank()).toList();
        if (!lines.contains("#EXT-X-ENDLIST") || segments.isEmpty())
            throw new ServiceException("视频播放清单不完整，请重试");
        for (String segment : segments)
        {
            if (!AcademyVideoFiles.isSegment(segment) || Files.size(output.resolve(segment)) == 0)
                throw new ServiceException("视频切片不完整，请重试");
        }
        if (Files.size(output.resolve("video.mp4")) == 0 || Files.size(output.resolve("cover.jpg")) == 0)
            throw new ServiceException("视频播放文件不完整，请重试");
    }

    private static void run(String executable, List<String> args, Path directory, Path stdout, Duration timeout,
                            Runnable heartbeat, String failure) throws IOException, InterruptedException
    {
        ArrayList<String> command = new ArrayList<>();
        command.add(executable);
        command.addAll(List.of("-v", "error", "-protocol_whitelist", "file"));
        command.addAll(args);
        Process process;
        try
        {
            process = new ProcessBuilder(command).directory(directory.toFile())
                    .redirectError(ProcessBuilder.Redirect.appendTo(directory.resolve("ffmpeg.log").toFile()))
                    .redirectOutput(stdout == null ? ProcessBuilder.Redirect.DISCARD : ProcessBuilder.Redirect.to(stdout.toFile()))
                    .start();
        }
        catch (IOException ex)
        {
            throw new ServiceException("无法启动视频处理程序，请检查服务器 FFmpeg 和 FFprobe")
                    .setDetailMessage(ex.toString());
        }
        try
        {
            process.getOutputStream().close();
            long deadline = System.nanoTime() + timeout.toNanos();
            while (!process.waitFor(5, TimeUnit.SECONDS))
            {
                if (System.nanoTime() >= deadline) throw new ServiceException("视频处理超时，请重试");
                heartbeat.run();
            }
            if (process.exitValue() != 0) throw new ServiceException(failure);
        }
        finally
        {
            if (process.isAlive())
            {
                process.destroyForcibly();
                process.waitFor(5, TimeUnit.SECONDS);
            }
        }
    }
}
