package com.gaming.stream.service;

import com.gaming.stream.config.AppProperties;
import com.gaming.stream.enums.Platform;
import com.gaming.stream.exception.ApiException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlatformUrlServiceTest {

    private final PlatformUrlService urls =
            new PlatformUrlService(new AppProperties("localhost", List.of("http://localhost:4200"), false));

    @Test
    void readsChannelAndVideoId() {
        assertThat(urls.streamRef(Platform.TWITCH, "https://www.twitch.tv/neo_live")).isEqualTo("neo_live");
        assertThat(urls.streamRef(Platform.YOUTUBE_LIVE, "https://youtu.be/dQw4w9WgXcQ")).isEqualTo("dQw4w9WgXcQ");
        assertThat(urls.streamRef(Platform.YOUTUBE_LIVE, "https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=1"))
                .isEqualTo("dQw4w9WgXcQ");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "http://www.twitch.tv/neo", "https://evil.com/neo", "https://www.twitch.tv.evil.com/neo",
            "https://user@www.twitch.tv/neo", "https://www.twitch.tv:8443/neo", "javascript:alert(1)",
            "https://www.twitch.tv/neo&parent=evil.com"})
    void rejectsUnsafeUrls(String url) {
        assertThatThrownBy(() -> urls.streamRef(Platform.TWITCH, url)).isInstanceOf(ApiException.class);
    }
}
