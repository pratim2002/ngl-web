package com.ngl.api.submission;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class VideoLinksTest {

    @ParameterizedTest(name = "{0}")
    @CsvSource({
            // url,                                                  platform,  id,                  shortLink
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ,             youtube,   dQw4w9WgXcQ,         false",
            "https://youtu.be/dQw4w9WgXcQ?si=Ab12Cd34Ef56Gh78,        youtube,   dQw4w9WgXcQ,         false",
            "https://m.youtube.com/watch?v=dQw4w9WgXcQ&t=10s,         youtube,   dQw4w9WgXcQ,         false",
            "https://www.youtube.com/shorts/aB3_x-Yz9Qw,              youtube,   aB3_x-Yz9Qw,         false",
            "https://www.youtube.com/live/Lv3_x-Yz9Qw?si=abc,         youtube,   Lv3_x-Yz9Qw,         false",
            "HTTPS://www.youtube.com/watch?v=dQw4w9WgXcQ,             youtube,   dQw4w9WgXcQ,         false",
            "https://WWW.YouTube.com/watch?v=dQw4w9WgXcQ,             youtube,   dQw4w9WgXcQ,         false",
            "https://www.instagram.com/reel/C8xYz12AbCd/?igsh=MTc4,   instagram, C8xYz12AbCd,         false",
            "https://www.instagram.com/reels/C8xYz12AbCd/,            instagram, C8xYz12AbCd,         false",
            "https://www.tiktok.com/@bikash.beats/video/7345678901234567890?lang=en, tiktok, 7345678901234567890, false",
            "https://vm.tiktok.com/ZMabc123/,                         tiktok,    ZMabc123,            true",
            "https://vt.tiktok.com/ZSxyz789/,                         tiktok,    ZSxyz789,            true",
            "https://www.facebook.com/watch/?v=1234567890123456,      facebook,  1234567890123456,    false",
            "https://www.facebook.com/nglnepal/videos/987654321012345/, facebook, 987654321012345,    false",
            "https://www.facebook.com/nglnepal/videos/beatbox-night-2026/987654321012345/, facebook, 987654321012345, false",
            "https://fb.watch/abCD12_xY/,                             facebook,  abCD12_xY,           true",
    })
    void acceptedLinksGiveThePlatformIdAndWhetherItIsAShortLink(
            String url, String platform, String id, boolean shortLink) {
        assertThat(VideoLinks.parse(url)).contains(new VideoLink(platform, id, shortLink));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {
            "http://www.youtube.com/watch?v=dQw4w9WgXcQ",
            "https://youtube.com.evil.example/watch?v=dQw4w9WgXcQ",
            "https://evilyoutube.com/watch?v=dQw4w9WgXcQ",
            "https://evil.example/?next=https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            "javascript:alert(1)",
            "https://www.youtube.com/watch",
            "https://www.youtube.com/",
            "https://www.youtube.com/embed/dQw4w9WgXcQ",
            "https://user:pass@www.youtube.com/watch?v=dQw4w9WgXcQ",
            "https://www.youtube.com:8443/watch?v=dQw4w9WgXcQ",
            "https://www.youtube.com:443/watch?v=dQw4w9WgXcQ",
            "https://www.youtube.com./watch?v=dQw4w9WgXcQ",
            "https://www.youtube.com/watch?v=dQw4w9WgXc",
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ%27",
            "https://www.tiktok.com/@bikash.beats/video/notanumber",
            "https://www.facebook.com/watch/?v=abc",
            "https://www.facebook.com/nglnepal/videos/beatbox-night/notanumber/",
            "check out my video",
            "www.youtube.com/watch?v=dQw4w9WgXcQ",
    })
    @NullAndEmptySource
    void rejectedLinks(String url) {
        assertThat(VideoLinks.parse(url)).isEmpty();
    }
}
