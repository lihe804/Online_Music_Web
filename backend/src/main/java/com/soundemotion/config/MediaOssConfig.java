package com.soundemotion.config;

import com.aliyun.oss.ClientConfiguration;
import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.common.auth.DefaultCredentialProvider;
import com.soundemotion.util.MediaSupport;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 阿里云 OSS 客户端配置类。
 *
 * <p>条件装配：仅当配置项 app.media.provider=oss 时才会实例化 OSS Bean（单元测试默认 local 不会连接真实 OSS）。
 * 当 Spring 容器关闭时，自动调用 {@link OSS#shutdown()} 释放底层 HTTP 连接池。</p>
 */
@Configuration
@ConditionalOnProperty(prefix = "app.media", name = "provider", havingValue = "oss")
public class MediaOssConfig {

    /**
     * 创建并配置阿里云 OSS SDK 客户端单例。
     *
     * @param mediaProperties 媒体配置（包含 endpoint、bucket、AK/SK 或 STS Token）
     * @return 初始化完成的 OSS 客户端
     * @throws IllegalStateException 缺少 endpoint/bucket/AK/SK 必要配置时抛出，阻止无效启动
     */
    @Bean(destroyMethod = "shutdown")
    public OSS ossClient(MediaProperties mediaProperties) {
        MediaProperties.Oss oss = mediaProperties.oss();
        if (isBlank(oss.endpoint()) || isBlank(oss.bucket()) || isBlank(oss.accessKeyId()) || isBlank(oss.accessKeySecret())) {
            throw new IllegalStateException(
                    "app.media.provider=oss 需要配置 OSS_ENDPOINT、OSS_BUCKET、OSS_ACCESS_KEY_ID、OSS_ACCESS_KEY_SECRET（或写入 backend/config/application-local.yml）");
        }
        // 统一补全 https:// 前缀并去掉末尾斜杠，避免 SDK 拼接 URL 出错
        String endpoint = MediaSupport.normalizedHttpsEndpoint(oss.endpoint());
        ClientConfiguration config = new ClientConfiguration();
        config.setConnectionTimeout(15_000);   // 建立 TCP 连接超时 15 秒
        config.setSocketTimeout(120_000);      // 读取数据流超时 120 秒（兼容大音频文件慢速流式拉取）
        config.setMaxConnections(100);         // 底层连接池最大并发连接数

        // 支持两种凭证模式：长期 AK/SK，或带临时安全令牌的 STS 凭证（oss.securityToken 非空时启用）
        DefaultCredentialProvider credentials = isBlank(oss.securityToken())
                ? new DefaultCredentialProvider(oss.accessKeyId(), oss.accessKeySecret())
                : new DefaultCredentialProvider(oss.accessKeyId(), oss.accessKeySecret(), oss.securityToken());
        return OSSClientBuilder.create()
                .endpoint(endpoint)
                .credentialsProvider(credentials)
                .clientConfiguration(config)
                .build();
    }

    /** 判断字符串是否为 null 或全空白。 */
    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
