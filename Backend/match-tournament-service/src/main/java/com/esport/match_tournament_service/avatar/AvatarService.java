package com.esport.match_tournament_service.avatar;

import com.esport.match_tournament_service.entity.Player;
import com.esport.match_tournament_service.repository.PlayerRepository;
import com.esport.match_tournament_service.service.PlayerService;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/** Avatar d'un joueur : image de la galerie (24 choix) ou image téléversée (≤ 300 Ko, PNG / JPEG / WebP). */
@Service
@RequiredArgsConstructor
public class AvatarService {

    public static final int MAX_BYTES = 300 * 1024;
    private static final Pattern PRESET = Pattern.compile("^av-(0[1-9]|1[0-9]|2[0-4])$");

    public record StoredImage(String contentType, byte[] data) {}

    private final PlayerRepository playerRepository;
    private final PlayerService playerService;
    private final JdbcTemplate jdbc;

    @Transactional
    public String choosePreset(String key) {
        if (key == null || !PRESET.matcher(key).matches()) {
            throw new IllegalArgumentException("Avatar inconnu : choisis-en un de av-01 à av-24");
        }
        Player player = playerService.ensureCurrent();
        deleteImage(player.getId());
        return save(player, key);
    }

    @Transactional
    public String upload(byte[] data) {
        if (data == null || data.length == 0) throw new IllegalArgumentException("L'image est vide");
        if (data.length > MAX_BYTES) throw new IllegalArgumentException("L'image est trop lourde (300 Ko maximum)");
        String type = sniff(data);
        if (type == null) throw new IllegalArgumentException("Format d'image refusé : utilise PNG, JPEG ou WebP");
        Player player = playerService.ensureCurrent();
        deleteImage(player.getId());
        jdbc.update("insert into player_avatar_images (player_id, content_type, data) values (?, ?, ?)",
                player.getId(), type, data);
        return save(player, "custom:" + System.currentTimeMillis());
    }

    @Transactional
    public void reset() {
        Player player = playerService.ensureCurrent();
        deleteImage(player.getId());
        save(player, null);
    }

    /** Appelé quand un compte est supprimé : l'image téléversée ne doit pas survivre au compte. */
    @Transactional
    public void clear(Player player) {
        deleteImage(player.getId());
        player.setAvatar(null);
    }

    @Transactional(readOnly = true)
    public Optional<StoredImage> image(String playerId) {
        List<StoredImage> rows = jdbc.query(
                "select i.content_type, i.data from player_avatar_images i join players p on p.id = i.player_id "
                        + "where i.player_id = ? and p.status <> 'DELETED'",
                (rs, n) -> new StoredImage(rs.getString(1), rs.getBytes(2)), playerId);
        return rows.stream().findFirst();
    }

    /** Seuls les joueurs qui ont choisi un avatar sont listés : les autres gardent celui par défaut. */
    @Transactional(readOnly = true)
    public Map<String, String> overrides() {
        Map<String, String> result = new LinkedHashMap<>();
        jdbc.query("select id, avatar from players where avatar is not null and status <> 'DELETED'",
                rs -> { result.put(rs.getString(1), rs.getString(2)); });
        return result;
    }

    private String save(Player player, String avatar) {
        player.setAvatar(avatar);
        playerRepository.save(player);
        return avatar;
    }

    private void deleteImage(String playerId) {
        jdbc.update("delete from player_avatar_images where player_id = ?", playerId);
    }

    /** Type réel de l'image d'après ses premiers octets (on ne se fie pas au type annoncé par le client). */
    static String sniff(byte[] d) {
        if (d.length > 8 && (d[0] & 0xFF) == 0x89 && d[1] == 'P' && d[2] == 'N' && d[3] == 'G') return "image/png";
        if (d.length > 3 && (d[0] & 0xFF) == 0xFF && (d[1] & 0xFF) == 0xD8 && (d[2] & 0xFF) == 0xFF) return "image/jpeg";
        if (d.length > 12 && d[0] == 'R' && d[1] == 'I' && d[2] == 'F' && d[3] == 'F'
                && d[8] == 'W' && d[9] == 'E' && d[10] == 'B' && d[11] == 'P') return "image/webp";
        return null;
    }
}
