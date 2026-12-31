package com.soundemotion.track;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class LrcParser {

    private static final Pattern TIMESTAMP_TAG = Pattern.compile("^\\[(\\d{1,3}):(\\d{1,2})(?:[.:](\\d{1,3}))?\\]");
    private static final Pattern CREDIT_LINE = Pattern.compile(
            "^(作词|作曲|编曲|制作人|监制|混音|混音师|混音室|和声|和声编写|录音|录音师|录音室|吉他|贝斯|鼓|弦乐|母带|母带处理|出品|企划|统筹)\\s*[:：].*$");

    private LrcParser() {
    }

    public record TimedText(Long timeMs, String text) {
    }

    public record LyricEntry(Long timeMs, String text, String translation) {
    }

    public static List<TimedText> parse(String lrc) {
        if (lrc == null || lrc.isBlank()) {
            return List.of();
        }
        List<TimedText> result = new ArrayList<>();
        boolean anyTimed = false;
        for (String rawLine : lrc.split("\\R")) {
            String line = rawLine.strip();
            if (line.isEmpty()) {
                continue;
            }
            List<Long> times = new ArrayList<>();
            Matcher matcher = TIMESTAMP_TAG.matcher(line);
            int end = 0;
            while (end < line.length()) {
                matcher.region(end, line.length());
                if (!matcher.lookingAt()) {
                    break;
                }
                long minutes = Long.parseLong(matcher.group(1));
                long seconds = Long.parseLong(matcher.group(2));
                String frac = matcher.group(3);
                long millis = 0;
                if (frac != null) {
                    long value = Long.parseLong(frac);
                    millis = switch (frac.length()) {
                        case 1 -> value * 100;
                        case 2 -> value * 10;
                        default -> value;
                    };
                }
                times.add((minutes * 60 + seconds) * 1000 + millis);
                end = matcher.end();
            }
            String text = line.substring(end).strip();
            if (CREDIT_LINE.matcher(text).matches()) {
                continue;
            }
            if (times.isEmpty()) {
                // 非时间标签行（如 [ti:] / [by:]）跳过；无标签正文作为非同步纯文本歌词保留。
                if (!line.startsWith("[")) {
                    result.add(new TimedText(null, line));
                }
            } else {
                anyTimed = true;
                for (Long time : times) {
                    result.add(new TimedText(time, text));
                }
            }
        }
        if (anyTimed) {
            result.removeIf(item -> item.timeMs() == null);
            result.sort(Comparator.comparingLong(TimedText::timeMs));
        }
        return result;
    }

    public static List<LyricEntry> toEntries(List<TimedText> original, List<TimedText> translations) {
        if (original.isEmpty()) {
            return List.of();
        }
        boolean[] used = new boolean[translations.size()];
        List<LyricEntry> result = new ArrayList<>(original.size());
        for (TimedText item : original) {
            String translation = null;
            if (item.timeMs() != null && !item.text().isBlank()) {
                long bestDiff = 151;
                int bestIdx = -1;
                for (int i = 0; i < translations.size(); i++) {
                    TimedText candidate = translations.get(i);
                    if (used[i] || candidate.timeMs() == null || candidate.text().isBlank()) {
                        continue;
                    }
                    long diff = Math.abs(candidate.timeMs() - item.timeMs());
                    if (diff < bestDiff) {
                        bestDiff = diff;
                        bestIdx = i;
                    }
                }
                if (bestIdx >= 0) {
                    used[bestIdx] = true;
                    translation = translations.get(bestIdx).text();
                }
            }
            result.add(new LyricEntry(item.timeMs(), item.text(), translation));
        }
        return result;
    }
}
