package org.delcom.ifs25011springbootcatatankuliah.domain.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class YoutubeLinksTest {

    private static final String ID = "dQw4w9WgXcQ";

    @Test
    void recognisesCommonYoutubeUrlShapes() {
        String[] urls = {
                "https://www.youtube.com/watch?v=" + ID,
                "https://youtube.com/watch?v=" + ID + "&t=42s",
                "https://m.youtube.com/watch?feature=share&v=" + ID,
                "https://youtu.be/" + ID + "?si=abc",
                "https://www.youtube.com/embed/" + ID,
                "https://www.youtube.com/shorts/" + ID,
                "https://www.youtube.com/live/" + ID,
                "www.youtube.com/watch?v=" + ID,
                "  https://youtu.be/" + ID + "  "
        };
        for (String url : urls) {
            assertEquals(ID, YoutubeLinks.extractVideoId(url).orElse(null), url);
        }
    }

    @Test
    void rejectsNonYoutubeOrMalformedUrls() {
        String[] urls = {
                null, "", "   ", "bukan url", "https://example.com/watch?v=" + ID,
                "https://www.youtube.com/watch", "https://www.youtube.com/watch?v=pendek",
                "https://youtu.be/", "https://evil.com/youtu.be/" + ID, "https://www.youtube.com/channel/" + ID
        };
        for (String url : urls) {
            assertTrue(YoutubeLinks.extractVideoId(url).isEmpty(), String.valueOf(url));
        }
    }

    @Test
    void buildsCanonicalEmbedAndThumbnailUrls() {
        assertEquals("https://www.youtube.com/watch?v=" + ID, YoutubeLinks.canonicalWatchUrl(ID));
        assertEquals("https://www.youtube-nocookie.com/embed/" + ID, YoutubeLinks.embedUrl(ID));
        assertEquals("https://img.youtube.com/vi/" + ID + "/hqdefault.jpg", YoutubeLinks.thumbnailUrl(ID));
    }
}
