package tn.gaming.store_inventory_service;

import com.jayway.jsonpath.JsonPath;
import feign.FeignException;
import feign.Request;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tn.gaming.store_inventory_service.client.WalletClient;
import tn.gaming.store_inventory_service.entity.InventoryItem;
import tn.gaming.store_inventory_service.event.EventPublisher;
import tn.gaming.store_inventory_service.repository.InventoryItemRepository;

import java.util.Map;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"eureka.client.enabled=false", "spring.rabbitmq.listener.simple.auto-startup=false", "spring.jpa.show-sql=false"})
@AutoConfigureMockMvc
class StoreInventoryServiceApplicationTests {

    @Autowired MockMvc mvc;
    @Autowired InventoryItemRepository inventory;
    @MockitoBean WalletClient wallet;
    @MockitoBean EventPublisher events;

    private static RequestPostProcessor user(String id, String role) {
        return jwt().jwt(j -> j.subject(id)).authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }
    private ResultActions buy(String me, String forPlayer, long item) throws Exception {
        String body = forPlayer == null ? "{\"storeItemId\":%d}".formatted(item) : "{\"playerId\":\"%s\",\"storeItemId\":%d}".formatted(forPlayer, item);
        return mvc.perform(post("/api/inventory/purchase").contentType(MediaType.APPLICATION_JSON).content(body).with(user(me, "PLAYER")));
    }
    private int bought(String me, long item) throws Exception {
        return JsonPath.read(buy(me, null, item).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }

    @Test
    void acheterEquiperRembourser() throws Exception {
        int dragon = bought("anis", 1), ninja = bought("anis", 2);
        verify(wallet).debit("anis", 500);
        buy("anis", null, 1).andExpect(status().isConflict());
        mvc.perform(put("/api/inventory/" + dragon + "/equip").with(user("anis", "PLAYER"))).andExpect(status().isOk());
        mvc.perform(put("/api/inventory/" + ninja + "/equip").with(user("anis", "PLAYER"))).andExpect(status().isOk());
        // un seul SKIN équipé, visible sans connexion (profil public)
        mvc.perform(get("/api/inventory/player/anis/equipped")).andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].name").value("Ninja Skin"));
        mvc.perform(delete("/api/inventory/" + ninja + "/refund").with(user("anis", "PLAYER"))).andExpect(status().isOk());
        mvc.perform(delete("/api/inventory/" + ninja + "/refund").with(user("anis", "PLAYER"))).andExpect(status().isNotFound());
        verify(wallet, times(1)).credit("anis", 300);
    }

    @Test
    void chacunSonInventaire() throws Exception {
        int badge = bought("sana", 3);
        mvc.perform(get("/api/inventory/player/sana")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/inventory/player/sana").with(user("karim", "PLAYER"))).andExpect(status().isForbidden());
        // un en-tête inventé par le client ne donne aucun droit
        mvc.perform(get("/api/inventory/player/sana").header("X-User-Roles", "ADMIN").with(user("karim", "PLAYER"))).andExpect(status().isForbidden());
        mvc.perform(delete("/api/inventory/" + badge + "/refund").with(user("karim", "PLAYER"))).andExpect(status().isForbidden());
        buy("karim", "sana", 4).andExpect(status().isForbidden());
    }

    @Test
    void soldeInsuffisantOuWalletArrete() throws Exception {
        Request request = Request.create(Request.HttpMethod.PUT, "/", Map.of(), null, null, null);
        when(wallet.debit(eq("pauvre"), anyInt())).thenThrow(new FeignException.BadRequest("", request, null, null));
        when(wallet.debit(eq("panne"), anyInt())).thenThrow(new FeignException.ServiceUnavailable("", request, null, null));
        buy("pauvre", null, 1).andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").value("Solde insuffisant"));
        buy("panne", null, 1).andExpect(status().isServiceUnavailable());
        assertThat(inventory.findByPlayerId("pauvre")).isEmpty();
    }

    @Test
    void doubleClicUnSeulObjetEtCoinsRendus() {
        IntStream.range(0, 4).parallel().forEach(i -> {
            try { buy("rapide", null, 5); } catch (Exception e) { throw new IllegalStateException(e); }
        });
        assertThat(inventory.findByPlayerId("rapide")).extracting(InventoryItem::getPricePaid).containsExactly(250);
        long debits = mockingDetails(wallet).getInvocations().stream().filter(c -> c.getMethod().getName().equals("debit") && c.getArgument(0).equals("rapide")).count();
        verify(wallet, times((int) debits - 1)).credit("rapide", 250);   // chaque débit en trop est rendu
    }

    @Test
    void catalogueReserveALAdmin() throws Exception {
        String item = "{\"name\":\"Test\",\"type\":\"EMOTE\",\"price\":%d,\"available\":true}";
        mvc.perform(post("/api/store/items").contentType(MediaType.APPLICATION_JSON).content(item.formatted(10)).with(user("anis", "PLAYER"))).andExpect(status().isForbidden());
        mvc.perform(post("/api/store/items").contentType(MediaType.APPLICATION_JSON).content(item.formatted(-10)).with(user("chef", "ADMIN"))).andExpect(status().isBadRequest());
        int id = JsonPath.read(mvc.perform(post("/api/store/items").contentType(MediaType.APPLICATION_JSON).content(item.formatted(10)).with(user("chef", "ADMIN")))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
        bought("mouna", id);
        mvc.perform(delete("/api/store/items/" + id).with(user("chef", "ADMIN"))).andExpect(status().isConflict());   // possédé par un joueur
        mvc.perform(get("/api/store/items")).andExpect(status().isOk());
    }

    @Test
    void photoDUnObjet() throws Exception {
        byte[] png = new byte[2000];
        System.arraycopy(new byte[]{(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1a, '\n'}, 0, png, 0, 8);
        String photo = "/api/store/items/3/image";
        mvc.perform(get("/api/store/items/1/image")).andExpect(status().isOk()).andExpect(content().contentType("image/webp"));   // photo de départ
        mvc.perform(put(photo).content(png)).andExpect(status().isUnauthorized());
        mvc.perform(put(photo).content(png).with(user("anis", "PLAYER"))).andExpect(status().isForbidden());
        mvc.perform(delete(photo).with(user("anis", "PLAYER"))).andExpect(status().isForbidden());
        mvc.perform(put(photo).content(png).with(user("chef", "ADMIN"))).andExpect(status().isOk()).andExpect(jsonPath("$.imageUrl").value(org.hamcrest.Matchers.startsWith(photo + "?v=")));
        // visible par tous, avec le type réel, et gardée quand l'objet est modifié
        mvc.perform(get(photo)).andExpect(status().isOk()).andExpect(content().contentType("image/png")).andExpect(content().bytes(png));
        mvc.perform(put("/api/store/items/3").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Champion Badge\",\"type\":\"BADGE\",\"price\":150,\"available\":true,\"imageUrl\":null}").with(user("chef", "ADMIN")))
                .andExpect(jsonPath("$.imageUrl").isNotEmpty());
        // refusés : du code déguisé en image, un fichier trop lourd, un objet inconnu
        mvc.perform(put(photo).contentType("image/png").content("<svg onload='alert(1)'/>").with(user("chef", "ADMIN"))).andExpect(status().isUnsupportedMediaType());
        mvc.perform(put(photo).content(new byte[501 * 1024]).with(user("chef", "ADMIN"))).andExpect(status().is(413));
        mvc.perform(put("/api/store/items/999/image").content(png).with(user("chef", "ADMIN"))).andExpect(status().isNotFound());
        mvc.perform(delete(photo).with(user("chef", "ADMIN"))).andExpect(status().isOk()).andExpect(jsonPath("$.imageUrl").isEmpty());
        mvc.perform(get(photo)).andExpect(status().isNotFound());
    }

    @Test
    void supprimerUnObjetSupprimeSaPhoto() throws Exception {
        int id = JsonPath.read(mvc.perform(post("/api/store/items").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Photo\",\"type\":\"SKIN\",\"price\":10}").with(user("chef", "ADMIN")))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
        byte[] jpeg = {(byte) 0xff, (byte) 0xd8, (byte) 0xff, 0};
        mvc.perform(put("/api/store/items/" + id + "/image").content(jpeg).with(user("chef", "ADMIN"))).andExpect(status().isOk());
        mvc.perform(delete("/api/store/items/" + id).with(user("chef", "ADMIN"))).andExpect(status().isNoContent());
        mvc.perform(get("/api/store/items/" + id + "/image")).andExpect(status().isNotFound());
    }

    @Test
    void objetsDeCollectionLiesAuxJeux() throws Exception {
        mvc.perform(get("/api/store/items")).andExpect(jsonPath("$[?(@.name=='AWP | Dragon Lore')].gameId").value(3))
                .andExpect(jsonPath("$[?(@.name=='AWP | Dragon Lore')].imageUrl").value("/games/official/counter-strike-2/skin-awp-dragon-lore.webp"));
        // un visuel vient toujours du catalogue des jeux, jamais d'une adresse extérieure
        mvc.perform(post("/api/store/items").contentType(MediaType.APPLICATION_JSON).with(user("chef", "ADMIN"))
                        .content("{\"name\":\"X\",\"type\":\"SKIN\",\"price\":10,\"artworkUrl\":\"https://exemple.org/x.png\"}"))
                .andExpect(status().isBadRequest()).andExpect(content().contentType("application/problem+json"));
    }
}
