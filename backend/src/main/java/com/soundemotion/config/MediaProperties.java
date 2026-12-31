package com.soundemotion.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.media")
public record MediaProperties(String provider, String audioDir, String coverDir, String publicBaseUrl, Oss oss) {

    public MediaProperties {
        if (provider == null || provider.isBlank()) {
            provider = "local";
        }
        if (oss == null) {
            oss = new Oss(null, null, null, null, null, null);
        }
    }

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
