package com.gaming.stream.controller;

import com.gaming.stream.enums.StreamStatus;
import com.gaming.stream.security.JwtAuthConverter;
import com.gaming.stream.security.SecurityConfig;
import com.gaming.stream.service.StreamService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.UUID;

import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StreamController.class)
@Import({SecurityConfig.class, JwtAuthConverter.class})
class StreamControllerSecurityTest {

    private static final String BODY = """
            {"title":"Ranked","gameCode":"valorant","gameName":"Valorant",
             "platform":"TWITCH","streamUrl":"https://www.twitch.tv/neo"}
            """;

    @Autowired MockMvc mvc;
    @MockitoBean StreamService service;
    @MockitoBean JwtDecoder decoder;

    private RequestPostProcessor as(String role) {
        return jwt().jwt(j -> j.subject(UUID.randomUUID().toString()))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Test
    void visitorCanBrowse() throws Exception {
        mvc.perform(get("/api/streams")).andExpect(status().isOk());
    }

    @Test
    void visitorCanListTheStreamsOfOnePlayer() throws Exception {
        UUID player = UUID.randomUUID();
        mvc.perform(get("/api/streams").param("streamerId", player.toString()).param("status", "LIVE"))
                .andExpect(status().isOk());
        verify(service).list(StreamStatus.LIVE, player, null, null, null, 0, 12);
    }

    @Test
    void visitorCannotCreateOrSeeMyStreams() throws Exception {
        mvc.perform(post("/api/streams").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/streams/my-streams")).andExpect(status().isUnauthorized());
    }

    @Test
    void coachCannotCreate() throws Exception {
        mvc.perform(post("/api/streams").with(as("COACH")).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden());
    }

    @Test
    void playerAndAdminCanCreate() throws Exception {
        for (String role : new String[]{"PLAYER", "ADMIN"}) {
            mvc.perform(post("/api/streams").with(as(role)).contentType(MediaType.APPLICATION_JSON).content(BODY))
                    .andExpect(status().isCreated());
        }
    }

    @Test
    void invalidBodyIsRejected() throws Exception {
        mvc.perform(post("/api/streams").with(as("PLAYER")).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void playerCannotUseAdminEndpoints() throws Exception {
        mvc.perform(get("/api/admin/streams").with(as("PLAYER"))).andExpect(status().isForbidden());
    }
}
