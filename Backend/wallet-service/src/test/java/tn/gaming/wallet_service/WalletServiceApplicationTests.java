package tn.gaming.wallet_service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.web.server.ResponseStatusException;
import tn.gaming.wallet_service.event.InventoryEvent;
import tn.gaming.wallet_service.event.InventoryEventListener;
import tn.gaming.wallet_service.event.MatchFinishedEvent;
import tn.gaming.wallet_service.event.MatchFinishedListener;
import tn.gaming.wallet_service.service.WalletService;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"eureka.client.enabled=false", "spring.rabbitmq.listener.simple.auto-startup=false", "spring.jpa.show-sql=false"})
@AutoConfigureMockMvc
class WalletServiceApplicationTests {

    @Autowired MockMvc mvc;
    @Autowired WalletService wallets;
    @Autowired MatchFinishedListener matches;
    @Autowired InventoryEventListener inventory;

    private static RequestPostProcessor user(String id, String role) {
        return jwt().jwt(j -> j.subject(id)).authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Test
    void portefeuilleOuvertALaPremiereVisite() throws Exception {
        for (int i = 0; i < 2; i++) {   // la deuxième visite ne redonne pas les coins de bienvenue
            mvc.perform(get("/api/wallets/player/anis").with(user("anis", "PLAYER")))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.balance").value(500));
        }
        mvc.perform(get("/api/wallets/player/anis/transactions").with(user("anis", "PLAYER")))
                .andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].type").value("WELCOME"));
    }

    @Test
    void chacunSonPortefeuille() throws Exception {
        wallets.open("sana");
        mvc.perform(get("/api/wallets/player/sana")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/wallets/player/sana").with(user("karim", "PLAYER"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/wallets/player/sana/transactions").with(user("karim", "PLAYER"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/wallets/player/sana").with(user("chef", "ADMIN"))).andExpect(status().isOk());
        // un joueur ne se crédite pas lui-même et ne voit pas les pages de l'admin
        mvc.perform(put("/api/wallets/player/sana/credit").param("amount", "999").with(user("sana", "PLAYER"))).andExpect(status().isForbidden());
        mvc.perform(post("/api/wallets/admin/credit").param("playerId", "sana").param("amount", "999").with(user("sana", "PLAYER"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/wallets").with(user("sana", "PLAYER"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/wallets/admin/wallets").with(user("sana", "PLAYER"))).andExpect(status().isForbidden());
        assertThat(wallets.findByPlayer("sana").getBalance()).isEqualTo(500);
    }

    @Test
    void creditAdminEcritDansLHistorique() throws Exception {
        mvc.perform(post("/api/wallets/admin/credit").param("playerId", "mouna").param("amount", "250").with(user("chef", "ADMIN")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.balance").value(750));
        mvc.perform(post("/api/wallets/admin/credit").param("playerId", "mouna").param("amount", "-5").with(user("chef", "ADMIN")))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/wallets/player/mouna/transactions").with(user("mouna", "PLAYER")))
                .andExpect(jsonPath("$", hasSize(2))).andExpect(jsonPath("$[0].type").value("ADMIN_CREDIT"));
    }

    @Test
    void victoireRecompenseeUneSeuleFois() {
        MatchFinishedEvent event = new MatchFinishedEvent(12L, "rami", "rami", "Rami", "Yassine");
        matches.onMatchFinished(event);
        matches.onMatchFinished(event);   // RabbitMQ peut livrer deux fois le même message
        assertThat(wallets.findByPlayer("rami").getBalance()).isEqualTo(550);
    }

    @Test
    void achatsSimultanesSansDepasserLeSolde() {
        wallets.open("nour");   // 500 coins : un seul débit de 300 peut passer
        AtomicInteger refused = new AtomicInteger();
        IntStream.range(0, 4).parallel().forEach(i -> {
            try { wallets.debit("nour", 300); } catch (ResponseStatusException e) { refused.incrementAndGet(); }
        });
        assertThat(refused.get()).isEqualTo(3);
        assertThat(wallets.findByPlayer("nour").getBalance()).isEqualTo(200);
    }

    @Test
    void evenementDuStoreDansLHistorique() throws Exception {
        InventoryEvent e = new InventoryEvent();
        e.setType("PURCHASE"); e.setPlayerId("hedi"); e.setItemName("Ninja Skin"); e.setAmount(300); e.setOccurredAt("2026-12-28T20:00:00");
        inventory.onInventoryEvent(e);
        mvc.perform(get("/api/wallets/player/hedi/transactions").with(user("hedi", "PLAYER")))
                .andExpect(jsonPath("$[0].itemName").value("Ninja Skin"));
    }

    @Test
    void crudAdministrateurValide() throws Exception {
        String body = "{\"playerId\":\"%s\",\"balance\":%d}";
        mvc.perform(post("/api/wallets").contentType("application/json").content(body.formatted("", 10)).with(user("chef", "ADMIN")))
                .andExpect(status().isBadRequest()).andExpect(content().contentType("application/problem+json"));
        mvc.perform(post("/api/wallets").contentType("application/json").content(body.formatted("crud-admin", -1)).with(user("chef", "ADMIN"))).andExpect(status().isBadRequest());
        mvc.perform(post("/api/wallets").contentType("application/json").content(body.formatted("crud-admin", 40)).with(user("chef", "ADMIN")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.balance").value(40));
        mvc.perform(post("/api/wallets").contentType("application/json").content(body.formatted("crud-admin", 40)).with(user("chef", "ADMIN"))).andExpect(status().isConflict());
        mvc.perform(delete("/api/wallets/" + wallets.findByPlayer("crud-admin").getId()).with(user("chef", "ADMIN"))).andExpect(status().isNoContent());
        mvc.perform(get("/api/wallets/999999").with(user("chef", "ADMIN"))).andExpect(status().isNotFound());
    }
}
