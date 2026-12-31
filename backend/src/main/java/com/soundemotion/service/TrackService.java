package com.soundemotion.service;

import com.soundemotion.common.result.ApiEnvelopes.DataEnvelope;
import com.soundemotion.common.result.ApiEnvelopes.ListEnvelope;
import com.soundemotion.common.exception.ApiException;
import com.soundemotion.model.vo.HomeVO;
import com.soundemotion.model.vo.TotalMetaVO;
import com.soundemotion.model.vo.TrackDetailVO;
import com.soundemotion.model.vo.TrackLyricVO;
import com.soundemotion.model.vo.TrackSummaryVO;

/**
 * 曲目与歌词业务查询接口：封装首页策展、曲库列表、作品详情与歌词查询契约。
 */
public interface TrackService {

    /**
     * 查询首页策展聚合数据（首屏文案 + 作品列表 + 作品总数）。
     *
     * @return 首页视图对象包装
     */
    DataEnvelope<HomeVO> home();

    /**
     * 查询全部已发布曲目摘要列表（前端动态曲库数据源）。
     *
     * @return 曲目摘要列表与总数 meta
     */
    ListEnvelope<TrackSummaryVO, TotalMetaVO> tracks();

    /**
     * 按 slug 查询已发布曲目详情。
     *
     * @param slug 曲目 slug
     * @return 曲目详情视图对象包装
     * @throws ApiException 作品不存在或未发布时抛出 404 TRACK_NOT_FOUND
     */
    DataEnvelope<TrackDetailVO> detail(String slug);

    /**
     * 按 slug 查询作品歌词（人声歌曲返回时间轴歌词与翻译，纯音乐返回 instrumental=true 和空列表）。
     *
     * @param slug 曲目 slug
     * @return 歌词视图对象包装
     * @throws ApiException 作品不存在或未发布时抛出 404 TRACK_NOT_FOUND
     */
    DataEnvelope<TrackLyricVO> lyric(String slug);
}
