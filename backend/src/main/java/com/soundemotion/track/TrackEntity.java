package com.soundemotion.track;

import com.soundemotion.track.converter.CreditListJsonConverter;
import com.soundemotion.track.converter.DoubleListJsonConverter;
import com.soundemotion.track.converter.StringListJsonConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Entity
@Table(name = "tracks")
public class TrackEntity {

    @Id
    @Column(nullable = false, length = 64)
    private String id;

    @Column(nullable = false, unique = true, length = 120)
    private String slug;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 200)
    private String subtitle;

    @Column(name = "artist_id", nullable = false, length = 64)
    private String artistId;

    @Column(name = "artist_name", nullable = false, length = 200)
    private String artistName;

    @Column(length = 200)
    private String album;

    @Column(name = "release_year")
    private Integer releaseYear;

    @Column(name = "instrumental", nullable = false)
    private boolean instrumental;

    @Column(name = "lyrics", columnDefinition = "TEXT")
    private String lyrics;

    @Column(name = "lyric_translation", columnDefinition = "TEXT")
    private String lyricTranslation;

    @Column(name = "cover_url", nullable = false, length = 500)
    private String coverUrl;

    @Column(name = "audio_url", nullable = false, length = 500)
    private String audioUrl;

    @Column(name = "duration_seconds", nullable = false)
    private int duration;

    @Convert(converter = StringListJsonConverter.class)
    @Column(name = "genres_json", nullable = false, length = 500)
    private List<String> genres;

    @Convert(converter = StringListJsonConverter.class)
    @Column(name = "moods_json", nullable = false, length = 500)
    private List<String> moods;

    @Column(name = "featured_order", nullable = false, unique = true)
    private int featuredOrder;

    @Column(name = "accent_color", nullable = false, length = 16)
    private String accentColor;

    @Column(name = "secondary_color", nullable = false, length = 16)
    private String secondaryColor;

    @Column(name = "surface_color", nullable = false, length = 16)
    private String surfaceColor;

    @Column(nullable = false, length = 32)
    private String effect;

    @Column(name = "comment_count", nullable = false)
    private long commentCount;

    @Column(nullable = false, length = 500)
    private String description;

    @Column(length = 1000)
    private String statement;

    @Convert(converter = CreditListJsonConverter.class)
    @Column(name = "credits_json", nullable = false, length = 1000)
    private List<Credit> credits;

    @Column(name = "release_date")
    private LocalDate releaseDate;

    @Convert(converter = DoubleListJsonConverter.class)
    @Column(name = "waveform_peaks_json", length = 2000)
    private List<Double> waveformPeaks;

    @Column(name = "published_at", nullable = false)
    private Instant publishedAt;

    @Column(nullable = false)
    private boolean published = true;

    public TrackEntity() {
    }

    public String getId() {
        return id;
    }

    public String getSlug() {
        return slug;
    }

    public String getTitle() {
        return title;
    }

    public String getSubtitle() {
        return subtitle;
    }

    public String getArtistId() {
        return artistId;
    }

    public String getArtistName() {
        return artistName;
    }

    public String getAlbum() {
        return album;
    }

    public Integer getReleaseYear() {
        return releaseYear;
    }

    public String getCoverUrl() {
        return coverUrl;
    }

    public String getAudioUrl() {
        return audioUrl;
    }

    public int getDuration() {
        return duration;
    }

    public List<String> getGenres() {
        return genres;
    }

    public List<String> getMoods() {
        return moods;
    }

    public int getFeaturedOrder() {
        return featuredOrder;
    }

    public String getAccentColor() {
        return accentColor;
    }

    public String getSecondaryColor() {
        return secondaryColor;
    }

    public String getSurfaceColor() {
        return surfaceColor;
    }

    public String getEffect() {
        return effect;
    }

    public long getCommentCount() {
        return commentCount;
    }

    public String getDescription() {
        return description;
    }

    public String getStatement() {
        return statement;
    }

    public List<Credit> getCredits() {
        return credits;
    }

    public LocalDate getReleaseDate() {
        return releaseDate;
    }

    public List<Double> getWaveformPeaks() {
        return waveformPeaks;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public boolean isPublished() {
        return published;
    }

    public void updateCatalogFields(TrackEntity source) {
        this.slug = source.slug;
        this.title = source.title;
        this.subtitle = source.subtitle;
        this.artistId = source.artistId;
        this.artistName = source.artistName;
        this.album = source.album;
        this.releaseYear = source.releaseYear;
        this.instrumental = source.instrumental;
        this.lyrics = source.lyrics;
        this.lyricTranslation = source.lyricTranslation;
        this.coverUrl = source.coverUrl;
        this.audioUrl = source.audioUrl;
        this.duration = source.duration;
        this.genres = source.genres;
        this.moods = source.moods;
        this.featuredOrder = source.featuredOrder;
        this.accentColor = source.accentColor;
        this.secondaryColor = source.secondaryColor;
        this.surfaceColor = source.surfaceColor;
        this.effect = source.effect;
        this.description = source.description;
        this.statement = source.statement;
        this.credits = source.credits;
        this.releaseDate = source.releaseDate;
        this.waveformPeaks = source.waveformPeaks;
        this.publishedAt = source.publishedAt;
    }

    public void setId(String id) {
        this.id = id;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setSubtitle(String subtitle) {
        this.subtitle = subtitle;
    }

    public void setArtistId(String artistId) {
        this.artistId = artistId;
    }

    public void setArtistName(String artistName) {
        this.artistName = artistName;
    }

    public void setAlbum(String album) {
        this.album = album;
    }

    public void setReleaseYear(Integer releaseYear) {
        this.releaseYear = releaseYear;
    }

    public void setCoverUrl(String coverUrl) {
        this.coverUrl = coverUrl;
    }

    public void setAudioUrl(String audioUrl) {
        this.audioUrl = audioUrl;
    }

    public void setDuration(int duration) {
        this.duration = duration;
    }

    public void setGenres(List<String> genres) {
        this.genres = genres;
    }

    public void setMoods(List<String> moods) {
        this.moods = moods;
    }

    public void setFeaturedOrder(int featuredOrder) {
        this.featuredOrder = featuredOrder;
    }

    public void setAccentColor(String accentColor) {
        this.accentColor = accentColor;
    }

    public void setSecondaryColor(String secondaryColor) {
        this.secondaryColor = secondaryColor;
    }

    public void setSurfaceColor(String surfaceColor) {
        this.surfaceColor = surfaceColor;
    }

    public void setEffect(String effect) {
        this.effect = effect;
    }

    public void setCommentCount(long commentCount) {
        this.commentCount = commentCount;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setStatement(String statement) {
        this.statement = statement;
    }

    public void setCredits(List<Credit> credits) {
        this.credits = credits;
    }

    public void setReleaseDate(LocalDate releaseDate) {
        this.releaseDate = releaseDate;
    }

    public void setWaveformPeaks(List<Double> waveformPeaks) {
        this.waveformPeaks = waveformPeaks;
    }

    public void setPublishedAt(Instant publishedAt) {
        this.publishedAt = publishedAt;
    }

    public void setPublished(boolean published) {
        this.published = published;
    }

    public boolean isInstrumental() {
        return instrumental;
    }

    public void setInstrumental(boolean instrumental) {
        this.instrumental = instrumental;
    }

    public String getLyrics() {
        return lyrics;
    }

    public void setLyrics(String lyrics) {
        this.lyrics = lyrics;
    }

    public String getLyricTranslation() {
        return lyricTranslation;
    }

    public void setLyricTranslation(String lyricTranslation) {
        this.lyricTranslation = lyricTranslation;
    }
}
