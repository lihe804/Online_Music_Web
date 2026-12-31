package com.soundemotion.converter;

import com.soundemotion.model.vo.ArtistVO;
import com.soundemotion.model.vo.TrackDetailVO;
import com.soundemotion.model.vo.TrackSummaryVO;
import com.soundemotion.model.vo.VisualVO;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;
import com.soundemotion.dao.TrackMapper;
import com.soundemotion.model.entity.TrackDO;

/**
 * 曲目对象转换器：负责将数据库实体 TrackDO 映射为对外 HTTP 响应 DTO。
 *
 * <p><b>注意命名区分：</b>本类是普通的 Spring {@code @Component} 业务转换组件，
 * <b>不是</b> MyBatis 的 SQL Mapper。执行 SQL 查询的 MyBatis Mapper 接口是 {@link TrackMapper}。</p>
 */
@Component
public class TrackConverter {

    /**
     * 将曲目实体转换为列表/摘要 DTO（不含制作人员、波形峰值等详情大字段，减少列表传输体积）。
     *
     * @param entity 数据库曲目实体
     * @return 曲目摘要响应 DTO
     */
    public TrackSummaryVO toSummary(TrackDO entity) {
        return new TrackSummaryVO(
                entity.getId(),
                entity.getSlug(),
                entity.getTitle(),
                entity.getSubtitle(),
                entity.isInstrumental(),
                new ArtistVO(entity.getArtistId(), entity.getArtistName()),
                entity.getAlbum(),
                entity.getCoverUrl(),
                entity.getAudioUrl(),
                entity.getDuration(),
                entity.getReleaseYear(),
                entity.getGenres(),
                entity.getMoods(),
                entity.getFeaturedOrder(),
                new VisualVO(entity.getAccentColor(), entity.getSecondaryColor(), entity.getSurfaceColor(), entity.getEffect()),
                entity.getCommentCount(),
                entity.getDescription()
        );
    }

    /**
     * 将曲目实体转换为详情 DTO（在摘要字段基础上附加创作阐述、署名、发行日期、波形峰值与发布时间）。
     *
     * @param entity 数据库曲目实体
     * @return 曲目详情响应 DTO
     */
    public TrackDetailVO toDetail(TrackDO entity) {
        return new TrackDetailVO(
                entity.getId(),
                entity.getSlug(),
                entity.getTitle(),
                entity.getSubtitle(),
                entity.isInstrumental(),
                new ArtistVO(entity.getArtistId(), entity.getArtistName()),
                entity.getAlbum(),
                entity.getCoverUrl(),
                entity.getAudioUrl(),
                entity.getDuration(),
                entity.getReleaseYear(),
                entity.getGenres(),
                entity.getMoods(),
                entity.getFeaturedOrder(),
                new VisualVO(entity.getAccentColor(), entity.getSecondaryColor(), entity.getSurfaceColor(), entity.getEffect()),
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
