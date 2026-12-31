package com.soundemotion.model.vo;

import java.util.List;

/**
 * 首页聚合数据视图对象（GET /api/v1/home）。
 */
public record HomeVO(HeroVO hero, List<TrackSummaryVO> tracks, long totalTracks) {
}
