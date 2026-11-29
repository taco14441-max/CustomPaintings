package dev.custompaintings.screen;

import dev.custompaintings.*;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.List;
import java.util.Map;

/** Every changed painting with its picture and coordinates. */
public class SettingsScreen extends Screen {
    private static final int ROW = 46;
    private final Screen parent;
    private List<Map.Entry<String, PaintingStore.Entry>> entries = List.of();
    private int page, perPage, left, rowWidth;
    private String error = "";

    public SettingsScreen(Screen parent) {
        super(Text.literal("Applied paintings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        entries = CustomPaintings.store.all();
        rowWidth = Math.min(360, width - 20);
        left = (width - rowWidth) / 2;
        perPage = Math.max(1, (height - 70) / ROW);
        int pages = Math.max(1, (entries.size() + perPage - 1) / perPage);
        page = Math.max(0, Math.min(page, pages - 1));

        for (int i = 0; i < perPage && page * perPage + i < entries.size(); i++) {
            String key = entries.get(page * perPage + i).getKey();
            addDrawableChild(ButtonWidget.builder(Text.literal("Delete"), b -> {
                try {
                    CustomPaintings.store.remove(key);
                } catch (Exception e) {
                    error = "Could not save: " + e.getMessage();
                }
                clearAndInit();
            }).dimensions(left + rowWidth - 54, 28 + i * ROW + 11, 54, 20).build());
        }

        int y = height - 28, mid = width / 2;
        ButtonWidget prev = addDrawableChild(ButtonWidget.builder(Text.literal("< Previous"), b -> {
            page--;
            clearAndInit();
        }).dimensions(mid - 155, y, 100, 20).build());
        prev.active = page > 0;
        addDrawableChild(ButtonWidget.builder(Text.literal("Back"), b -> close())
                .dimensions(mid - 50, y, 100, 20).build());
        ButtonWidget nextButton = addDrawableChild(ButtonWidget.builder(Text.literal("Next >"), b -> {
            page++;
            clearAndInit();
        }).dimensions(mid + 55, y, 100, 20).build());
        nextButton.active = page < pages - 1;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 10, 0xFFFFFFFF);
        if (entries.isEmpty()) {
            context.drawCenteredTextWithShadow(textRenderer, "No paintings changed yet.",
                    width / 2, height / 2, 0xFFAAAAAA);
        }
        for (int i = 0; i < perPage && page * perPage + i < entries.size(); i++) {
            PaintingStore.Entry e = entries.get(page * perPage + i).getValue();
            int y = 28 + i * ROW;
            Textures.Slot t = Textures.thumbnail(CustomPaintings.store.appliedDir.resolve(e.image));
            if (t.id != null) {
                context.drawTexture(RenderPipelines.GUI_TEXTURED, t.id, left, y, 0, 0, 56, 42,
                        t.width, t.height, t.width, t.height);
            }
            int textWidth = rowWidth - 124;
            line(context, e.sourceName, y + 3, textWidth, 0xFFFFFFFF);
            line(context, "X " + e.x + "  Y " + e.y + "  Z " + e.z + "  (" + e.facing + ")",
                    y + 16, textWidth, 0xFFFFFF55);
            line(context, e.dimension.replace("minecraft:", "") + ", " + e.world, y + 29, textWidth, 0xFFAAAAAA);
        }
        if (!error.isEmpty()) {
            context.drawCenteredTextWithShadow(textRenderer, error, width / 2, height - 40, 0xFFFF5555);
        }
    }

    private void line(DrawContext context, String text, int y, int maxWidth, int color) {
        context.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(String.valueOf(text), maxWidth),
                left + 62, y, color);
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
