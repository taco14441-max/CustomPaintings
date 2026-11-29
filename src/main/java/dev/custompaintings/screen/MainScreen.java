package dev.custompaintings.screen;

import dev.custompaintings.CustomPaintings;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

public class MainScreen extends Screen {
    public MainScreen() {
        super(Text.literal("Custom Paintings"));
    }

    @Override
    protected void init() {
        int x = width / 2 - 100, y = height / 2 - 35;
        addDrawableChild(ButtonWidget.builder(Text.literal("Open images folder"),
                        b -> Util.getOperatingSystem().open(CustomPaintings.store.imagesDir))
                .dimensions(x, y, 200, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Settings: applied paintings"),
                        b -> client.setScreen(new SettingsScreen(this)))
                .dimensions(x, y + 24, 200, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> close())
                .dimensions(x, y + 56, 200, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 - 75, 0xFFFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer, "Put .jpg or .png files in the folder,",
                width / 2, height / 2 - 60, 0xFFAAAAAA);
        context.drawCenteredTextWithShadow(textRenderer, "then right-click a painting.",
                width / 2, height / 2 - 50, 0xFFAAAAAA);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
