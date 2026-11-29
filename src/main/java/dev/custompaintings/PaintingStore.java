package dev.custompaintings;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.stream.Stream;

/** Saves which painting shows which image. Plain Java, no Minecraft classes. */
public class PaintingStore {
    public static class Entry {
        public String image;      // file name inside the "applied" folder
        public String sourceName; // original file name, for display
        public ImageProcessing.Mode mode;
        public String world, dimension, facing;
        public int x, y, z;
    }

    public final Path imagesDir;
    public final Path appliedDir;
    private final Path file;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private final Map<String, Entry> entries = new LinkedHashMap<>();

    public PaintingStore(Path gameDir) {
        imagesDir = gameDir.resolve("custompaintings");
        Path config = gameDir.resolve("config").resolve("custompaintings");
        appliedDir = config.resolve("applied");
        file = config.resolve("paintings.json");
        try {
            Files.createDirectories(imagesDir);
            Files.createDirectories(appliedDir);
        } catch (IOException e) {
            System.err.println("[CustomPaintings] Could not create folders: " + e);
        }
        load();
    }

    private void load() {
        if (!Files.exists(file)) return;
        try {
            Map<String, Entry> saved = gson.fromJson(Files.readString(file, StandardCharsets.UTF_8),
                    new TypeToken<LinkedHashMap<String, Entry>>() {}.getType());
            if (saved != null) saved.forEach((k, v) -> {
                if (v != null && v.image != null) {
                    if (v.mode == null) v.mode = ImageProcessing.Mode.FILL;
                    entries.put(k, v);
                }
            });
        } catch (Exception e) {
            // Keep the unreadable file so the next save does not destroy it.
            System.err.println("[CustomPaintings] Could not read saved paintings: " + e);
            try {
                Files.copy(file, file.resolveSibling("paintings.broken.json"), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ignored) {}
        }
    }

    private void save() throws IOException {
        Path tmp = file.resolveSibling("paintings.json.tmp");
        Files.writeString(tmp, gson.toJson(entries), StandardCharsets.UTF_8);
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
    }

    public Entry get(String key) {
        return entries.get(key);
    }

    public List<Map.Entry<String, Entry>> all() {
        return new ArrayList<>(entries.entrySet());
    }

    public List<Path> listImages() {
        try (Stream<Path> files = Files.list(imagesDir)) {
            return files.filter(Files::isRegularFile)
                    .filter(p -> {
                        String n = p.getFileName().toString().toLowerCase(Locale.ROOT);
                        return n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg");
                    })
                    .sorted(Comparator.comparing(p -> p.getFileName().toString().toLowerCase(Locale.ROOT)))
                    .toList();
        } catch (IOException e) {
            return List.of();
        }
    }

    /** Copies the image so the painting survives the original being moved or deleted. */
    public void apply(String key, Path source, Entry entry) throws IOException {
        byte[] bytes = Files.readAllBytes(source);
        String name = source.getFileName().toString();
        String ext = name.substring(name.lastIndexOf('.')).toLowerCase(Locale.ROOT);
        try {
            entry.image = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(bytes)) + ext;
        } catch (NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
        entry.sourceName = name;
        Files.write(appliedDir.resolve(entry.image), bytes);
        Entry old = entries.put(key, entry);
        save();
        deleteIfUnused(old);
    }

    public void remove(String key) throws IOException {
        Entry old = entries.remove(key);
        save();
        deleteIfUnused(old);
    }

    private void deleteIfUnused(Entry old) throws IOException {
        if (old != null && entries.values().stream().noneMatch(e -> e.image.equals(old.image))) {
            Files.deleteIfExists(appliedDir.resolve(old.image));
        }
    }
}
