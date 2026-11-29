package dev.custompaintings;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;

/** Decodes and resizes images. Plain Java, no Minecraft classes. */
public final class ImageProcessing {
    public enum Mode { FILL, FIT, STRETCH }

    private static final long MAX_PIXELS = 50_000_000L;

    private ImageProcessing() {}

    /** Returns an image with the same shape as a blocksW x blocksH painting. */
    public static BufferedImage forPainting(Path file, int blocksW, int blocksH, Mode mode) throws IOException {
        int longest = Math.max(blocksW, blocksH);
        int target = Math.min(2048, Math.max(512, 256 * longest));
        int w = Math.max(1, target * blocksW / longest);
        int h = Math.max(1, target * blocksH / longest);
        return compose(read(file), w, h, mode);
    }

    /** Whole image, black bars if needed. Used for previews. */
    public static BufferedImage thumbnail(Path file, int size) throws IOException {
        return compose(read(file), size, size * 3 / 4, Mode.FIT);
    }

    static BufferedImage compose(BufferedImage src, int w, int h, Mode mode) {
        double sx = (double) w / src.getWidth(), sy = (double) h / src.getHeight();
        if (mode == Mode.FILL) sx = sy = Math.max(sx, sy);
        if (mode == Mode.FIT) sx = sy = Math.min(sx, sy);
        int dw = Math.max(1, (int) Math.round(src.getWidth() * sx));
        int dh = Math.max(1, (int) Math.round(src.getHeight() * sy));

        // Halve repeatedly before the final resize; one big jump looks jagged.
        BufferedImage cur = src;
        while (cur.getWidth() / 2 >= dw && cur.getHeight() / 2 >= dh) {
            cur = draw(cur, cur.getWidth() / 2, cur.getHeight() / 2, 0, 0, cur.getWidth() / 2, cur.getHeight() / 2);
        }
        return draw(cur, w, h, (w - dw) / 2, (h - dh) / 2, dw, dh);
    }

    private static BufferedImage draw(BufferedImage src, int w, int h, int x, int y, int dw, int dh) {
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, w, h);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(src, x, y, dw, dh, null);
        g.dispose();
        return out;
    }

    static BufferedImage read(Path file) throws IOException {
        byte[] bytes = Files.readAllBytes(file);
        try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) throw new IOException("Not a readable JPG or PNG");
            ImageReader reader = readers.next();
            try {
                reader.setInput(in);
                if ((long) reader.getWidth(0) * reader.getHeight(0) > MAX_PIXELS) {
                    throw new IOException("Image is over 50 megapixels");
                }
                return rotate(reader.read(0), orientation(bytes));
            } finally {
                reader.dispose();
            }
        }
    }

    /** EXIF orientation of a JPEG (phone photos), 1 if absent. */
    static int orientation(byte[] b) {
        if (b.length < 4 || (b[0] & 255) != 0xFF || (b[1] & 255) != 0xD8) return 1;
        int p = 2;
        while (p + 4 <= b.length && (b[p] & 255) == 0xFF) {
            int marker = b[p + 1] & 255;
            if (marker == 0xDA) break;
            int len = u16(b, p + 2, false);
            if (marker == 0xE1 && p + 18 <= b.length && b[p + 4] == 'E' && b[p + 5] == 'x'
                    && b[p + 6] == 'i' && b[p + 7] == 'f') {
                int tiff = p + 10;
                boolean le = b[tiff] == 'I';
                long offset = (u16(b, tiff + (le ? 6 : 4), le) << 16L) | u16(b, tiff + (le ? 4 : 6), le);
                if (offset < 0 || tiff + offset + 2 > b.length) return 1;
                int ifd = (int) (tiff + offset);
                int count = u16(b, ifd, le);
                for (int i = 0; i < count; i++) {
                    int e = ifd + 2 + i * 12;
                    if (e + 12 > b.length) break;
                    if (u16(b, e, le) == 0x0112) {
                        int o = u16(b, e + 8, le);
                        return o >= 1 && o <= 8 ? o : 1;
                    }
                }
                return 1;
            }
            p += 2 + len;
        }
        return 1;
    }

    private static int u16(byte[] b, int p, boolean le) {
        int a = b[p] & 255, c = b[p + 1] & 255;
        return le ? (c << 8) | a : (a << 8) | c;
    }

    static BufferedImage rotate(BufferedImage src, int o) {
        if (o == 1) return src;
        int w = src.getWidth(), h = src.getHeight();
        AffineTransform t = switch (o) {
            case 2 -> new AffineTransform(-1, 0, 0, 1, w, 0);
            case 3 -> new AffineTransform(-1, 0, 0, -1, w, h);
            case 4 -> new AffineTransform(1, 0, 0, -1, 0, h);
            case 5 -> new AffineTransform(0, 1, 1, 0, 0, 0);
            case 6 -> new AffineTransform(0, 1, -1, 0, h, 0);
            case 7 -> new AffineTransform(0, -1, -1, 0, h, w);
            default -> new AffineTransform(0, -1, 1, 0, 0, w);
        };
        BufferedImage out = new BufferedImage(o >= 5 ? h : w, o >= 5 ? w : h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.drawImage(src, t, null);
        g.dispose();
        return out;
    }
}
