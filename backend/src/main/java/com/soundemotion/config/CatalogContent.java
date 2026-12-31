package com.soundemotion.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.soundemotion.model.vo.HeroVO;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import com.soundemotion.dao.TrackMapper;
import com.soundemotion.model.entity.Credit;
import com.soundemotion.runner.CatalogDataInitializer;

/**
 * 曲库初始种子内容加载器：在应用启动时从 classpath 下的 seed/tracks.json 读取一次并常驻内存。
 *
 * <p>定位说明：本类只负责“首次建库/启动同步种子数据”（供 CatalogDataInitializer 写库）
 * 以及提供首页策展文案 hero；接口运行时查询的歌曲列表全部来自 MySQL（TrackMapper），不是写死返回。</p>
 */
@Component
public class CatalogContent {

    /** 首页首屏文案（eyebrow/title/description） */
    private final HeroVO hero;
    /** 种子数据的策展发布日期字符串 */
    private final String publishedAt;
    /** 种子曲目列表（不可变副本） */
    private final List<TrackSeed> tracks;

    /**
     * 构造时立即读取并解析 classpath:seed/tracks.json。
     *
     * @param objectMapper Jackson JSON 序列化/反序列化器
     * @throws IllegalStateException 种子文件缺失、JSON 格式错误或为空时抛出，阻止带脏数据启动
     */
    public CatalogContent(ObjectMapper objectMapper) {
        try (InputStream input = new ClassPathResource("seed/tracks.json").getInputStream()) {
            SeedFile seed = objectMapper.readValue(input, SeedFile.class);
            this.hero = seed.hero();
            this.publishedAt = seed.publishedAt();
            this.tracks = List.copyOf(seed.tracks());
        } catch (IOException | NullPointerException ex) {
            throw new IllegalStateException("无法加载作品种子数据 seed/tracks.json", ex);
        }
    }

    /**
     * 获取首页首屏策展文案。
     *
     * @return hero 文案对象
     */
    public HeroVO hero() {
        return hero;
    }

    /**
     * 获取种子文件声明的策展发布日期。
     *
     * @return 发布日期字符串
     */
    public String publishedAt() {
        return publishedAt;
    }

    /**
     * 获取种子曲目列表。
     *
     * @return 不可变的 TrackSeed 列表
     */
    public List<TrackSeed> tracks() {
        return tracks;
    }

    /**
     * tracks.json 根节点结构映射。
     */
    public record SeedFile(HeroVO hero, String publishedAt, List<TrackSeed> tracks) {
    }

    /**
     * 单首曲目的种子字段定义（与 tracks.json 中的字段一一对应）。
     */
    public record TrackSeed(
            String id,
            String slug,
            String title,
            String subtitle,
            boolean instrumental,
            ArtistSeed artist,
            String album,
            Integer releaseYear,
            String audioFile,
            String coverFile,
            int duration,
            List<String> genres,
            List<String> moods,
            int featuredOrder,
            VisualSeed visual,
            String description,
            String statement,
            List<Credit> credits,
            String releaseDate,
            List<Double> waveformPeaks
    ) {
    }

    /** 种子中的艺术家信息。 */
    public record ArtistSeed(String id, String name) {
    }

    /** 种子中的视觉配色与氛围特效参数（前端用于封面光晕与主题色）。 */
    public record VisualSeed(String accentColor, String secondaryColor, String surfaceColor, String effect) {
    }
}
