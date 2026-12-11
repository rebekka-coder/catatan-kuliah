package org.delcom.ifs25011springbootcatatankuliah.domain.model;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Utilitas murni untuk mengenali dan menormalkan URL video YouTube.
 */
public final class YoutubeLinks {

    private static final Pattern VIDEO_ID = Pattern.compile("^[A-Za-z0-9_-]{11}$");

    private YoutubeLinks() {
    }

    public static Optional<String> extractVideoId(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            return Optional.empty();
        }
        String text = rawUrl.trim();
        if (!text.contains("://")) {
            text = "https://" + text;
        }
        URI uri;
        try {
            uri = new URI(text);
        } catch (URISyntaxException e) {
            return Optional.empty();
        }
        String host = uri.getHost();
        if (host == null) {
            return Optional.empty();
        }
        String candidate = candidateFor(uri, normalizeHost(host));
        if (candidate != null && VIDEO_ID.matcher(candidate).matches()) {
            return Optional.of(candidate);
        }
        return Optional.empty();
    }

    private static String normalizeHost(String host) {
        String lower = host.toLowerCase();
        if (lower.startsWith("www.")) {
            return lower.substring(4);
        }
        if (lower.startsWith("m.")) {
            return lower.substring(2);
        }
        return lower;
    }

    private static String candidateFor(URI uri, String host) {
        if (host.equals("youtu.be")) {
            return firstSegment(uri.getPath());
        }
        if (host.equals("youtube.com") || host.equals("music.youtube.com")
                || host.equals("youtube-nocookie.com")) {
            return youtubeCandidate(uri);
        }
        return null;
    }

    private static String youtubeCandidate(URI uri) {
        String path = uri.getPath();
        if (path.equals("/watch")) {
            return queryValue(uri.getRawQuery(), "v");
        }
        String[] parts = path.split("/");
        return parts.length >= 3 && isIdPrefix(parts[1]) ? parts[2] : null;
    }

    public static String canonicalWatchUrl(String videoId) {
        return "https://www.youtube.com/watch?v=" + videoId;
    }

    public static String embedUrl(String videoId) {
        return "https://www.youtube-nocookie.com/embed/" + videoId;
    }

    public static String thumbnailUrl(String videoId) {
        return "https://img.youtube.com/vi/" + videoId + "/hqdefault.jpg";
    }

    private static boolean isIdPrefix(String segment) {
        return segment.equals("embed") || segment.equals("shorts") || segment.equals("live") || segment.equals("v");
    }

    private static String firstSegment(String path) {
        String[] parts = path.split("/");
        return parts.length >= 2 ? parts[1] : null;
    }

    private static String queryValue(String rawQuery, String key) {
        if (rawQuery == null) {
            return null;
        }
        for (String pair : rawQuery.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0 && pair.substring(0, eq).equals(key)) {
                return pair.substring(eq + 1);
            }
        }
        return null;
    }
}
