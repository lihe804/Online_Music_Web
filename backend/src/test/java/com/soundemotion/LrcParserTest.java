package com.soundemotion;

import com.soundemotion.track.LrcParser;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LrcParserTest {

    @Test
    void parsesMultiTagLinesSkipsMetadataAndMergesTranslationWithinTolerance() {
        String lrc = """
                [ti:测试标题]
                [by:someone]
                [00:00.000] 作词 : 某人
                [00:01.20][00:05.50]第一句
                [00:02:345]第二句
                """;
        List<LrcParser.TimedText> parsed = LrcParser.parse(lrc);
        assertThat(parsed).hasSize(3);
        assertThat(parsed.get(0).timeMs()).isEqualTo(1200L);
        assertThat(parsed.get(0).text()).isEqualTo("第一句");
        assertThat(parsed.get(1).timeMs()).isEqualTo(2345L);
        assertThat(parsed.get(2).timeMs()).isEqualTo(5500L);

        List<LrcParser.TimedText> trans = LrcParser.parse("[00:01.230]译文第一句\n[00:05.600]译文第三句\n");
        List<LrcParser.LyricEntry> entries = LrcParser.toEntries(parsed, trans);
        assertThat(entries.get(0).translation()).isEqualTo("译文第一句");
        assertThat(entries.get(1).translation()).isNull();
        assertThat(entries.get(2).translation()).isEqualTo("译文第三句");
    }

    @Test
    void plainUntimedTextIsMarkedUnsynced() {
        List<LrcParser.TimedText> parsed = LrcParser.parse("没有标签的第一行\n第二行");
        assertThat(parsed).hasSize(2);
        assertThat(parsed.get(0).timeMs()).isNull();
    }
}
