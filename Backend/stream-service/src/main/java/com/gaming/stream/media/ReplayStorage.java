package com.gaming.stream.media;

import com.gaming.stream.config.MediaProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.regex.Pattern;

/** Replay videos on disk. The database stores only the file name. */
@Slf4j
@Component
public class ReplayStorage {

    private static final Pattern NAME = Pattern.compile("^[0-9a-f-]{36}\\.mp4$");

    private final Path directory;

    public ReplayStorage(MediaProperties properties) {
        this.directory = Path.of(properties.replayDir()).toAbsolutePath().normalize();
    }

    /** A new, unused file name. */
    public String newName() {
        return UUID.randomUUID() + ".mp4";
    }

    public Path file(String name) {
        if (!NAME.matcher(name).matches()) {
            throw new IllegalArgumentException("Not a replay file name");
        }
        return directory.resolve(name);
    }

    public void prepare() throws IOException {
        Files.createDirectories(directory);
    }

    public void delete(String name) {
        try {
            Files.deleteIfExists(file(name));
        } catch (IOException e) {
            log.warn("Replay file {} could not be deleted: {}", name, e.getMessage());
        }
    }
}
