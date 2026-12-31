package com.soundemotion.model.vo;

import java.util.List;

/**
 * 曲目摘要视图对象（曲库列表、首页列表使用，字段名与前端接口契约严格一致）。
 */
public record TrackSummaryVO(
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
        String description
) {
}
