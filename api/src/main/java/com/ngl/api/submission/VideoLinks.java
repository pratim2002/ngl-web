package com.ngl.api.submission;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Checks a pasted video link and pulls out the video id. Works on the text alone: it never opens
 * the link or makes any network request.
 */
public final class VideoLinks {

    // Hosts are matched exactly. Never use contains() or endsWith(): "youtube.com.evil.example"
    // contains "youtube.com", and "evilyoutube.com" ends with it.
    private static final Set<String> YOUTUBE = Set.of("youtube.com", "www.youtube.com", "m.youtube.com");
    private static final String YOUTU_BE = "youtu.be";
    private static final Set<String> INSTAGRAM = Set.of("instagram.com", "www.instagram.com");
    private static final Set<String> TIKTOK = Set.of("tiktok.com", "www.tiktok.com", "m.tiktok.com");
    private static final Set<String> TIKTOK_SHORT = Set.of("vm.tiktok.com", "vt.tiktok.com");
    private static final Set<String> FACEBOOK = Set.of("facebook.com", "www.facebook.com", "m.facebook.com");
    private static final String FB_WATCH = "fb.watch";

    // Must match the CHECK constraint on entries.video_host in V1__initial_schema.sql.
    private static final String YOUTUBE_PLATFORM = "youtube";
    private static final String INSTAGRAM_PLATFORM = "instagram";
    private static final String TIKTOK_PLATFORM = "tiktok";
    private static final String FACEBOOK_PLATFORM = "facebook";

    private static final Pattern YOUTUBE_ID = Pattern.compile("[A-Za-z0-9_-]{11}");
    private static final Pattern INSTAGRAM_ID = Pattern.compile("[A-Za-z0-9_-]{5,40}");
    private static final Pattern NUMERIC_ID = Pattern.compile("[0-9]{1,30}");
    private static final Pattern SHORT_CODE = Pattern.compile("[A-Za-z0-9_-]{4,40}");
    private static final Pattern TIKTOK_USER = Pattern.compile("@[A-Za-z0-9_.]{1,40}");
    private static final Pattern FACEBOOK_PAGE = Pattern.compile("[A-Za-z0-9._-]{1,80}");
    // The title slug in /<page>/videos/<title>/<id>; raw, so it may still hold %-escapes.
    private static final Pattern FACEBOOK_TITLE = Pattern.compile("[A-Za-z0-9._~%-]{1,200}");

    // Longer than any real link; stops someone pasting an essay.
    private static final int MAX_URL_LENGTH = 2048;
    private static final int MAX_ID_LENGTH = 100;

    private VideoLinks() {
    }

    /** The platform and video id, or empty if the link isn't one we accept. Never throws. */
    public static Optional<VideoLink> parse(String url) {
        if (url == null || url.isBlank() || url.length() > MAX_URL_LENGTH) {
            return Optional.empty();
        }
        URI uri;
        try {
            uri = new URI(url.strip());
        } catch (URISyntaxException e) {
            return Optional.empty();
        }
        // getHost() is null for opaque links (javascript:...) and for hosts URI can't read.
        // Schemes are case-insensitive, so HTTPS:// is fine too.
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null
                || uri.getRawUserInfo() != null || uri.getPort() != -1) {
            return Optional.empty();
        }
        String host = uri.getHost().toLowerCase(Locale.ROOT);
        // Raw (still percent-encoded) path and query: the id patterns never allow %, so encoded tricks fail.
        List<String> path = segments(uri.getRawPath());
        String query = uri.getRawQuery();

        Optional<VideoLink> link;
        if (YOUTUBE.contains(host)) {
            link = youtube(path, query);
        } else if (YOUTU_BE.equals(host)) {
            // Not a short link: the path holds the real 11-character video id.
            link = path.size() == 1 ? match(YOUTUBE_PLATFORM, path.get(0), YOUTUBE_ID) : Optional.empty();
        } else if (INSTAGRAM.contains(host)) {
            link = instagram(path);
        } else if (TIKTOK.contains(host)) {
            link = tiktok(path);
        } else if (TIKTOK_SHORT.contains(host)) {
            link = path.size() == 1 ? shortCode(TIKTOK_PLATFORM, path.get(0)) : Optional.empty();
        } else if (FACEBOOK.contains(host)) {
            link = facebook(path, query);
        } else if (FB_WATCH.equals(host)) {
            link = path.size() == 1 ? shortCode(FACEBOOK_PLATFORM, path.get(0)) : Optional.empty();
        } else {
            link = Optional.empty();
        }
        return link.filter(found -> found.id().length() <= MAX_ID_LENGTH);
    }

    // youtube.com/watch?v=ID, /shorts/ID or /live/ID. /embed/ is deliberately not accepted.
    private static Optional<VideoLink> youtube(List<String> path, String query) {
        if (path.equals(List.of("watch"))) {
            return queryParam(query, "v").flatMap(id -> match(YOUTUBE_PLATFORM, id, YOUTUBE_ID));
        }
        if (path.size() == 2 && Set.of("shorts", "live").contains(path.get(0))) {
            return match(YOUTUBE_PLATFORM, path.get(1), YOUTUBE_ID);
        }
        return Optional.empty();
    }

    // instagram.com/reel/ID, /reels/ID, /p/ID or /tv/ID
    private static Optional<VideoLink> instagram(List<String> path) {
        if (path.size() == 2 && Set.of("reel", "reels", "p", "tv").contains(path.get(0))) {
            return match(INSTAGRAM_PLATFORM, path.get(1), INSTAGRAM_ID);
        }
        return Optional.empty();
    }

    // tiktok.com/@user/video/ID
    private static Optional<VideoLink> tiktok(List<String> path) {
        if (path.size() == 3 && TIKTOK_USER.matcher(path.get(0)).matches() && path.get(1).equals("video")) {
            return match(TIKTOK_PLATFORM, path.get(2), NUMERIC_ID);
        }
        return Optional.empty();
    }

    // facebook.com/watch/?v=ID, /<page>/videos/ID or /<page>/videos/<title>/ID
    private static Optional<VideoLink> facebook(List<String> path, String query) {
        if (path.equals(List.of("watch"))) {
            return queryParam(query, "v").flatMap(id -> match(FACEBOOK_PLATFORM, id, NUMERIC_ID));
        }
        boolean pageVideos = path.size() >= 3 && FACEBOOK_PAGE.matcher(path.get(0)).matches()
                && path.get(1).equals("videos");
        if (pageVideos && path.size() == 3) {
            return match(FACEBOOK_PLATFORM, path.get(2), NUMERIC_ID);
        }
        if (pageVideos && path.size() == 4 && FACEBOOK_TITLE.matcher(path.get(2)).matches()) {
            return match(FACEBOOK_PLATFORM, path.get(3), NUMERIC_ID);
        }
        return Optional.empty();
    }

    private static Optional<VideoLink> match(String platform, String id, Pattern pattern) {
        return pattern.matcher(id).matches() ? Optional.of(new VideoLink(platform, id, false)) : Optional.empty();
    }

    // vm.tiktok.com, vt.tiktok.com and fb.watch: we keep the code and never open the link to resolve it.
    private static Optional<VideoLink> shortCode(String platform, String code) {
        return SHORT_CODE.matcher(code).matches() ? Optional.of(new VideoLink(platform, code, true)) : Optional.empty();
    }

    // "/watch/" and "/watch" both become ["watch"].
    private static List<String> segments(String rawPath) {
        if (rawPath == null) {
            return List.of();
        }
        return Arrays.stream(rawPath.split("/")).filter(s -> !s.isEmpty()).toList();
    }

    // The first value of a query parameter, so extras like ?si=... or &t=10s are simply ignored.
    private static Optional<String> queryParam(String rawQuery, String name) {
        if (rawQuery == null) {
            return Optional.empty();
        }
        String prefix = name + "=";
        return Arrays.stream(rawQuery.split("&"))
                .filter(pair -> pair.startsWith(prefix))
                .map(pair -> pair.substring(prefix.length()))
                .findFirst();
    }
}
