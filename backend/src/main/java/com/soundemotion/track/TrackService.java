package com.soundemotion.track;

import com.soundemotion.common.ApiEnvelopes.DataEnvelope;
import com.soundemotion.common.ApiEnvelopes.ListEnvelope;
import com.soundemotion.common.ApiException;
import com.soundemotion.track.dto.TrackDtos.LyricLineResponse;
import com.soundemotion.track.dto.TrackDtos.HomeResponse;
import com.soundemotion.track.dto.TrackDtos.TotalMeta;
import com.soundemotion.track.dto.TrackDtos.TrackDetailResponse;
import com.soundemotion.track.dto.TrackDtos.TrackLyricResponse;
import com.soundemotion.track.dto.TrackDtos.TrackSummaryResponse;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TrackService {

    private final TrackRepository trackRepository;
    private final TrackMapper trackMapper;
    private final CatalogContent catalogContent;

    public TrackService(TrackRepository trackRepository, TrackMapper trackMapper, CatalogContent catalogContent) {
        this.trackRepository = trackRepository;
        this.trackMapper = trackMapper;
        this.catalogContent = catalogContent;
    }

    @Transactional(readOnly = true)
    public DataEnvelope<HomeResponse> home() {
        List<TrackSummaryResponse> tracks = trackRepository.findByPublishedTrueOrderByFeaturedOrderAsc()
                .stream()
                .map(trackMapper::toSummary)
                .toList();
        long total = trackRepository.countByPublishedTrue();
        return new DataEnvelope<>(new HomeResponse(catalogContent.hero(), tracks, total));
    }

    @Transactional(readOnly = true)
    public ListEnvelope<TrackSummaryResponse, TotalMeta> tracks() {
        List<TrackSummaryResponse> tracks = trackRepository.findByPublishedTrueOrderByFeaturedOrderAsc()
                .stream()
                .map(trackMapper::toSummary)
                .toList();
        return new ListEnvelope<>(tracks, new TotalMeta(tracks.size()));
    }

    @Transactional(readOnly = true)
    public DataEnvelope<TrackDetailResponse> detail(String slug) {
        TrackEntity entity = trackRepository.findBySlugAndPublishedTrue(slug)
                .orElseThrow(ApiException::trackNotFound);
        return new DataEnvelope<>(trackMapper.toDetail(entity));
    }

    @Transactional(readOnly = true)
    public DataEnvelope<TrackLyricResponse> lyric(String slug) {
        TrackEntity entity = trackRepository.findBySlugAndPublishedTrue(slug)
                .orElseThrow(ApiException::trackNotFound);
        List<LrcParser.TimedText> original = entity.isInstrumental()
                ? List.of()
                : LrcParser.parse(entity.getLyrics());
        List<LrcParser.TimedText> translations = entity.isInstrumental()
                ? List.of()
                : LrcParser.parse(entity.getLyricTranslation());
        List<LyricLineResponse> lines = LrcParser.toEntries(original, translations).stream()
                .map(entry -> new LyricLineResponse(entry.timeMs(), entry.text(), entry.translation()))
                .toList();
        boolean synced = !original.isEmpty() && original.stream().allMatch(item -> item.timeMs() != null);
        return new DataEnvelope<>(new TrackLyricResponse(entity.getSlug(), entity.isInstrumental(), synced, lines));
    }
}
