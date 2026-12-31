package com.soundemotion.config;

import com.soundemotion.track.CatalogContent;
import com.soundemotion.track.CatalogContent.TrackSeed;
import com.soundemotion.track.TrackEntity;
import com.soundemotion.track.TrackRepository;
import com.soundemotion.user.UserEntity;
import com.soundemotion.user.UserRepository;
import com.soundemotion.user.UserRole;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriUtils;

@Component
@Order(1)
public class CatalogDataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(CatalogDataInitializer.class);

    private final TrackRepository trackRepository;
    private final UserRepository userRepository;
    private final CatalogContent catalogContent;
    private final MediaProperties mediaProperties;
    private final AdminProperties adminProperties;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbcTemplate;
    private final org.springframework.beans.factory.ObjectProvider<com.soundemotion.media.OssMediaSync> ossMediaSyncProvider;

    public CatalogDataInitializer(TrackRepository trackRepository, UserRepository userRepository,
                                  CatalogContent catalogContent, MediaProperties mediaProperties,
                                  AdminProperties adminProperties, PasswordEncoder passwordEncoder,
                                  JdbcTemplate jdbcTemplate,
                                  org.springframework.beans.factory.ObjectProvider<com.soundemotion.media.OssMediaSync> ossMediaSyncProvider) {
        this.trackRepository = trackRepository;
        this.userRepository = userRepository;
        this.catalogContent = catalogContent;
        this.mediaProperties = mediaProperties;
        this.adminProperties = adminProperties;
        this.passwordEncoder = passwordEncoder;
        this.jdbcTemplate = jdbcTemplate;
        this.ossMediaSyncProvider = ossMediaSyncProvider;
    }

    @Override
    public void run(String... args) {
        ensureCatalogColumns();
        seedTracks();
        seedAdminIfConfigured();
        com.soundemotion.media.OssMediaSync ossSync = ossMediaSyncProvider.getIfAvailable();
        if (ossSync != null) {
            ossSync.sync();
        }
    }

    private void ensureCatalogColumns() {
        // 兼容已存在的 H2/MySQL 数据库：MySQL 不支持 ADD COLUMN IF NOT EXISTS，统一先查 information_schema。
        addColumnIfMissing("album", "VARCHAR(200)");
        addColumnIfMissing("release_year", "INTEGER");
        addColumnIfMissing("instrumental", "BOOLEAN DEFAULT FALSE");
        addColumnIfMissing("lyrics", "TEXT");
        addColumnIfMissing("lyric_translation", "TEXT");
    }

    private void addColumnIfMissing(String columnName, String definition) {
        Boolean exists = jdbcTemplate.execute((org.springframework.jdbc.core.ConnectionCallback<Boolean>) connection -> {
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

    private String readClasspathText(String path) {
        org.springframework.core.io.ClassPathResource resource = new org.springframework.core.io.ClassPathResource(path);
        if (!resource.exists()) {
            return null;
        }
        try (java.io.InputStream input = resource.getInputStream()) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (java.io.IOException ex) {
            throw new IllegalStateException("读取歌词资源失败: " + path, ex);
        }
    }

    private void seedTracks() {
        String baseUrl = mediaProperties.publicBaseUrl() == null ? "" : mediaProperties.publicBaseUrl().trim();
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        Instant publishedAt = Instant.parse(catalogContent.publishedAt());

        for (TrackSeed seed : catalogContent.tracks()) {
            TrackEntity incoming = new TrackEntity();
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

            TrackEntity target = trackRepository.findById(seed.id()).orElseGet(() -> {
                TrackEntity created = new TrackEntity();
                created.setId(seed.id());
                created.setCommentCount(0L);
                created.setPublished(true);
                return created;
            });
            target.updateCatalogFields(incoming);
            trackRepository.save(target);
        }
        log.info("已同步 {} 首策展作品", catalogContent.tracks().size());
    }

    private void seedAdminIfConfigured() {
        String email = adminProperties.email();
        String password = adminProperties.password();
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            return;
        }
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        var existing = userRepository.findByEmail(normalizedEmail);
        if (existing.isPresent()) {
            if (existing.get().getRole() == UserRole.ADMIN) {
                log.info("管理员账户已存在: userId={}", existing.get().getId());
            } else {
                log.warn("ADMIN_EMAIL 已被普通用户占用，未自动提升权限；请更换 ADMIN_EMAIL");
            }
            return;
        }
        UserEntity created = new UserEntity(
                "usr_" + UUID.randomUUID().toString().replace("-", "").substring(0, 20),
                normalizedEmail,
                adminProperties.displayName() == null || adminProperties.displayName().isBlank()
                        ? "策展管理员" : adminProperties.displayName().trim(),
                passwordEncoder.encode(password),
                UserRole.ADMIN,
                Instant.now().truncatedTo(ChronoUnit.MILLIS)
        );
        userRepository.save(created);
        log.info("已根据环境变量创建管理员账户: userId={}", created.getId());
    }
}
