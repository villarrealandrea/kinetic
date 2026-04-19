package com.kinetic.docproc.processing;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class TextStatisticsExtractor {

    private static final Pattern WORD = Pattern.compile("\\p{IsAlphabetic}+");
    private static final Pattern SENTENCE_END = Pattern.compile("[.!?]+\\s+");

    public FileStats analyze(String content) {
        if (content == null) {
            content = "";
        }
        long chars = content.length();
        long lines = content.isEmpty() ? 0 : content.chars().filter(ch -> ch == '\n').count() + 1;

        Map<String, Long> wordFreq = new HashMap<>();
        Matcher m = WORD.matcher(content);
        while (m.find()) {
            String w = m.group().toLowerCase(Locale.ROOT);
            wordFreq.merge(w, 1L, Long::sum);
        }
        long words = wordFreq.values().stream().mapToLong(Long::longValue).sum();

        String snippet = extractSummarySnippet(content);

        return new FileStats(words, lines, chars, wordFreq, snippet);
    }

    /** First up to three sentences, capped for storage. */
    private String extractSummarySnippet(String content) {
        String trimmed = content.strip();
        if (trimmed.isEmpty()) {
            return "";
        }
        String[] parts = SENTENCE_END.split(trimmed);
        int maxLen = 800;
        StringBuilder sb = new StringBuilder();
        int sentences = 0;
        for (String part : parts) {
            if (sentences >= 3) {
                break;
            }
            String s = part.strip();
            if (s.isEmpty()) {
                continue;
            }
            if (!s.endsWith(".") && !s.endsWith("!") && !s.endsWith("?")) {
                s = s + ".";
            }
            if (sb.length() + s.length() + 1 > maxLen) {
                break;
            }
            if (!sb.isEmpty()) {
                sb.append(' ');
            }
            sb.append(s);
            sentences++;
        }
        if (sb.isEmpty()) {
            return trimmed.length() > maxLen ? trimmed.substring(0, maxLen) + "…" : trimmed;
        }
        return sb.toString();
    }

    public record FileStats(
            long words, long lines, long chars, Map<String, Long> wordFrequencies, String summarySnippet) {}
}
