package com.soundemotion.track;

import com.soundemotion.common.ApiEnvelopes.DataEnvelope;
import com.soundemotion.common.ApiEnvelopes.ListEnvelope;
import com.soundemotion.track.dto.TrackDtos.HomeResponse;
import com.soundemotion.track.dto.TrackDtos.TotalMeta;
import com.soundemotion.track.dto.TrackDtos.TrackDetailResponse;
import com.soundemotion.track.dto.TrackDtos.TrackLyricResponse;
import com.soundemotion.track.dto.TrackDtos.TrackSummaryResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class TrackController {

    private final TrackService trackService;

    public TrackController(TrackService trackService) {
        this.trackService = trackService;
    }

    @GetMapping("/home")
    public DataEnvelope<HomeResponse> home() {
        return trackService.home();
    }

    @GetMapping("/tracks")
    public ListEnvelope<TrackSummaryResponse, TotalMeta> tracks() {
        return trackService.tracks();
    }

    @GetMapping("/tracks/{slug}")
    public DataEnvelope<TrackDetailResponse> detail(@PathVariable String slug) {
        return trackService.detail(slug);
    }

    @GetMapping("/tracks/{slug}/lyric")
    public DataEnvelope<TrackLyricResponse> lyric(@PathVariable String slug) {
        return trackService.lyric(slug);
    }
}
