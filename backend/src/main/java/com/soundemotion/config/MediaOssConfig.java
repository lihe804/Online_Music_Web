package com.soundemotion.config;

import com.aliyun.oss.ClientConfiguration;
import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.common.auth.DefaultCredentialProvider;
import com.soundemotion.media.MediaSupport;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(prefix = "app.media", name = "provider", havingValue = "oss")
public class MediaOssConfig {

    @Bean(destroyMethod = "shutdown")
    public OSS ossClient(MediaProperties mediaProperties) {
        MediaProperties.Oss oss = mediaProperties.oss();
        if (isBlank(oss.endpoint()) || isBlank(oss.bucket()) || isBlank(oss.accessKeyId()) || isBlank(oss.accessKeySecret())) {
            throw new IllegalStateException(
                    "app.media.provider=oss 需要配置 OSS_ENDPOINT、OSS_BUCKET、OSS_ACCESS_KEY_ID、OSS_ACCESS_KEY_SECRET（或写入 backend/config/application-local.yml）");
        }
        String endpoint = MediaSupport.normalizedHttpsEndpoint(oss.endpoint());
        ClientConfiguration config = new ClientConfiguration();
        config.setConnectionTimeout(15_000);
        config.setSocketTimeout(120_000);
        config.setMaxConnections(100);

        DefaultCredentialProvider credentials = isBlank(oss.securityToken())
                ? new DefaultCredentialProvider(oss.accessKeyId(), oss.accessKeySecret())
                : new DefaultCredentialProvider(oss.accessKeyId(), oss.accessKeySecret(), oss.securityToken());
        return OSSClientBuilder.create()
                .endpoint(endpoint)
                .credentialsProvider(credentials)
                .clientConfiguration(config)
                .build();
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
