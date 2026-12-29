package com.example.visualhud.mixin;

import com.example.visualhud.ChamsState;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntityRenderState.class)
public class LivingEntityRenderStateMixin implements ChamsState {
    @Unique
    private int visualhud$color;

    @Override
    public int visualhud$getColor() {
        return visualhud$color;
    }

    @Override
    public void visualhud$setColor(int color) {
        visualhud$color = color;
    }
}
