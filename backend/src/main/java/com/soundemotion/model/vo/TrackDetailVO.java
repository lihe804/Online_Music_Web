package com.soundemotion.model.vo;

import com.soundemotion.model.entity.Credit;
import java.util.List;

/**
 * 曲目详情视图对象（在摘要基础上包含创作阐述、制作署名、发行日期与波形峰值）。
 */
public record TrackDetailVO(
        String id,
        String slug,
        String title,
        String subtitle,
        boolean instrumental,
        ArtistVO artist,
        String album,
        String coverUrl,
        String audioUrl,
        int duration,
        Integer releaseYear,
        List<String> genres,
        List<String> moods,
        int featuredOrder,
        VisualVO visual,
        long commentCount,
        String description,
        String statement,
        List<Credit> credits,
        String releaseDate,
        List<Double> waveformPeaks,
        String publishedAt
) {
}
