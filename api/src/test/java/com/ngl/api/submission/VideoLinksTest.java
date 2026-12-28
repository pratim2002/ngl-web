package com.ngl.api.submission;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class VideoLinksTest {

    @ParameterizedTest(name = "{0}")
    @CsvSource({
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ,             youtube.com,   dQw4w9WgXcQ",
            "https://youtu.be/dQw4w9WgXcQ?si=Ab12Cd34Ef56Gh78,        youtube.com,   dQw4w9WgXcQ",
            "https://m.youtube.com/watch?v=dQw4w9WgXcQ&t=10s,         youtube.com,   dQw4w9WgXcQ",
            "https://www.youtube.com/shorts/aB3_x-Yz9Qw,              youtube.com,   aB3_x-Yz9Qw",
            "https://www.instagram.com/reel/C8xYz12AbCd/?igsh=MTc4,   instagram.com, C8xYz12AbCd",
            "https://www.tiktok.com/@bikash.beats/video/7345678901234567890?lang=en, tiktok.com, 7345678901234567890",
            "https://vm.tiktok.com/ZMabc123/,                         vm.tiktok.com, ZMabc123",
            "https://www.facebook.com/watch/?v=1234567890123456,      facebook.com,  1234567890123456",
            "https://www.facebook.com/nglnepal/videos/987654321012345/, facebook.com, 987654321012345",
            "https://fb.watch/abCD12_xY/,                             fb.watch,      abCD12_xY",
            "https://WWW.YouTube.com/watch?v=dQw4w9WgXcQ,             youtube.com,   dQw4w9WgXcQ",
    })
    void acceptedLinksGiveTheHostAndId(String url, String host, String id) {
        assertThat(VideoLinks.parse(url)).contains(new VideoLink(host, id));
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
            "https://user:pass@www.youtube.com/watch?v=dQw4w9WgXcQ",
            "https://www.youtube.com:8443/watch?v=dQw4w9WgXcQ",
            "https://www.youtube.com:443/watch?v=dQw4w9WgXcQ",
            "https://www.youtube.com./watch?v=dQw4w9WgXcQ",
            "https://www.youtube.com/watch?v=dQw4w9WgXc",
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ%27",
            "https://www.tiktok.com/@bikash.beats/video/notanumber",
            "https://www.facebook.com/watch/?v=abc",
            "check out my video",
            "www.youtube.com/watch?v=dQw4w9WgXcQ",
    })
    @NullAndEmptySource
    void rejectedLinks(String url) {
        assertThat(VideoLinks.parse(url)).isEmpty();
    }
}
