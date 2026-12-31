package com.soundemotion.media;

import com.aliyun.oss.OSS;
import com.aliyun.oss.model.ObjectMetadata;
import com.soundemotion.config.MediaProperties;
import com.soundemotion.track.CatalogContent;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.media", name = "provider", havingValue = "oss")
public class OssMediaSync {

    private static final Logger log = LoggerFactory.getLogger(OssMediaSync.class);

    private final OSS ossClient;
    private final MediaProperties mediaProperties;
    private final CatalogContent catalogContent;

    public OssMediaSync(OSS ossClient, MediaProperties mediaProperties, CatalogContent catalogContent) {
        this.ossClient = ossClient;
        this.mediaProperties = mediaProperties;
        this.catalogContent = catalogContent;
    }

    public void sync() {
        String bucket = mediaProperties.oss().bucket();
        String prefix = mediaProperties.oss().keyPrefix();
        Path audioDir = MediaSupport.resolveLocalDir(mediaProperties.audioDir());
        Path coverDir = MediaSupport.resolveLocalDir(mediaProperties.coverDir());

        List<Callable<Boolean>> tasks = new ArrayList<>();
        for (CatalogContent.TrackSeed track : catalogContent.tracks()) {
            tasks.add(() -> uploadIfMissing(audioDir.resolve(track.audioFile()),
                    prefix + "/audio/" + track.audioFile(), bucket, "audio/mpeg"));
            tasks.add(() -> uploadIfMissing(coverDir.resolve(track.coverFile()),
                    prefix + "/covers/" + track.coverFile(), bucket, MediaSupport.contentTypeOf(track.coverFile())));
        }

        int uploaded = 0;
        int skipped = 0;
        ExecutorService pool = Executors.newFixedThreadPool(4, runnable -> {
            Thread t = new Thread(runnable, "oss-media-sync");
            t.setDaemon(true);
            return t;
        });
        try {
            List<Future<Boolean>> futures = pool.invokeAll(tasks);
            for (Future<Boolean> future : futures) {
                if (Boolean.TRUE.equals(future.get())) {
                    uploaded++;
                } else {
                    skipped++;
                }
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("OSS 媒体同步被中断", ex);
        } catch (Exception ex) {
            Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
            throw new IllegalStateException("OSS 媒体同步失败: " + cause.getMessage(), cause);
        } finally {
            pool.shutdownNow();
        }
        log.info("OSS 媒体同步完成：bucket={} 前缀={} 新上传={} 个，复用已存在对象={} 个", bucket, prefix, uploaded, skipped);
    }

    private boolean uploadIfMissing(Path localFile, String key, String bucket, String contentType) {
        try {
            if (!Files.isRegularFile(localFile)) {
                throw new IllegalStateException("本地媒体文件不存在: " + localFile);
            }
            long size = Files.size(localFile);
            if (ossClient.doesObjectExist(bucket, key)) {
                long remoteSize = ossClient.getObjectMetadata(bucket, key).getContentLength();
                if (remoteSize == size) {
                    return false;
                }
            }
            ObjectMetadata metadata = new ObjectMetadata();
            metadata.setContentLength(size);
            metadata.setContentType(contentType);
            metadata.setCacheControl("public, max-age=604800");
            long start = System.currentTimeMillis();
            try (InputStream input = Files.newInputStream(localFile)) {
                ossClient.putObject(bucket, key, input, metadata);
            }
            long elapsed = System.currentTimeMillis() - start;
            log.info("已上传 OSS 对象: {} ({} MB, {} ms)", key, String.format(java.util.Locale.ROOT, "%.2f", size / 1048576.0), elapsed);
            return true;
        } catch (IOException | RuntimeException ex) {
            throw new IllegalStateException("上传失败 key=" + key + " 原因=" + ex.getMessage(), ex);
        }
    }
}


