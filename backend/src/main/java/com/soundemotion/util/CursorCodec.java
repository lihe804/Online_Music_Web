package com.soundemotion.util;

import com.soundemotion.common.exception.ApiException;
import com.soundemotion.config.SecurityProperties;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

/**
 * 评论游标编解码器：将游标位置（时间戳 + 最后一条评论 ID）编码为带 HMAC-SHA256 签名的不透明字符串。
 *
 * <p>为什么需要签名：游标里包含数据库排序键（created_at, id），如果不加签名，恶意客户端可以篡改时间戳
 * 任意伪造翻页位置。加入密钥签名后，篡改任意字符都会导致签名校验失败并返回 400 INVALID_CURSOR。</p>
 */
@Component
public class CursorCodec {

    /** 签名算法名称 */
    private static final String HMAC_ALGORITHM = "HmacSHA256";

    /** 签名密钥字节数组（来自配置 app.security.cursor-secret） */
    private final byte[] secret;

    /**
     * 构造游标编解码器。
     *
     * @param properties 安全配置属性（读取 cursorSecret 密钥）
     */
    public CursorCodec(SecurityProperties properties) {
        this.secret = properties.cursorSecret().getBytes(StandardCharsets.UTF_8);
    }

    /**
     * 编码生成下一页游标字符串（格式：URL安全Base64(payload) + "." + URL安全Base64(hmac签名)）。
     *
     * @param createdAt 当前页最后一条评论的创建时间
     * @param id        当前页最后一条评论的主键 ID
     * @return 不透明游标字符串
     */
    public String encode(Instant createdAt, String id) {
        String payload = createdAt.getEpochSecond() + ":" + createdAt.getNano() + ":" + id;
        byte[] payloadBytes = payload.getBytes(StandardCharsets.UTF_8);
        String payloadPart = Base64.getUrlEncoder().withoutPadding().encodeToString(payloadBytes);
        String signaturePart = Base64.getUrlEncoder().withoutPadding().encodeToString(hmac(payloadBytes));
        return payloadPart + "." + signaturePart;
    }

    /**
     * 解码并校验游标合法性。
     *
     * <p>安全细节：使用 {@link MessageDigest#isEqual} 做常量时间比对，防止时序侧信道攻击推测签名内容。</p>
     *
     * @param cursor 客户端传来的游标字符串
     * @return 解码后的时间与最后一条评论 ID
     * @throws ApiException 游标为空、超长、格式错误、签名不匹配或时间数值越界时，统一抛出 400 INVALID_CURSOR
     */
    public DecodedCursor decode(String cursor) {
        try {
            if (cursor == null || cursor.isBlank() || cursor.length() > 512) {
                throw ApiException.invalidCursor();
            }
            String[] parts = cursor.split("\\.", -1);
            if (parts.length != 2) {
                throw ApiException.invalidCursor();
            }
            byte[] payloadBytes = Base64.getUrlDecoder().decode(parts[0]);
            byte[] signatureBytes = Base64.getUrlDecoder().decode(parts[1]);
            if (!MessageDigest.isEqual(hmac(payloadBytes), signatureBytes)) {
                throw ApiException.invalidCursor();
            }
            String payload = new String(payloadBytes, StandardCharsets.UTF_8);
            String[] values = payload.split(":", -1);
            if (values.length != 3 || values[2].isBlank() || values[2].length() > 40) {
                throw ApiException.invalidCursor();
            }
            long epochSecond = Long.parseLong(values[0]);
            int nano = Integer.parseInt(values[1]);
            if (nano < 0 || nano >= 1_000_000_000) {
                throw ApiException.invalidCursor();
            }
            return new DecodedCursor(Instant.ofEpochSecond(epochSecond, nano), values[2]);
        } catch (ApiException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            // 捕获 Base64 解码异常、NumberFormatException 等一切解析异常，统一对外返回非法游标
            throw ApiException.invalidCursor();
        }
    }

    /**
     * 计算负载的 HMAC-SHA256 消息认证码。
     *
     * @param payload 原始字节数据
     * @return 32 字节签名结果
     */
    private byte[] hmac(byte[] payload) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(secret, HMAC_ALGORITHM));
            return mac.doFinal(payload);
        } catch (Exception ex) {
            throw new IllegalStateException("无法计算游标签名", ex);
        }
    }

    /**
     * 游标解码结果。
     *
     * @param createdAt 分页锚点创建时间
     * @param lastId    分页锚点评论 ID（用于同一毫秒内多条评论的稳定次序区分）
     */
    public record DecodedCursor(Instant createdAt, String lastId) {
    }
}
