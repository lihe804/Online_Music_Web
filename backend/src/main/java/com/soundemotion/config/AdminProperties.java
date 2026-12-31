package com.soundemotion.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import com.soundemotion.runner.CatalogDataInitializer;

/**
 * 初始管理员账号配置（对应配置文件 app.admin.* 或环境变量 ADMIN_EMAIL / ADMIN_PASSWORD）。
 *
 * <p>只有当 email 和 password 都非空时，CatalogDataInitializer 才会在启动时自动创建管理员；
 * 默认留空则不创建，避免硬编码弱口令管理员进入生产环境。</p>
 */
@ConfigurationProperties(prefix = "app.admin")
public record AdminProperties(String email, String password, String displayName) {
}
