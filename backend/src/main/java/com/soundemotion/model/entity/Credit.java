package com.soundemotion.model.entity;

/**
 * 制作人员署名（如作词、作曲、编曲、制作人等），作为 JSON 数组存入 tracks.credits_json 列。
 *
 * @param role 职能角色名称（例如“作词”）
 * @param name 人员姓名
 */
public record Credit(String role, String name) {
}
