package org.delcom.ifs25011springbootcatatankuliah.adapter.youtube;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class YoutubeTextCleaningTest {

    @Test
    void stripTagsRemovesCompleteTagsOnly() {
        assertEquals("ac", YoutubeTranscriptAdapter.stripTags("a<b>c"));
        assertEquals("abc", YoutubeTranscriptAdapter.stripTags("<i>a</i>b<br/>c"));
        assertEquals("a<>b", YoutubeTranscriptAdapter.stripTags("a<>b"));
        assertEquals("x<y", YoutubeTranscriptAdapter.stripTags("x<y"));
        assertEquals("", YoutubeTranscriptAdapter.stripTags(""));
    }

    @Test
    void collapseWhitespaceJoinsRunsAndTrimsEdges() {
        assertEquals("a b c", YoutubeTranscriptAdapter.collapseWhitespace("  a \t\n b\r\n c  "));
        assertEquals("", YoutubeTranscriptAdapter.collapseWhitespace(" \t "));
        assertEquals("abc", YoutubeTranscriptAdapter.collapseWhitespace("abc"));
    }
}
