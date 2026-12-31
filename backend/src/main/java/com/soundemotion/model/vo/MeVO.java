package com.soundemotion.model.vo;

/**
 * 当前登录状态视图对象（GET /api/v1/auth/me 返回）。
 *
 * @param authenticated 是否处于登录状态
 * @param user          登录用户信息（未登录为 null）
 */
public record MeVO(boolean authenticated, UserVO user) {
}
