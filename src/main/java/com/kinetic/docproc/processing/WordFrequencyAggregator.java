package com.kinetic.docproc.processing;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

public final class WordFrequencyAggregator {

    private WordFrequencyAggregator() {}

    public static void merge(Map<String, Long> global, Map<String, Long> filePart) {
        for (Map.Entry<String, Long> e : filePart.entrySet()) {
            global.merge(e.getKey(), e.getValue(), Long::sum);
        }
    }

    public static List<String> topWords(Map<String, Long> global, int k) {
        return global.entrySet().stream()
                .sorted(
                        Comparator.<Map.Entry<String, Long>>comparingLong(Map.Entry::getValue)
                                .reversed()
                                .thenComparing(Map.Entry::getKey))
                .limit(k)
                .map(Map.Entry::getKey)
                .toList();
    }
}
