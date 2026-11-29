package dev.custompaintings;

import dev.custompaintings.screen.MainScreen;
import dev.custompaintings.screen.PickerScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.decoration.painting.PaintingEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.WorldSavePath;
import org.lwjgl.glfw.GLFW;

public class CustomPaintings implements ClientModInitializer {
    public static PaintingStore store;

    @Override
    public void onInitializeClient() {
        MinecraftClient mc = MinecraftClient.getInstance();
        store = new PaintingStore(mc.runDirectory.toPath());

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("custompaintings", "main"));
        KeyBinding menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.custompaintings.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_END, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menuKey.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new MainScreen());
            }
        });

        // Right-click a painting to choose an image. Sneak + right-click behaves like vanilla.
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (!world.isClient() || hand != Hand.MAIN_HAND || player.isSneaking()
                    || player.isSpectator() || !(entity instanceof PaintingEntity painting)) {
                return ActionResult.PASS;
            }
            MinecraftClient client = MinecraftClient.getInstance();
            String key = keyFor(painting);
            if (key == null) return ActionResult.PASS;
            client.setScreen(new PickerScreen(key, worldId(), dimension(),
                    painting.getAttachedBlockPos(), painting.getHorizontalFacing().asString()));
            return ActionResult.FAIL; // handled here, nothing is sent to the server
        });
    }

    /** Identifies the current singleplayer save or server, or null if there is none. */
    public static String worldId() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.getServer() != null) {
            return "singleplayer:" + mc.getServer().getSavePath(WorldSavePath.ROOT)
                    .toAbsolutePath().normalize().getFileName();
        }
        if (mc.getCurrentServerEntry() != null) return "server:" + mc.getCurrentServerEntry().address;
        return null;
    }

    public static String dimension() {
        return MinecraftClient.getInstance().world.getRegistryKey().getValue().toString();
    }

    /** Keyed by place, not entity id, so it still matches after rejoining. */
    public static String keyFor(PaintingEntity painting) {
        String world = worldId();
        if (world == null || MinecraftClient.getInstance().world == null) return null;
        var p = painting.getAttachedBlockPos();
        return world + "|" + dimension() + "|" + p.getX() + "," + p.getY() + "," + p.getZ()
                + "|" + painting.getHorizontalFacing().asString();
    }
}
