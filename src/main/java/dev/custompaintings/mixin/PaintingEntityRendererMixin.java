package dev.custompaintings.mixin;

import dev.custompaintings.*;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.PaintingEntityRenderer;
import net.minecraft.client.render.entity.state.PaintingEntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.decoration.painting.PaintingEntity;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PaintingEntityRenderer.class)
public class PaintingEntityRendererMixin {
    @Inject(method = "updateRenderState(Lnet/minecraft/entity/decoration/painting/PaintingEntity;Lnet/minecraft/client/render/entity/state/PaintingEntityRenderState;F)V", at = @At("TAIL"))
    private void custompaintings$capture(PaintingEntity entity, PaintingEntityRenderState state, float tickProgress, CallbackInfo ci) {
        ((PaintingStateAccess) state).custompaintings$setKey(CustomPaintings.keyFor(entity));
    }

    /** Draws the image just in front of the vanilla canvas, lit block by block like vanilla. */
    @Inject(method = "render(Lnet/minecraft/client/render/entity/state/PaintingEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/render/state/CameraRenderState;)V", at = @At("HEAD"))
    private void custompaintings$draw(PaintingEntityRenderState state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState camera, CallbackInfo ci) {
        String key = ((PaintingStateAccess) state).custompaintings$getKey();
        if (key == null || state.variant == null) return;
        PaintingStore.Entry saved = CustomPaintings.store.get(key);
        if (saved == null) return;

        int w = state.variant.width();
        int h = state.variant.height();
        Textures.Slot texture = Textures.painting(CustomPaintings.store.appliedDir.resolve(saved.image), w, h, saved.mode);
        if (texture.id == null) return; // still loading: vanilla painting shows

        int[] light = state.lightmapCoordinates.clone();
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180 - state.facing.getPositiveHorizontalDegrees()));
        queue.submitCustom(matrices, RenderLayers.entitySolidZOffsetForward(texture.id), (entry, buffer) -> {
            for (int bx = 0; bx < w; bx++) {
                for (int by = 0; by < h; by++) {
                    int i = bx + by * w;
                    if (i >= light.length) continue;
                    float x0 = -w / 2f + bx, x1 = x0 + 1;
                    float y0 = -h / 2f + by, y1 = y0 + 1;
                    // The viewer's left is +x, so u runs from +x to -x.
                    float uLeft = (w - bx - 1) / (float) w, uRight = (w - bx) / (float) w;
                    float vBottom = (h - by) / (float) h, vTop = (h - by - 1) / (float) h;
                    custompaintings$vertex(entry, buffer, x1, y0, uLeft, vBottom, light[i]);
                    custompaintings$vertex(entry, buffer, x0, y0, uRight, vBottom, light[i]);
                    custompaintings$vertex(entry, buffer, x0, y1, uRight, vTop, light[i]);
                    custompaintings$vertex(entry, buffer, x1, y1, uLeft, vTop, light[i]);
                }
            }
        });
        matrices.pop();
    }

    @org.spongepowered.asm.mixin.Unique
    private static void custompaintings$vertex(MatrixStack.Entry entry, VertexConsumer buffer,
                                               float x, float y, float u, float v, int light) {
        // Vanilla's front face is at z = -0.03125; sit slightly in front to avoid flickering.
        buffer.vertex(entry, x, y, -0.04f)
                .color(255, 255, 255, 255)
                .texture(u, v)
                .overlay(OverlayTexture.DEFAULT_UV)
                .light(light)
                .normal(entry, 0, 0, -1);
    }
}
