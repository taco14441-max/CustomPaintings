package dev.custompaintings.mixin;

import dev.custompaintings.PaintingStateAccess;
import net.minecraft.client.render.entity.state.PaintingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(PaintingEntityRenderState.class)
public class PaintingEntityRenderStateMixin implements PaintingStateAccess {
    @Unique
    private String custompaintings$key;

    @Override
    public String custompaintings$getKey() {
        return custompaintings$key;
    }

    @Override
    public void custompaintings$setKey(String key) {
        custompaintings$key = key;
    }
}
