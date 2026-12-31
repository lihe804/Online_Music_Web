package com.soundemotion;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@SpringBootTest
@AutoConfigureMockMvc
class TrackApiIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @Test
    void homeTrackListAndDetailMatchContract() throws Exception {
        mockMvc.perform(get("/api/v1/home"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.hero.eyebrow").value("SOUND EMOTION · MUSIC IN FOCUS"))
                .andExpect(jsonPath("$.data.hero.title").value("此刻 只听这一首"))
                .andExpect(jsonPath("$.data.totalTracks").value(10))
                .andExpect(jsonPath("$.data.tracks.length()").value(10))
                .andExpect(jsonPath("$.data.tracks[0].id").value("trk_lemon"))
                .andExpect(jsonPath("$.data.tracks[0].artist.id").value("art_001"))
                .andExpect(jsonPath("$.data.tracks[0].artist.name").value("米津玄師"))
                .andExpect(jsonPath("$.data.tracks[0].album").value("Lemon"))
                .andExpect(jsonPath("$.data.tracks[0].releaseYear").value(2018))
                .andExpect(jsonPath("$.data.tracks[0].description").isNotEmpty())
                .andExpect(jsonPath("$.data.tracks[0].visual.accentColor").value("#d7ed89"))
                .andExpect(jsonPath("$.data.tracks[0].visual.effect").value("particles"))
                .andExpect(jsonPath("$.data.tracks[0].duration").value(256))
                .andExpect(jsonPath("$.data.tracks[9].featuredOrder").value(10));

        mockMvc.perform(get("/api/v1/tracks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(10))
                .andExpect(jsonPath("$.meta.total").value(10));

        String json = mockMvc.perform(get("/api/v1/tracks/lemon"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.slug").value("lemon"))
                .andExpect(jsonPath("$.data.album").value("Lemon"))
                .andExpect(jsonPath("$.data.releaseYear").value(2018))
                .andExpect(jsonPath("$.data.credits[0].role").value("演唱 / 词曲"))
                .andExpect(jsonPath("$.data.publishedAt").value("2026-12-27T08:00:00Z"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        JsonNode detail = objectMapper.readTree(json).path("data");
        assertThat(detail.has("subtitle")).isTrue();
        assertThat(detail.get("subtitle").isNull()).isTrue();
        assertThat(detail.get("releaseDate").isNull()).isTrue();
        assertThat(detail.path("waveformPeaks")).hasSize(120);
        for (JsonNode peak : detail.path("waveformPeaks")) {
            assertThat(peak.asDouble()).isBetween(0.0, 1.0);
        }
    }

    @Test
    void lyricsAreServedFromBackendForVocalTracksAndFlagInstrumentals() throws Exception {
        mockMvc.perform(get("/api/v1/tracks/lemon/lyric"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.slug").value("lemon"))
                .andExpect(jsonPath("$.data.instrumental").value(false))
                .andExpect(jsonPath("$.data.synced").value(true))
                .andExpect(jsonPath("$.data.lines.length()").value(42))
                .andExpect(jsonPath("$.data.lines[0].timeMs").value(851))
                .andExpect(jsonPath("$.data.lines[0].text").value("夢ならばどれほどよかったでしょう"))
                .andExpect(jsonPath("$.data.lines[0].translation").value("如果这一切都是梦境该有多好"));

        mockMvc.perform(get("/api/v1/tracks/greatest-works-of-art/lyric"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.instrumental").value(false))
                .andExpect(jsonPath("$.data.synced").value(true))
                .andExpect(jsonPath("$.data.lines[0].timeMs").value(13580))
                .andExpect(jsonPath("$.data.lines[0].text").value(org.hamcrest.Matchers.containsString("哥穿着复古西装")));

        mockMvc.perform(get("/api/v1/tracks/a-rainy-morning/lyric"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.instrumental").value(true))
                .andExpect(jsonPath("$.data.lines.length()").value(0));

        mockMvc.perform(get("/api/v1/tracks/not-exist/lyric"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("TRACK_NOT_FOUND"));

        mockMvc.perform(get("/api/v1/tracks/a-rainy-morning"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.instrumental").value(true));

        mockMvc.perform(get("/api/v1/tracks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].instrumental").value(false));
    }

    @Test
    void unknownSlugAndBadCommentQueriesReturnDocumentedErrors() throws Exception {
        mockMvc.perform(get("/api/v1/tracks/not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("TRACK_NOT_FOUND"))
                .andExpect(jsonPath("$.requestId").value(org.hamcrest.Matchers.startsWith("req_")));

        mockMvc.perform(get("/api/v1/tracks/trk_lemon/comments?cursor=not-a-valid-cursor"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("INVALID_CURSOR"));

        mockMvc.perform(get("/api/v1/tracks/trk_lemon/comments?limit=0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        mockMvc.perform(get("/api/v1/tracks/trk_lemon/comments?limit=51"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/v1/tracks/lemon/comments"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("TRACK_NOT_FOUND"));

        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.authenticated").value(false))
                .andExpect(jsonPath("$.data.user").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(result -> assertThat(result.getResponse().getCookie("XSRF-TOKEN")).isNotNull()
                        .satisfies(c -> assertThat(c.isHttpOnly()).isFalse()));
    }

    @Test
    void staticAudioAndCoverSupportDirectAccessAndRange() throws Exception {
        String detailJson = mockMvc.perform(get("/api/v1/tracks/lemon"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonNode data = objectMapper.readTree(detailJson).path("data");
        String audioUrl = data.path("audioUrl").asText();
        String coverUrl = data.path("coverUrl").asText();

        mockMvc.perform(get(java.net.URI.create(audioUrl)).header("Range", "bytes=0-1023"))
                .andExpect(status().isPartialContent())
                .andExpect(result -> {
                    assertThat(result.getResponse().getContentType()).startsWith("audio/mpeg");
                    assertThat(result.getResponse().getHeader("Content-Range")).startsWith("bytes 0-1023/");
                    assertThat(result.getResponse().getContentAsByteArray()).hasSize(1024);
                });

        mockMvc.perform(get(java.net.URI.create(coverUrl)))
                .andExpect(status().isOk())
                .andExpect(result -> assertThat(result.getResponse().getContentType()).startsWith("image/"));
    }
}
