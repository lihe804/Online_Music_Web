package com.soundemotion.track;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.soundemotion.track.dto.TrackDtos.HeroResponse;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

@Component
public class CatalogContent {

    private final HeroResponse hero;
    private final String publishedAt;
    private final List<TrackSeed> tracks;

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

    public HeroResponse hero() {
        return hero;
    }

    public String publishedAt() {
        return publishedAt;
    }

    public List<TrackSeed> tracks() {
        return tracks;
    }

    public record SeedFile(HeroResponse hero, String publishedAt, List<TrackSeed> tracks) {
    }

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

    public record ArtistSeed(String id, String name) {
    }

    public record VisualSeed(String accentColor, String secondaryColor, String surfaceColor, String effect) {
    }
}
