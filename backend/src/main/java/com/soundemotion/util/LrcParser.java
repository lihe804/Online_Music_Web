package com.soundemotion.util;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * LRC 歌词解析与双语对齐工具类。
 *
 * <p>支持特性：一行多个时间标签（如重复副歌 [00:10.00][01:20.00]歌词）、
 * 厘秒/毫秒精度小数换算（xx / xx.x / xx.xx / xx.xxx）、过滤“作词/作曲/编曲”等制作信息行、
 * 兼容无时间轴的纯文本歌词，以及按时间戳就近配对中文翻译。</p>
 */
public final class LrcParser {

    /** 行首时间标签正则，如 [01:23.45] 或 [1:2.5]，捕获分、秒、毫秒三组数字 */
    private static final Pattern TIMESTAMP_TAG = Pattern.compile("^\\[(\\d{1,3}):(\\d{1,2})(?:[.:](\\d{1,3}))?\\]");
    /** 歌词制作信息行前缀正则（非正文歌词，解析时过滤掉） */
    private static final Pattern CREDIT_LINE = Pattern.compile(
            "^(作词|作曲|编曲|制作人|监制|混音|混音师|混音室|和声|和声编写|录音|录音师|录音室|吉他|贝斯|鼓|弦乐|母带|母带处理|出品|企划|统筹)\\s*[:：].*$");

    private LrcParser() {
        // 纯静态工具类，禁止实例化
    }

    /**
     * 带时间戳的单条歌词文本。
     *
     * @param timeMs 毫秒时间戳；纯文本未标时间轴时为 null
     * @param text   歌词正文
     */
    public record TimedText(Long timeMs, String text) {
    }

    /**
     * 配对完成后的单条歌词（含可选中文翻译）。
     *
     * @param timeMs      毫秒时间戳
     * @param text        原文歌词
     * @param translation 对应翻译歌词（无匹配时为 null）
     */
    public record LyricEntry(Long timeMs, String text, String translation) {
    }

    /**
     * 解析 LRC 文本为有序的歌词列表。
     *
     * <p>规则：若文件中只要出现任意一个合法时间标签，则视为同步歌词，丢弃无时间标签的散行并按时间升序排序；
     * 若全文都没有时间标签，则按原文顺序作为纯文本行保留（timeMs=null）。</p>
     *
     * @param lrc 原始 LRC 字符串（数据库 lyrics / lyric_translation 列内容）
     * @return 解析后的歌词条目列表，永不为 null
     */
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
            // 循环提取行首连续出现的多个时间标签（处理一段歌词在多个时间点复唱的情况）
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
                    // 1 位小数代表 0.1 秒（厘秒），2 位小数即厘秒，3 位及以上代表毫秒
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

    /**
     * 将原文歌词与翻译歌词逐行配对。
     *
     * <p>匹配策略：对每个有时间戳的原文行，在未使用过的翻译行中寻找时间差最小且小于 150ms 的一行配对，
     * 保证一行翻译最多被使用一次，避免多行原文共用同一条翻译。</p>
     *
     * @param original     原文歌词列表
     * @param translations 翻译歌词列表
     * @return 配对完成的 LyricEntry 列表；若原文为空则返回空列表
     */
    public static List<LyricEntry> toEntries(List<TimedText> original, List<TimedText> translations) {
        if (original.isEmpty()) {
            return List.of();
        }
        boolean[] used = new boolean[translations.size()];
        List<LyricEntry> result = new ArrayList<>(original.size());
        for (TimedText item : original) {
            String translation = null;
            if (item.timeMs() != null && !item.text().isBlank()) {
                // bestDiff 初始为 151：只有严格小于 151（即最大允许误差 150ms）的候选才会被选中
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
