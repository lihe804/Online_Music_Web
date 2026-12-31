package com.soundemotion.model.vo;

/**
 * 作品视觉配色视图对象（供前端氛围背景与光晕渲染）。
 *
 * @param accentColor    主强调色
 * @param secondaryColor 次强调色
 * @param surfaceColor   底色
 * @param effect         视觉特效标识
 */
public record VisualVO(String accentColor, String secondaryColor, String surfaceColor, String effect) {
}
