package com.gaming.stream.service;

import com.gaming.stream.config.AppProperties;
import com.gaming.stream.enums.Platform;
import com.gaming.stream.exception.ApiException;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The only place that accepts external URLs and builds embed URLs. */
@Service
public class PlatformUrlService {

    private static final Set<String> TWITCH_HOSTS = Set.of("www.twitch.tv", "twitch.tv");
    private static final Set<String> YOUTUBE_HOSTS = Set.of("www.youtube.com", "youtube.com");
    private static final Set<String> THUMBNAIL_HOSTS = Set.of("i.ytimg.com", "static-cdn.jtvnw.net");

    private static final Pattern TWITCH_CHANNEL = Pattern.compile("^/([A-Za-z0-9_]{3,25})/?$");
    private static final Pattern TWITCH_VIDEO = Pattern.compile("^/videos/(\\d{1,20})/?$");
    private static final Pattern YOUTUBE_ID = Pattern.compile("^[A-Za-z0-9_-]{11}$");
    private static final Pattern YOUTUBE_LIVE_PATH = Pattern.compile("^/live/([A-Za-z0-9_-]{11})/?$");
    private static final Pattern YOUTUBE_QUERY = Pattern.compile("(?:^|&)v=([A-Za-z0-9_-]{11})(?:&|$)");

    private final AppProperties properties;

    public PlatformUrlService(AppProperties properties) {
        this.properties = properties;
    }

    /** Returns the Twitch channel name or the YouTube video ID. */
    public String streamRef(Platform platform, String url) {
        URI uri = parse(url);
        String ref = switch (platform) {
            case TWITCH -> TWITCH_HOSTS.contains(host(uri)) ? group(TWITCH_CHANNEL, uri.getPath()) : null;
            case YOUTUBE_LIVE -> youtubeId(uri);
            case NATIVE -> null; // has no external address
        };
        if (ref == null) {
            throw ApiException.badRequest("Not a valid " + platform + " stream URL");
        }
        return ref;
    }

    public void checkReplayUrl(Platform platform, String url) {
        URI uri = parse(url);
        boolean valid = switch (platform) {
            case TWITCH -> TWITCH_HOSTS.contains(host(uri)) && group(TWITCH_VIDEO, uri.getPath()) != null;
            case YOUTUBE_LIVE -> youtubeId(uri) != null;
            case NATIVE -> false; // created from recordings only
        };
        if (!valid) {
            throw ApiException.badRequest("Not a valid " + platform + " replay URL");
        }
    }

    public void checkThumbnailUrl(String url) {
        if (url != null && !url.isBlank() && !THUMBNAIL_HOSTS.contains(host(parse(url)))) {
            throw ApiException.badRequest("Thumbnail must come from YouTube or Twitch image servers");
        }
    }

    public String embedUrl(Platform platform, String ref) {
        return switch (platform) {
            case TWITCH -> "https://player.twitch.tv/?channel=" + ref + "&parent=" + properties.twitchParent();
            case YOUTUBE_LIVE -> "https://www.youtube.com/embed/" + ref;
            case NATIVE -> null;
        };
    }

    public String thumbnailUrl(Platform platform, String ref) {
        return switch (platform) {
            case TWITCH -> "https://static-cdn.jtvnw.net/previews-ttv/live_user_"
                    + ref.toLowerCase(Locale.ROOT) + "-640x360.jpg";
            case YOUTUBE_LIVE -> "https://i.ytimg.com/vi/" + ref + "/hqdefault.jpg";
            case NATIVE -> null;
        };
    }

    private URI parse(String url) {
        try {
            URI uri = new URI(url.trim());
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null
                    || uri.getUserInfo() != null || uri.getPort() != -1) {
                throw ApiException.badRequest("Only plain https URLs are accepted");
            }
            return uri;
        } catch (URISyntaxException e) {
            throw ApiException.badRequest("Malformed URL");
        }
    }

    private String host(URI uri) {
        return uri.getHost().toLowerCase(Locale.ROOT);
    }

    private String youtubeId(URI uri) {
        String path = uri.getPath();
        if ("youtu.be".equals(host(uri))) {
            String id = path.length() > 1 ? path.substring(1) : "";
            return YOUTUBE_ID.matcher(id).matches() ? id : null;
        }
        if (!YOUTUBE_HOSTS.contains(host(uri))) {
            return null;
        }
        if ("/watch".equals(path) && uri.getQuery() != null) {
            Matcher m = YOUTUBE_QUERY.matcher(uri.getQuery());
            return m.find() ? m.group(1) : null;
        }
        return group(YOUTUBE_LIVE_PATH, path);
    }

    private String group(Pattern pattern, String value) {
        Matcher m = pattern.matcher(value == null ? "" : value);
        return m.matches() ? m.group(1) : null;
    }
}
