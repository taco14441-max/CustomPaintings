package dev.custompaintings.screen;

import dev.custompaintings.*;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;

import java.nio.file.Path;
import java.util.List;

/** Opened by right-clicking a painting. */
public class PickerScreen extends Screen {
    private static final int CELL_W = 90, CELL_H = 76;
    private final String key, world, dimension, facing;
    private final BlockPos pos;
    private ImageProcessing.Mode mode;
    private List<Path> images = List.of();
    private int page, columns, rows, left;
    private String error = "";

    public PickerScreen(String key, String world, String dimension, BlockPos pos, String facing) {
        super(Text.literal("Choose an image"));
        this.key = key;
        this.world = world;
        this.dimension = dimension;
        this.pos = pos;
        this.facing = facing;
        PaintingStore.Entry current = CustomPaintings.store.get(key);
        this.mode = current == null ? ImageProcessing.Mode.FILL : current.mode;
    }

    @Override
    protected void init() {
        images = CustomPaintings.store.listImages();
        columns = Math.max(1, Math.min(5, (width - 20) / CELL_W));
        rows = Math.max(1, (height - 90) / CELL_H);
        left = (width - columns * CELL_W) / 2;
        int perPage = columns * rows;
        int pages = Math.max(1, (images.size() + perPage - 1) / perPage);
        page = Math.max(0, Math.min(page, pages - 1));

        for (int i = 0; i < perPage && page * perPage + i < images.size(); i++) {
            Path image = images.get(page * perPage + i);
            String name = textRenderer.trimToWidth(image.getFileName().toString(), CELL_W - 14);
            addDrawableChild(ButtonWidget.builder(Text.literal(name), b -> choose(image))
                    .dimensions(left + i % columns * CELL_W + 3, 30 + i / columns * CELL_H + 52, CELL_W - 6, 18)
                    .build());
        }

        int y = height - 48, mid = width / 2;
        ButtonWidget prev = addDrawableChild(ButtonWidget.builder(Text.literal("< Previous"), b -> {
            page--;
            clearAndInit();
        }).dimensions(mid - 155, y, 100, 20).build());
        prev.active = page > 0;
        addDrawableChild(ButtonWidget.builder(modeText(), b -> {
            mode = ImageProcessing.Mode.values()[(mode.ordinal() + 1) % 3];
            b.setMessage(modeText());
        }).dimensions(mid - 50, y, 100, 20).build());
        ButtonWidget nextButton = addDrawableChild(ButtonWidget.builder(Text.literal("Next >"), b -> {
            page++;
            clearAndInit();
        }).dimensions(mid + 55, y, 100, 20).build());
        nextButton.active = page < pages - 1;

        addDrawableChild(ButtonWidget.builder(Text.literal("Open folder"),
                        b -> Util.getOperatingSystem().open(CustomPaintings.store.imagesDir))
                .dimensions(mid - 155, y + 24, 100, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Refresh"), b -> clearAndInit())
                .dimensions(mid - 50, y + 24, 100, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Cancel"), b -> close())
                .dimensions(mid + 55, y + 24, 100, 20).build());
    }

    private Text modeText() {
        return Text.literal(switch (mode) {
            case FILL -> "Size: Fill (crop)";
            case FIT -> "Size: Fit (bars)";
            case STRETCH -> "Size: Stretch";
        });
    }

    private void choose(Path image) {
        PaintingStore.Entry entry = new PaintingStore.Entry();
        entry.mode = mode;
        entry.world = world;
        entry.dimension = dimension;
        entry.facing = facing;
        entry.x = pos.getX();
        entry.y = pos.getY();
        entry.z = pos.getZ();
        try {
            ImageProcessing.thumbnail(image, 64); // refuse broken files before saving
            CustomPaintings.store.apply(key, image, entry);
            close();
        } catch (Exception e) {
            error = "Could not use that image: " + e.getMessage();
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 10, 0xFFFFFFFF);
        if (images.isEmpty()) {
            context.drawCenteredTextWithShadow(textRenderer, "No images yet. Open the folder, add a .jpg or .png,",
                    width / 2, height / 2 - 16, 0xFFAAAAAA);
            context.drawCenteredTextWithShadow(textRenderer, "then press Refresh.",
                    width / 2, height / 2 - 4, 0xFFAAAAAA);
        }
        int perPage = columns * rows;
        for (int i = 0; i < perPage && page * perPage + i < images.size(); i++) {
            Textures.Slot t = Textures.thumbnail(images.get(page * perPage + i));
            int x = left + i % columns * CELL_W + 13, y = 30 + i / columns * CELL_H + 1;
            if (t.id != null) {
                context.drawTexture(RenderPipelines.GUI_TEXTURED, t.id, x, y, 0, 0, 64, 48,
                        t.width, t.height, t.width, t.height);
            } else {
                context.drawCenteredTextWithShadow(textRenderer, t.failed ? "Can't read" : "Loading",
                        x + 32, y + 20, 0xFFAAAAAA);
            }
        }
        if (!error.isEmpty()) {
            context.drawCenteredTextWithShadow(textRenderer, error, width / 2, height - 60, 0xFFFF5555);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
