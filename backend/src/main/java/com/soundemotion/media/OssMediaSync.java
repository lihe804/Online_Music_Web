package com.soundemotion.media;

import com.aliyun.oss.OSS;
import com.aliyun.oss.model.ObjectMetadata;
import com.soundemotion.config.MediaProperties;
import com.soundemotion.config.CatalogContent;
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
import com.soundemotion.util.MediaSupport;

/**
 * OSS 媒体文件初始化同步器：后端启动时将本地 10 首音频与封面图片上传到你的私有 OSS Bucket。
 *
 * <p>幂等性设计：上传前会先检查云端对象是否存在且字节大小一致，若已存在则直接跳过复用，
 * 避免每次重启都重复上传约几百 MB 的音频（省流量、启动快）。</p>
 */
@Component
@ConditionalOnProperty(prefix = "app.media", name = "provider", havingValue = "oss")
public class OssMediaSync {

    private static final Logger log = LoggerFactory.getLogger(OssMediaSync.class);

    private final OSS ossClient;
    private final MediaProperties mediaProperties;
    private final CatalogContent catalogContent;

    /**
     * 构造 OSS 媒体同步器。
     */
    public OssMediaSync(OSS ossClient, MediaProperties mediaProperties, CatalogContent catalogContent) {
        this.ossClient = ossClient;
        this.mediaProperties = mediaProperties;
        this.catalogContent = catalogContent;
    }

    /**
     * 使用 4 个守护线程并发检查并上传全部曲目音频与封面（20 个文件），同步阻塞至全部任务完成。
     *
     * @throws IllegalStateException 任一本地文件缺失、上传失败或任务中断时抛出，防止带残缺媒体启动
     */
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

    /**
     * 上传单个文件（若云端不存在或文件大小发生变化）。
     *
     * @param localFile   本地磁盘文件路径
     * @param key         OSS 对象 Key（如 sound-emotion/audio/xxx.mp3）
     * @param bucket      Bucket 名称
     * @param contentType 写入对象的 Content-Type 元信息
     * @return true 表示本次执行了新上传；false 表示云端已存在相同大小文件而跳过
     */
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
