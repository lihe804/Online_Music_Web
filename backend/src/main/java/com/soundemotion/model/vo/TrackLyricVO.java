package com.soundemotion.model.vo;

import java.util.List;

/**
 * 作品歌词视图对象（GET /api/v1/tracks/{slug}/lyric）。
 *
 * @param slug         曲目 slug
 * @param instrumental 是否纯音乐（true 时前端显示“纯音乐 · 请欣赏”）
 * @param synced       是否带时间轴可滚动同步
 * @param lines        逐行歌词列表
 */
public record TrackLyricVO(String slug, boolean instrumental, boolean synced, List<LyricLineVO> lines) {
}
