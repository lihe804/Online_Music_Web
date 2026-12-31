package com.soundemotion.controller;

import com.soundemotion.common.result.ApiEnvelopes.DataEnvelope;
import com.soundemotion.common.result.ApiEnvelopes.ListEnvelope;
import com.soundemotion.model.vo.HomeVO;
import com.soundemotion.model.vo.TotalMetaVO;
import com.soundemotion.model.vo.TrackDetailVO;
import com.soundemotion.model.vo.TrackLyricVO;
import com.soundemotion.model.vo.TrackSummaryVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.soundemotion.service.TrackService;

/**
 * 曲目与歌词控制器：提供首页策展、曲库列表、作品详情与歌词 4 个只读接口（游客与登录用户均可访问）。
 */
@RestController
@RequestMapping("/api/v1")
public class TrackController {

    private final TrackService trackService;

    /**
     * 构造曲目控制器。
     *
     * @param trackService 曲目业务服务
     */
    public TrackController(TrackService trackService) {
        this.trackService = trackService;
    }

    /**
     * GET /api/v1/home：获取首页首屏文案与已发布作品列表。
     *
     * @return 首页聚合数据
     */
    @GetMapping("/home")
    public DataEnvelope<HomeVO> home() {
        return trackService.home();
    }

    /**
     * GET /api/v1/tracks：获取全部已发布作品摘要（前端动态曲库数据源）。
     *
     * @return 作品摘要列表与总数 meta
     */
    @GetMapping("/tracks")
    public ListEnvelope<TrackSummaryVO, TotalMetaVO> tracks() {
        return trackService.tracks();
    }

    /**
     * GET /api/v1/tracks/{slug}：按 slug 获取作品详情。
     *
     * @param slug 作品 slug（如 lemon）
     * @return 作品详情数据
     */
    @GetMapping("/tracks/{slug}")
    public DataEnvelope<TrackDetailVO> detail(@PathVariable String slug) {
        return trackService.detail(slug);
    }

    /**
     * GET /api/v1/tracks/{slug}/lyric：按 slug 获取歌词（纯音乐返回 instrumental=true 和空数组）。
     *
     * @param slug 作品 slug
     * @return 歌词响应数据
     */
    @GetMapping("/tracks/{slug}/lyric")
    public DataEnvelope<TrackLyricVO> lyric(@PathVariable String slug) {
        return trackService.lyric(slug);
    }
}
