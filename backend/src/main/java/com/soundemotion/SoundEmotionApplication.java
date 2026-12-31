package com.soundemotion;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.mybatis.spring.annotation.MapperScan;

/**
 * 「Sound Emotion · 声绪」后端服务启动入口。
 *
 * <p>说明：排除 Spring Security 默认的 {@link UserDetailsServiceAutoConfiguration}，
 * 是因为本项目使用自定义 Session 认证体系（由 SecurityConfig 与 AuthController 显式配置）；
 * 开启 {@link ConfigurationPropertiesScan} 自动注册 app.* 配置属性类，并通过 {@code @MapperScan} 显式扫描 com.soundemotion.dao 下的 MyBatis Mapper。</p>
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@ConfigurationPropertiesScan
@MapperScan("com.soundemotion.dao")
public class SoundEmotionApplication {

    /**
     * Java 程序主入口，启动 Spring Boot 内嵌 Tomcat 并初始化全部 Bean。
     *
     * @param args 命令行启动参数（如 --server.port=8080）
     */
    public static void main(String[] args) {
        SpringApplication.run(SoundEmotionApplication.class, args);
    }
}
