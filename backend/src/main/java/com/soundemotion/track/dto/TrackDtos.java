package com.soundemotion.track.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.soundemotion.track.Credit;
import java.util.List;

public final class TrackDtos {

    private TrackDtos() {
    }

    public record ArtistResponse(String id, String name) {
    }

    public record VisualResponse(String accentColor, String secondaryColor, String surfaceColor, String effect) {
    }

    public record TrackSummaryResponse(
            String id,
            String slug,
            String title,
            String subtitle,
            boolean instrumental,
            ArtistResponse artist,
            String album,
            String coverUrl,
            String audioUrl,
            int duration,
            Integer releaseYear,
            List<String> genres,
            List<String> moods,
            int featuredOrder,
            VisualResponse visual,
            long commentCount,
            String description
    ) {
    }

    public record TrackDetailResponse(
            String id,
            String slug,
            String title,
            String subtitle,
            boolean instrumental,
            ArtistResponse artist,
            String album,
            String coverUrl,
            String audioUrl,
            int duration,
            Integer releaseYear,
            List<String> genres,
            List<String> moods,
            int featuredOrder,
            VisualResponse visual,
            long commentCount,
            String description,
            String statement,
            List<Credit> credits,
            String releaseDate,
            List<Double> waveformPeaks,
            String publishedAt
    ) {
    }

    public record HeroResponse(String eyebrow, String title, String description) {
    }

    public record HomeResponse(HeroResponse hero, List<TrackSummaryResponse> tracks, long totalTracks) {
    }

    public record TotalMeta(long total) {
    }

    public record LyricLineResponse(Long timeMs, String text,
                                    @JsonInclude(JsonInclude.Include.NON_NULL) String translation) {
    }

    public record TrackLyricResponse(String slug, boolean instrumental, boolean synced, List<LyricLineResponse> lines) {
    }
}
