package com.gaming.stream.controller;

import com.gaming.stream.config.MediaProperties;
import com.gaming.stream.dto.BroadcastInfo;
import com.gaming.stream.dto.PlaybackInfo;
import com.gaming.stream.dto.StreamCreated;
import com.gaming.stream.dto.StreamResponse;
import com.gaming.stream.enums.MediaState;
import com.gaming.stream.enums.Platform;
import com.gaming.stream.enums.StreamStatus;
import com.gaming.stream.media.BroadcastService;
import com.gaming.stream.media.MediaAuthService;
import com.gaming.stream.media.MediaSynchronizer;
import com.gaming.stream.media.MediaTestData;
import com.gaming.stream.security.InternalSecurityConfig;
import com.gaming.stream.security.JwtAuthConverter;
import com.gaming.stream.security.SecurityConfig;
import com.gaming.stream.service.StreamService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({StreamController.class, BroadcastController.class, InternalMediaController.class})
@Import({SecurityConfig.class, InternalSecurityConfig.class, JwtAuthConverter.class, NativeBroadcastSecurityTest.Config.class})
class NativeBroadcastSecurityTest {

    @TestConfiguration
    static class Config {
        @Bean
        @Primary
        MediaProperties testMediaProperties() {
            return MediaTestData.PROPERTIES;
        }
    }

    private static final UUID ID = UUID.randomUUID();
    private static final String AUTH = """
            {"user":"","password":"k","token":"","ip":"1.2.3.4","action":"publish","path":"live/x",
             "protocol":"rtmp","id":"1","query":"pass=k","userAgent":"obs"}
            """;

    @Autowired MockMvc mvc;
    @MockitoBean StreamService streams;
    @MockitoBean BroadcastService broadcasts;
    @MockitoBean MediaAuthService mediaAuth;
    @MockitoBean MediaSynchronizer synchronizer;
    @MockitoBean JwtDecoder decoder;

    private RequestPostProcessor as(String role) {
        return jwt().jwt(j -> j.subject(UUID.randomUUID().toString()))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private static StreamResponse response() {
        return new StreamResponse(ID, UUID.randomUUID(), "neo", "Ranked", null, "valorant", "Valorant",
                Platform.NATIVE, null, null, null, StreamStatus.CREATED, null, null, null, 0,
                new PlaybackInfo("w", "h", MediaState.WAITING, false));
    }

    @Test
    void creationReturnsTheUsualFieldsPlusTheKeyOnce() throws Exception {
        when(streams.create(any(), any())).thenReturn(new StreamCreated(response(), new BroadcastInfo(ID,
                StreamStatus.CREATED, MediaState.WAITING, "rtmp://x/live", "live/" + ID, ID + "?pass=k", null, false,
                null, 60, List.of())));
        mvc.perform(post("/api/streams").with(as("PLAYER")).contentType(MediaType.APPLICATION_JSON).content("""
                        {"title":"Ranked","gameCode":"valorant","gameName":"Valorant","platform":"NATIVE"}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(ID.toString()))
                .andExpect(jsonPath("$.broadcast.streamKey").value(ID + "?pass=k"));
    }

    @Test
    void publicDetailsNeverContainAKey() throws Exception {
        when(streams.get(ID)).thenReturn(response());
        mvc.perform(get("/api/streams/" + ID)).andExpect(status().isOk())
                .andExpect(jsonPath("$.playback.webrtcUrl").value("w"))
                .andExpect(jsonPath("$.broadcast").doesNotExist())
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("pass"))));
    }

    @Test
    void anExternalStreamStillNeedsItsUrl() throws Exception {
        mvc.perform(post("/api/streams").with(as("PLAYER")).contentType(MediaType.APPLICATION_JSON).content("""
                        {"title":"Ranked","gameCode":"valorant","gameName":"Valorant","platform":"TWITCH"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("streamUrl"));
    }

    @Test
    void obsSettingsNeedAStreamerAccount() throws Exception {
        mvc.perform(get("/api/streams/" + ID + "/broadcast")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/streams/" + ID + "/broadcast/key")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/streams/" + ID + "/broadcast/key").with(as("COACH"))).andExpect(status().isForbidden());
        mvc.perform(post("/api/streams/" + ID + "/broadcast/key").with(as("PLAYER"))).andExpect(status().isOk());
    }

    @Test
    void onlyTheMediaServerReachesTheInternalEndpoints() throws Exception {
        for (String url : new String[]{"/internal/mediamtx/auth", "/internal/mediamtx/events"}) {
            mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(AUTH)).andExpect(status().isUnauthorized());
            mvc.perform(post(url).with(httpBasic("mediamtx", "wrong")).contentType(MediaType.APPLICATION_JSON).content(AUTH))
                    .andExpect(status().isUnauthorized());
            mvc.perform(post(url).with(as("ADMIN")).contentType(MediaType.APPLICATION_JSON).content(AUTH))
                    .andExpect(status().isForbidden());
        }
        verifyNoInteractions(mediaAuth, synchronizer);
    }

    @Test
    void theMediaServerGetsAYesOrANo() throws Exception {
        when(mediaAuth.isAllowed(any())).thenReturn(true, false);
        for (int expected : new int[]{200, 401}) {
            mvc.perform(post("/internal/mediamtx/auth").with(httpBasic("mediamtx", MediaTestData.SECRET))
                    .contentType(MediaType.APPLICATION_JSON).content(AUTH)).andExpect(status().is(expected));
        }
        mvc.perform(post("/internal/mediamtx/events").with(httpBasic("mediamtx", MediaTestData.SECRET))
                .contentType(MediaType.APPLICATION_JSON).content("{\"event\":\"online\",\"path\":\"live/x\"}"))
                .andExpect(status().isNoContent());
        verify(synchronizer).onHook("online", "live/x");
    }
}
