package com.soundemotion.service.impl;

import com.soundemotion.converter.TrackConverter;

import com.soundemotion.common.result.ApiEnvelopes.DataEnvelope;
import com.soundemotion.common.result.ApiEnvelopes.ListEnvelope;
import com.soundemotion.common.exception.ApiException;
import com.soundemotion.model.vo.HomeVO;
import com.soundemotion.model.vo.LyricLineVO;
import com.soundemotion.model.vo.TotalMetaVO;
import com.soundemotion.model.vo.TrackDetailVO;
import com.soundemotion.model.vo.TrackLyricVO;
import com.soundemotion.model.vo.TrackSummaryVO;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.soundemotion.config.CatalogContent;
import com.soundemotion.dao.TrackMapper;
import com.soundemotion.model.entity.TrackDO;
import com.soundemotion.service.TrackService;
import com.soundemotion.util.LrcParser;

/**
 * 曲目与歌词查询业务服务：通过 MyBatis Mapper 从数据库读取曲目数据，
 * 并组装首页策展、曲库列表、作品详情与歌词接口响应。
 */
@Service
public class TrackServiceImpl implements TrackService {

    private final TrackMapper trackMapper;
    private final TrackConverter trackConverter;
    private final CatalogContent catalogContent;

    /**
     * 构造曲目服务。
     *
     * @param trackMapper 曲目表 MyBatis Mapper
     * @param trackConverter  实体到响应 VO 的转换组件（非 MyBatis Mapper）
     * @param catalogContent  只读种子配置内容（提供首页首屏文案 hero）
     */
    public TrackServiceImpl(TrackMapper trackMapper, TrackConverter trackConverter, CatalogContent catalogContent) {
        this.trackMapper = trackMapper;
        this.trackConverter = trackConverter;
        this.catalogContent = catalogContent;
    }

    /**
     * 获取首页策展内容（首屏文案 + 已发布作品列表 + 已发布作品总数）。
     *
     * @return 首页聚合数据响应包装
     */
    @Transactional(readOnly = true)
    @Override
    public DataEnvelope<HomeVO> home() {
        List<TrackSummaryVO> tracks = trackMapper.findPublishedOrdered()
                .stream()
                .map(trackConverter::toSummary)
                .toList();
        long total = trackMapper.countPublished();
        return new DataEnvelope<>(new HomeVO(catalogContent.hero(), tracks, total));
    }

    /**
     * 获取全部已发布作品摘要列表（前端曲库、播放器队列、搜索与筛选的数据来源）。
     *
     * @return 作品摘要列表及总数 meta
     */
    @Transactional(readOnly = true)
    @Override
    public ListEnvelope<TrackSummaryVO, TotalMetaVO> tracks() {
        List<TrackSummaryVO> tracks = trackMapper.findPublishedOrdered()
                .stream()
                .map(trackConverter::toSummary)
                .toList();
        return new ListEnvelope<>(tracks, new TotalMetaVO(tracks.size()));
    }

    /**
     * 按 slug 查询作品详情（含制作人员、发行日期、波形峰值等扩展字段）。
     *
     * @param slug 作品 slug
     * @return 作品详情响应包装
     * @throws ApiException 作品不存在或未发布时抛出 404 TRACK_NOT_FOUND
     */
    @Transactional(readOnly = true)
    @Override
    public DataEnvelope<TrackDetailVO> detail(String slug) {
        TrackDO entity = trackMapper.findPublishedBySlug(slug)
                .orElseThrow(ApiException::trackNotFound);
        return new DataEnvelope<>(trackConverter.toDetail(entity));
    }

    /**
     * 按 slug 查询作品歌词（统一由后端从数据库读取 LRC 并解析为时间轴数组）。
     *
     * <p>纯音乐直接返回 instrumental=true 与空 lines；人声歌曲解析原文与中文翻译 LRC，
     * 并按时间戳配对为逐行 LyricLineVO。</p>
     *
     * @param slug 作品 slug
     * @return 歌词响应包装
     * @throws ApiException 作品不存在或未发布时抛出 404 TRACK_NOT_FOUND
     */
    @Transactional(readOnly = true)
    @Override
    public DataEnvelope<TrackLyricVO> lyric(String slug) {
        TrackDO entity = trackMapper.findPublishedBySlug(slug)
                .orElseThrow(ApiException::trackNotFound);
        List<LrcParser.TimedText> original = entity.isInstrumental()
                ? List.of()
                : LrcParser.parse(entity.getLyrics());
        List<LrcParser.TimedText> translations = entity.isInstrumental()
                ? List.of()
                : LrcParser.parse(entity.getLyricTranslation());
        List<LyricLineVO> lines = LrcParser.toEntries(original, translations).stream()
                .map(entry -> new LyricLineVO(entry.timeMs(), entry.text(), entry.translation()))
                .toList();
        boolean synced = !original.isEmpty() && original.stream().allMatch(item -> item.timeMs() != null);
        return new DataEnvelope<>(new TrackLyricVO(entity.getSlug(), entity.isInstrumental(), synced, lines));
    }
}
