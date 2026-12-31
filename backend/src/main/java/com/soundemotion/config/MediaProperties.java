package com.soundemotion.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 媒体存储配置（对应 app.media.*）：支持本地磁盘（local）与阿里云 OSS（oss）两种模式切换。
 *
 * @param provider      存储提供方：local 或 oss（默认 local）
 * @param audioDir      本地模式音频目录（为空时自动探测 frontend/music 目录）
 * @param coverDir      本地模式封面目录
 * @param publicBaseUrl 对外拼接媒体 URL 的公共前缀（可空，默认相对路径 /media/...）
 * @param oss           OSS 专属参数子配置
 */
@ConfigurationProperties(prefix = "app.media")
public record MediaProperties(String provider, String audioDir, String coverDir, String publicBaseUrl, Oss oss) {

    /**
     * 紧凑构造器：补齐 provider 与 oss 子对象的默认值，避免业务代码中出现空指针。
     */
    public MediaProperties {
        if (provider == null || provider.isBlank()) {
            provider = "local";
        }
        if (oss == null) {
            oss = new Oss(null, null, null, null, null, null);
        }
    }

    /**
     * 阿里云 OSS 连接参数子配置（对应 app.media.oss.*）。
     *
     * @param endpoint        OSS 访问域名（如 https://oss-cn-beijing.aliyuncs.com）
     * @param bucket          Bucket 名称（当前项目为 online-music-web，私有读写）
     * @param accessKeyId     AccessKey ID
     * @param accessKeySecret AccessKey Secret
     * @param securityToken   STS 临时凭证安全令牌（使用长期 AK/SK 时留空）
     * @param keyPrefix       Bucket 内对象 Key 前缀（默认 sound-emotion，自动去除首尾斜杠）
     */
    public record Oss(String endpoint, String bucket, String accessKeyId, String accessKeySecret,
                      String securityToken, String keyPrefix) {
        public Oss {
            if (keyPrefix == null || keyPrefix.isBlank()) {
                keyPrefix = "sound-emotion";
            }
            keyPrefix = keyPrefix.replaceAll("^/+|/+$", "");
            if (keyPrefix.isEmpty()) {
                keyPrefix = "sound-emotion";
            }
        }
    }
}
