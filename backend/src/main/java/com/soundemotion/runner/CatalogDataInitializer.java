package com.soundemotion.runner;

import com.soundemotion.media.OssMediaSync;
import com.soundemotion.config.CatalogContent;
import com.soundemotion.config.CatalogContent.TrackSeed;
import com.soundemotion.model.entity.TrackDO;
import com.soundemotion.dao.TrackMapper;
import com.soundemotion.model.entity.UserDO;
import com.soundemotion.dao.UserMapper;
import com.soundemotion.model.enums.UserRoleEnum;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriUtils;
import com.soundemotion.config.AdminProperties;
import com.soundemotion.config.MediaProperties;

/**
 * 启动数据初始化器（Spring Boot 启动完成后自动执行一次 CommandLineRunner.run）。
 *
 * <p>启动时按顺序完成 4 件事：
 * 1. 检查并补齐 tracks 表可能缺失的新增列（如 instrumental、lyrics 等）；
 * 2. 将种子曲目目录元数据与歌词同步到数据库（通过 MyBatis Mapper，且绝不覆盖评论数和发布状态）；
 * 3. 若环境变量配置了 ADMIN_EMAIL/ADMIN_PASSWORD，创建初始管理员账号；
 * 4. 若使用 OSS 存储，将本地音频/封面上传同步到私有 OSS 桶（由 OssMediaSync 负责）。</p>
 */
@Component
@Order(1)
public class CatalogDataInitializer implements CommandLineRunner {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(CatalogDataInitializer.class);

    private final TrackMapper trackMapper;
    private final UserMapper userMapper;
    private final CatalogContent catalogContent;
    private final MediaProperties mediaProperties;
    private final AdminProperties adminProperties;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbcTemplate;
    private final ObjectProvider<OssMediaSync> ossMediaSyncProvider;

    /**
     * 构造初始化器。
     *
     * @param trackMapper     曲目 MyBatis Mapper
     * @param userMapper      用户 MyBatis Mapper
     * @param catalogContent      种子配置内容（已从 seed/tracks.json 加载）
     * @param mediaProperties     媒体存储配置（用于拼接媒体 URL 及判断 OSS 模式）
     * @param adminProperties     初始管理员配置
     * @param passwordEncoder     密码加密器（BCrypt）
     * @param jdbcTemplate        Spring JDBC 工具（用于元数据探测与补列 DDL）
     * @param ossMediaSyncProvider OSS 同步器可选提供者（非 OSS 模式下容器中不存在该 Bean，避免强依赖报错）
     */
    public CatalogDataInitializer(TrackMapper trackMapper, UserMapper userMapper,
                                  CatalogContent catalogContent, MediaProperties mediaProperties,
                                  AdminProperties adminProperties, PasswordEncoder passwordEncoder,
                                  JdbcTemplate jdbcTemplate,
                                  ObjectProvider<OssMediaSync> ossMediaSyncProvider) {
        this.trackMapper = trackMapper;
        this.userMapper = userMapper;
        this.catalogContent = catalogContent;
        this.mediaProperties = mediaProperties;
        this.adminProperties = adminProperties;
        this.passwordEncoder = passwordEncoder;
        this.jdbcTemplate = jdbcTemplate;
        this.ossMediaSyncProvider = ossMediaSyncProvider;
    }

    /**
     * Spring Boot 启动回调入口，按固定顺序执行上述初始化步骤。
     *
     * @param args 应用启动命令行参数
     */
    @Override
    public void run(String... args) {
        ensureCatalogColumns();
        seedTracks();
        seedAdminIfConfigured();
        OssMediaSync ossSync = ossMediaSyncProvider.getIfAvailable();
        if (ossSync != null) {
            ossSync.sync();
        }
    }

    /**
     * 补齐老库可能缺少的曲目列。因为 MySQL 不支持 ADD COLUMN IF NOT EXISTS 语法，这里先查元数据再决定执行 DDL。
     */
    private void ensureCatalogColumns() {
        // 兼容已存在的 H2/MySQL 数据库：MySQL 不支持 ADD COLUMN IF NOT EXISTS，统一先查 information_schema。
        addColumnIfMissing("album", "VARCHAR(200)");
        addColumnIfMissing("release_year", "INTEGER");
        addColumnIfMissing("instrumental", "BOOLEAN DEFAULT FALSE");
        addColumnIfMissing("lyrics", "TEXT");
        addColumnIfMissing("lyric_translation", "TEXT");
    }

    /**
     * 通过 JDBC DatabaseMetaData 检查指定列是否已存在，不存在则执行 ALTER TABLE 添加列。
     *
     * @param columnName 列名
     * @param definition 列类型与默认值定义（如 "VARCHAR(200)"）
     */
    private void addColumnIfMissing(String columnName, String definition) {
        Boolean exists = jdbcTemplate.execute((ConnectionCallback<Boolean>) connection -> {
            String schema = null;
            try {
                schema = connection.getSchema();
            } catch (java.sql.SQLException ignored) {
                // 部分驱动不支持 getSchema，getColumns 会忽略 null schema。
            }
            String catalog = connection.getCatalog();
            String[] tableCandidates = {"tracks", "TRACKS"};
            for (String table : tableCandidates) {
                try (java.sql.ResultSet rs = connection.getMetaData().getColumns(catalog, schema, table, null)) {
                    while (rs.next()) {
                        String name = rs.getString("COLUMN_NAME");
                        if (name != null && name.equalsIgnoreCase(columnName)) {
                            return true;
                        }
                    }
                }
            }
            return false;
        });
        if (!Boolean.TRUE.equals(exists)) {
            jdbcTemplate.execute("ALTER TABLE tracks ADD COLUMN " + columnName + " " + definition);
        }
    }

    /**
     * 从 classpath 读取 UTF-8 文本资源（用于读取种子歌词 .lrc 文件）。
     *
     * @param path classpath 相对路径
     * @return 文本内容；资源不存在时返回 null（纯音乐或未找到歌词即存 NULL）
     */
    private String readClasspathText(String path) {
        ClassPathResource resource = new ClassPathResource(path);
        if (!resource.exists()) {
            return null;
        }
        try (java.io.InputStream input = resource.getInputStream()) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (java.io.IOException ex) {
            throw new IllegalStateException("读取歌词资源失败: " + path, ex);
        }
    }

    /**
     * 将种子曲目元数据与歌词同步入库：
     * - 不存在该 ID 时执行 INSERT，并初始化 commentCount=0、published=true；
     * - 已存在时执行 UPDATE（TrackMapper.xml 中的 updateCatalog 只更新目录和歌词列，不动 comment_count 和 published）。
     *
     * <p>因此用户在前端发评论积累的 comment_count、以及运营手动下架的作品，在重启后端时都不会被种子覆盖。</p>
     */
    private void seedTracks() {
        String baseUrl = mediaProperties.publicBaseUrl() == null ? "" : mediaProperties.publicBaseUrl().trim();
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        Instant publishedAt = Instant.parse(catalogContent.publishedAt());

        for (TrackSeed seed : catalogContent.tracks()) {
            TrackDO incoming = new TrackDO();
            incoming.setId(seed.id());
            incoming.setSlug(seed.slug());
            incoming.setTitle(seed.title());
            incoming.setSubtitle(seed.subtitle());
            incoming.setArtistId(seed.artist().id());
            incoming.setArtistName(seed.artist().name());
            incoming.setAlbum(seed.album());
            incoming.setReleaseYear(seed.releaseYear());
            incoming.setInstrumental(seed.instrumental());
            incoming.setLyrics(seed.instrumental() ? null : readClasspathText("seed/lyrics/" + seed.slug() + ".lrc"));
            incoming.setLyricTranslation(seed.instrumental() ? null : readClasspathText("seed/lyrics/" + seed.slug() + ".zh.lrc"));
            incoming.setAudioUrl(baseUrl + "/media/audio/" + UriUtils.encodePathSegment(seed.audioFile(), StandardCharsets.UTF_8));
            incoming.setCoverUrl(baseUrl + "/media/covers/" + UriUtils.encodePathSegment(seed.coverFile(), StandardCharsets.UTF_8));
            incoming.setDuration(seed.duration());
            incoming.setGenres(seed.genres());
            incoming.setMoods(seed.moods());
            incoming.setFeaturedOrder(seed.featuredOrder());
            incoming.setAccentColor(seed.visual().accentColor());
            incoming.setSecondaryColor(seed.visual().secondaryColor());
            incoming.setSurfaceColor(seed.visual().surfaceColor());
            incoming.setEffect(seed.visual().effect());
            incoming.setDescription(seed.description());
            incoming.setStatement(seed.statement());
            incoming.setCredits(seed.credits());
            incoming.setReleaseDate(seed.releaseDate() == null || seed.releaseDate().isBlank() ? null : LocalDate.parse(seed.releaseDate()));
            incoming.setWaveformPeaks(seed.waveformPeaks());
            incoming.setPublishedAt(publishedAt);

            // MyBatis 显式区分插入与更新：更新时只更新目录元数据列，不覆盖评论数 comment_count 与发布状态 published
            if (trackMapper.findById(seed.id()).isPresent()) {
                trackMapper.updateCatalog(incoming);
            } else {
                incoming.setCommentCount(0L);
                incoming.setPublished(true);
                trackMapper.insert(incoming);
            }
        }
        log.info("已同步 {} 首策展作品", catalogContent.tracks().size());
    }

    /**
     * 按配置创建初始管理员账号（邮箱忽略大小写；若邮箱已被普通用户占用则只打印警告，绝不越权覆盖已有账号）。
     */
    private void seedAdminIfConfigured() {
        String email = adminProperties.email();
        String password = adminProperties.password();
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            return;
        }
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        var existing = userMapper.findByEmail(normalizedEmail);
        if (existing.isPresent()) {
            if (existing.get().getRole() == UserRoleEnum.ADMIN) {
                log.info("管理员账户已存在: userId={}", existing.get().getId());
            } else {
                log.warn("ADMIN_EMAIL 已被普通用户占用，未自动提升权限；请更换 ADMIN_EMAIL");
            }
            return;
        }
        UserDO created = new UserDO(
                "usr_" + UUID.randomUUID().toString().replace("-", "").substring(0, 20),
                normalizedEmail,
                adminProperties.displayName() == null || adminProperties.displayName().isBlank()
                        ? "策展管理员" : adminProperties.displayName().trim(),
                passwordEncoder.encode(password),
                UserRoleEnum.ADMIN,
                Instant.now().truncatedTo(ChronoUnit.MILLIS)
        );
        userMapper.insert(created);
        log.info("已根据环境变量创建管理员账户: userId={}", created.getId());
    }
}
