package com.soundemotion.model.entity;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import com.soundemotion.dao.TrackMapper;
import com.soundemotion.mybatis.typehandler.CreditListJsonTypeHandler;
import com.soundemotion.mybatis.typehandler.StringListJsonTypeHandler;

/**
 * 曲目实体（对应数据库表 tracks 的一行记录）。
 *
 * <p>纯 POJO，不使用 JPA 注解；列表字段（genres/moods/credits/waveformPeaks）通过
 * MyBatis 自定义 TypeHandler 与数据库 *_json 列互相转换，见 {@code mapper/TrackMapper.xml}。</p>
 */
public class TrackDO {

    /** 曲目主键（例如 trk_lemon） */
    private String id;

    /** 详情页与歌词接口使用的 URL 友好标识（全局唯一，例如 lemon） */
    private String slug;

    /** 歌曲名称 */
    private String title;

    /** 副标题或原曲名（可为空） */
    private String subtitle;

    /** 艺人 ID */
    private String artistId;

    /** 艺人名称 */
    private String artistName;

    /** 专辑名称（可为空） */
    private String album;

    /** 发行年份（可为空） */
    private Integer releaseYear;

    /** 是否纯音乐：true 表示纯音乐（不存歌词，前端显示“纯音乐 · 请欣赏”） */
    private boolean instrumental;

    /** 人声歌曲日文/中文 LRC 歌词原文（纯音乐为 null） */
    private String lyrics;

    /** 人声歌曲中文翻译 LRC（可为空，纯音乐为 null） */
    private String lyricTranslation;

    /** 封面访问地址（后端 /media/covers/... 代理地址） */
    private String coverUrl;

    /** 音频访问地址（后端 /media/audio/... 代理地址） */
    private String audioUrl;

    /** 音频时长，单位秒（对应列 duration_seconds） */
    private int duration;

    /** 风格标签列表（存入 genres_json 列，由 StringListJsonTypeHandler 转换） */
    private List<String> genres;

    /** 情绪/场景标签列表（存入 moods_json 列，由 StringListJsonTypeHandler 转换） */
    private List<String> moods;

    /** 首页与列表人工策展排序值（从 1 开始，全局唯一） */
    private int featuredOrder;

    /** 主视觉主题色（#RRGGBB） */
    private String accentColor;

    /** 辅助视觉色（#RRGGBB） */
    private String secondaryColor;

    /** 背景底色（#RRGGBB） */
    private String surfaceColor;

    /** 视觉动效类型（waves / spectrum / orbit / particles） */
    private String effect;

    /** 当前可见评论数冗余字段（发表/删除评论时在同一事务内增减） */
    private long commentCount;

    /** 作品简介文案 */
    private String description;

    /** 创作阐述/策展说明（可为空） */
    private String statement;

    /** 制作人员列表（存入 credits_json 列，由 CreditListJsonTypeHandler 转换） */
    private List<Credit> credits;

    /** 具体发行日期（只知年份时为 null） */
    private LocalDate releaseDate;

    /** 归一化波形峰值列表 0–1（存入 waveform_peaks_json 列，可为 null） */
    private List<Double> waveformPeaks;

    /** 发布时间（UTC） */
    private Instant publishedAt;

    /** 是否对外发布（false 时列表/详情/歌词接口均不可见） */
    private boolean published = true;

    /**
     * MyBatis 反射实例化用的无参构造方法。
     */
    public TrackDO() {
    }

    /** @return 曲目主键 */
    public String getId() {
        return id;
    }

    /** @param id 曲目主键 */
    public void setId(String id) {
        this.id = id;
    }

    /** @return 作品 slug */
    public String getSlug() {
        return slug;
    }

    /** @param slug 作品 slug */
    public void setSlug(String slug) {
        this.slug = slug;
    }

    /** @return 歌曲名称 */
    public String getTitle() {
        return title;
    }

    /** @param title 歌曲名称 */
    public void setTitle(String title) {
        this.title = title;
    }

    /** @return 副标题 */
    public String getSubtitle() {
        return subtitle;
    }

    /** @param subtitle 副标题 */
    public void setSubtitle(String subtitle) {
        this.subtitle = subtitle;
    }

    /** @return 艺人 ID */
    public String getArtistId() {
        return artistId;
    }

    /** @param artistId 艺人 ID */
    public void setArtistId(String artistId) {
        this.artistId = artistId;
    }

    /** @return 艺人名称 */
    public String getArtistName() {
        return artistName;
    }

    /** @param artistName 艺人名称 */
    public void setArtistName(String artistName) {
        this.artistName = artistName;
    }

    /** @return 专辑名称 */
    public String getAlbum() {
        return album;
    }

    /** @param album 专辑名称 */
    public void setAlbum(String album) {
        this.album = album;
    }

    /** @return 发行年份 */
    public Integer getReleaseYear() {
        return releaseYear;
    }

    /** @param releaseYear 发行年份 */
    public void setReleaseYear(Integer releaseYear) {
        this.releaseYear = releaseYear;
    }

    /** @return 是否纯音乐 */
    public boolean isInstrumental() {
        return instrumental;
    }

    /** @param instrumental 是否纯音乐 */
    public void setInstrumental(boolean instrumental) {
        this.instrumental = instrumental;
    }

    /** @return 歌词原文 LRC */
    public String getLyrics() {
        return lyrics;
    }

    /** @param lyrics 歌词原文 LRC */
    public void setLyrics(String lyrics) {
        this.lyrics = lyrics;
    }

    /** @return 歌词中文翻译 LRC */
    public String getLyricTranslation() {
        return lyricTranslation;
    }

    /** @param lyricTranslation 歌词中文翻译 LRC */
    public void setLyricTranslation(String lyricTranslation) {
        this.lyricTranslation = lyricTranslation;
    }

    /** @return 封面访问地址 */
    public String getCoverUrl() {
        return coverUrl;
    }

    /** @param coverUrl 封面访问地址 */
    public void setCoverUrl(String coverUrl) {
        this.coverUrl = coverUrl;
    }

    /** @return 音频访问地址 */
    public String getAudioUrl() {
        return audioUrl;
    }

    /** @param audioUrl 音频访问地址 */
    public void setAudioUrl(String audioUrl) {
        this.audioUrl = audioUrl;
    }

    /** @return 音频时长（秒） */
    public int getDuration() {
        return duration;
    }

    /** @param duration 音频时长（秒） */
    public void setDuration(int duration) {
        this.duration = duration;
    }

    /** @return 风格标签列表 */
    public List<String> getGenres() {
        return genres;
    }

    /** @param genres 风格标签列表 */
    public void setGenres(List<String> genres) {
        this.genres = genres;
    }

    /** @return 情绪标签列表 */
    public List<String> getMoods() {
        return moods;
    }

    /** @param moods 情绪标签列表 */
    public void setMoods(List<String> moods) {
        this.moods = moods;
    }

    /** @return 策展排序值 */
    public int getFeaturedOrder() {
        return featuredOrder;
    }

    /** @param featuredOrder 策展排序值 */
    public void setFeaturedOrder(int featuredOrder) {
        this.featuredOrder = featuredOrder;
    }

    /** @return 主视觉主题色 */
    public String getAccentColor() {
        return accentColor;
    }

    /** @param accentColor 主视觉主题色 */
    public void setAccentColor(String accentColor) {
        this.accentColor = accentColor;
    }

    /** @return 辅助视觉色 */
    public String getSecondaryColor() {
        return secondaryColor;
    }

    /** @param secondaryColor 辅助视觉色 */
    public void setSecondaryColor(String secondaryColor) {
        this.secondaryColor = secondaryColor;
    }

    /** @return 背景底色 */
    public String getSurfaceColor() {
        return surfaceColor;
    }

    /** @param surfaceColor 背景底色 */
    public void setSurfaceColor(String surfaceColor) {
        this.surfaceColor = surfaceColor;
    }

    /** @return 视觉动效类型 */
    public String getEffect() {
        return effect;
    }

    /** @param effect 视觉动效类型 */
    public void setEffect(String effect) {
        this.effect = effect;
    }

    /** @return 评论数 */
    public long getCommentCount() {
        return commentCount;
    }

    /** @param commentCount 评论数 */
    public void setCommentCount(long commentCount) {
        this.commentCount = commentCount;
    }

    /** @return 作品简介 */
    public String getDescription() {
        return description;
    }

    /** @param description 作品简介 */
    public void setDescription(String description) {
        this.description = description;
    }

    /** @return 创作阐述 */
    public String getStatement() {
        return statement;
    }

    /** @param statement 创作阐述 */
    public void setStatement(String statement) {
        this.statement = statement;
    }

    /** @return 制作人员列表 */
    public List<Credit> getCredits() {
        return credits;
    }

    /** @param credits 制作人员列表 */
    public void setCredits(List<Credit> credits) {
        this.credits = credits;
    }

    /** @return 发行日期 */
    public LocalDate getReleaseDate() {
        return releaseDate;
    }

    /** @param releaseDate 发行日期 */
    public void setReleaseDate(LocalDate releaseDate) {
        this.releaseDate = releaseDate;
    }

    /** @return 波形峰值列表 */
    public List<Double> getWaveformPeaks() {
        return waveformPeaks;
    }

    /** @param waveformPeaks 波形峰值列表 */
    public void setWaveformPeaks(List<Double> waveformPeaks) {
        this.waveformPeaks = waveformPeaks;
    }

    /** @return 发布时间（UTC） */
    public Instant getPublishedAt() {
        return publishedAt;
    }

    /** @param publishedAt 发布时间（UTC） */
    public void setPublishedAt(Instant publishedAt) {
        this.publishedAt = publishedAt;
    }

    /** @return 是否已发布 */
    public boolean isPublished() {
        return published;
    }

    /** @param published 是否已发布 */
    public void setPublished(boolean published) {
        this.published = published;
    }
}
