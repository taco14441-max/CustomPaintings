package dev.custompaintings;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Loads images in the background and uploads them as smooth (not pixelated) textures. */
public final class Textures {
    private static final Map<String, Slot> CACHE = new HashMap<>();
    private static final ExecutorService LOADER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "custompaintings-loader");
        t.setDaemon(true);
        return t;
    });
    private static int next;

    public static class Slot {
        public Identifier id;  // null while loading or if loading failed
        public boolean failed;
        public int width, height;
    }

    private interface Source {
        BufferedImage load() throws Exception;
    }

    /** Linear filtering is what stops the picture looking like pixel art. */
    private static class SmoothTexture extends NativeImageBackedTexture {
        SmoothTexture(String name, NativeImage image) {
            super(() -> name, image);
            this.sampler = RenderSystem.getSamplerCache().get(FilterMode.LINEAR);
        }
    }

    public static Slot painting(Path file, int w, int h, ImageProcessing.Mode mode) {
        return get(file + "|" + w + "x" + h + "|" + mode,
                () -> ImageProcessing.forPainting(file, w, h, mode));
    }

    public static Slot thumbnail(Path file) {
        long stamp;
        try {
            stamp = Files.getLastModifiedTime(file).toMillis();
        } catch (Exception e) {
            stamp = 0;
        }
        return get(file + "|thumb|" + stamp, () -> ImageProcessing.thumbnail(file, 256));
    }

    private static Slot get(String key, Source source) {
        Slot existing = CACHE.get(key);
        if (existing != null) return existing;
        Slot slot = new Slot();
        CACHE.put(key, slot);
        LOADER.execute(() -> {
            try {
                BufferedImage img = source.load();
                int w = img.getWidth(), h = img.getHeight();
                int[] pixels = img.getRGB(0, 0, w, h, null, 0, w);
                MinecraftClient.getInstance().execute(() -> upload(slot, pixels, w, h));
            } catch (Throwable e) {
                System.err.println("[CustomPaintings] Could not load " + key + ": " + e);
                MinecraftClient.getInstance().execute(() -> slot.failed = true);
            }
        });
        return slot;
    }

    private static void upload(Slot slot, int[] pixels, int w, int h) {
        NativeImage image = new NativeImage(w, h, false);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) image.setColorArgb(x, y, pixels[y * w + x]);
        }
        Identifier id = Identifier.of("custompaintings", "dynamic/" + next++);
        MinecraftClient.getInstance().getTextureManager().registerTexture(id, new SmoothTexture(id.toString(), image));
        slot.width = w;
        slot.height = h;
        slot.id = id;
    }
}
