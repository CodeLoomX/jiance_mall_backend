package com.jiance.business.academy;

import com.jiance.business.academy.mapper.AcademyVideoMapper;
import com.jiance.common.exception.ServiceException;
import java.io.IOException;
import java.nio.file.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
class AcademyVideoWorker
{
    private static final Logger log = LoggerFactory.getLogger(AcademyVideoWorker.class);
    private final AcademyVideoMapper mapper;
    private final AcademyVideoFiles files;
    private final AcademyVideoTranscoder transcoder;

    AcademyVideoWorker(AcademyVideoMapper mapper, AcademyVideoFiles files, AcademyVideoTranscoder transcoder)
    {
        this.mapper = mapper;
        this.files = files;
        this.transcoder = transcoder;
    }

    @Bean
    static ThreadPoolTaskScheduler academyVideoScheduler()
    {
        var scheduler = new ThreadPoolTaskScheduler();
        scheduler.setThreadNamePrefix("academy-video-");
        return scheduler;
    }

    @Scheduled(fixedDelay = 3000, initialDelay = 3000, scheduler = "academyVideoScheduler")
    void processNext()
    {
        String id = mapper.nextAsset();
        if (id == null) return;
        String runId = AcademyVideoFiles.newId();
        if (mapper.claim(id, runId) != 1) return;
        Path output = files.output(id, runId);
        boolean keepOutput = false;
        try
        {
            int seconds = transcoder.encode(files.source(id), output, () -> renew(id, runId));
            // If the database response is lost, leave the result so a committed READY row stays playable.
            keepOutput = true;
            keepOutput = mapper.ready(id, runId, seconds) == 1;
        }
        catch (InterruptedException ex)
        {
            Thread.currentThread().interrupt();
        }
        catch (ServiceException ex)
        {
            log.warn("Academy video {}: {}", id, ex.getMessage());
            mapper.fail(id, runId, ex.getMessage());
        }
        catch (IOException ex)
        {
            log.warn("Academy video processing failed for {}", id, ex);
            mapper.fail(id, runId, "视频处理失败，请检查服务器存储后重试");
        }
        finally
        {
            if (!keepOutput) remove(output);
        }
    }

    private void renew(String id, String runId)
    {
        if (mapper.renew(id, runId) != 1) throw new IllegalStateException("视频任务已被其他工作进程领取");
    }

    @Scheduled(fixedDelay = 3600000, initialDelay = 60000, scheduler = "academyVideoScheduler")
    void cleanObsolete()
    {
        for (String id : mapper.obsoleteAssets())
        {
            if (remove(files.asset(id))) mapper.forgetObsolete(id);
        }
    }

    private boolean remove(Path path)
    {
        try
        {
            AcademyVideoFiles.removeDirectory(path);
            return true;
        }
        catch (IOException ex)
        {
            log.warn("Could not remove academy video files at {}", path, ex);
            return false;
        }
    }
}
