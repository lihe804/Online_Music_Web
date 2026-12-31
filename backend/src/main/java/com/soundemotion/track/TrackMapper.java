package com.soundemotion.track;

import com.soundemotion.track.dto.TrackDtos.ArtistResponse;
import com.soundemotion.track.dto.TrackDtos.TrackDetailResponse;
import com.soundemotion.track.dto.TrackDtos.TrackSummaryResponse;
import com.soundemotion.track.dto.TrackDtos.VisualResponse;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;

@Component
public class TrackMapper {

    public TrackSummaryResponse toSummary(TrackEntity entity) {
        return new TrackSummaryResponse(
                entity.getId(),
                entity.getSlug(),
                entity.getTitle(),
                entity.getSubtitle(),
                entity.isInstrumental(),
                new ArtistResponse(entity.getArtistId(), entity.getArtistName()),
                entity.getAlbum(),
                entity.getCoverUrl(),
                entity.getAudioUrl(),
                entity.getDuration(),
                entity.getReleaseYear(),
                entity.getGenres(),
                entity.getMoods(),
                entity.getFeaturedOrder(),
                new VisualResponse(entity.getAccentColor(), entity.getSecondaryColor(), entity.getSurfaceColor(), entity.getEffect()),
                entity.getCommentCount(),
                entity.getDescription()
        );
    }

    public TrackDetailResponse toDetail(TrackEntity entity) {
        return new TrackDetailResponse(
                entity.getId(),
                entity.getSlug(),
                entity.getTitle(),
                entity.getSubtitle(),
                entity.isInstrumental(),
                new ArtistResponse(entity.getArtistId(), entity.getArtistName()),
                entity.getAlbum(),
                entity.getCoverUrl(),
                entity.getAudioUrl(),
                entity.getDuration(),
                entity.getReleaseYear(),
                entity.getGenres(),
                entity.getMoods(),
                entity.getFeaturedOrder(),
                new VisualResponse(entity.getAccentColor(), entity.getSecondaryColor(), entity.getSurfaceColor(), entity.getEffect()),
                entity.getCommentCount(),
                entity.getDescription(),
                entity.getStatement(),
                entity.getCredits(),
                entity.getReleaseDate() == null ? null : entity.getReleaseDate().toString(),
                entity.getWaveformPeaks(),
                DateTimeFormatter.ISO_INSTANT.format(entity.getPublishedAt())
        );
    }
}
