package com.kinetic.docproc.processing;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TextStatisticsExtractorTest {

    private final TextStatisticsExtractor extractor = new TextStatisticsExtractor();

    @Test
    void countsWordsLinesChars() {
        String text = "Hello world.\nSecond line here!";
        var stats = extractor.analyze(text);
        assertThat(stats.words()).isEqualTo(5);
        assertThat(stats.lines()).isEqualTo(2);
        assertThat(stats.chars()).isEqualTo(text.length());
        assertThat(stats.wordFrequencies().get("hello")).isEqualTo(1);
        assertThat(stats.wordFrequencies().get("world")).isEqualTo(1);
    }

    @Test
    void summarySnippetNonEmpty() {
        String text = "First sentence here. Second sentence follows! Third one ends?";
        var stats = extractor.analyze(text);
        assertThat(stats.summarySnippet()).isNotBlank();
    }
}
