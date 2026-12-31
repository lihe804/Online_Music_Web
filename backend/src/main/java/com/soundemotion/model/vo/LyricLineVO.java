package com.soundemotion.model.vo;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 单行歌词视图对象。
 *
 * @param timeMs      毫秒时间戳（纯文本无轴时为 null）
 * @param text        原文歌词
 * @param translation 中文翻译（为 null 时不序列化该字段）
 */
public record LyricLineVO(Long timeMs, String text,
                          @JsonInclude(JsonInclude.Include.NON_NULL) String translation) {
}
