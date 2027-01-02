package com.example.visualhud.mixin;

import com.example.visualhud.Config;
import net.minecraft.client.render.LightmapTextureManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Fullbright: четвёртое число в настройках освещения отвечает за ночное зрение. Эффект игроку не выдаётся. */
@Mixin(LightmapTextureManager.class)
public class LightmapMixin {
    @ModifyArg(method = "update", at = @At(value = "INVOKE", ordinal = 3,
            target = "Lcom/mojang/blaze3d/buffers/Std140Builder;putFloat(F)Lcom/mojang/blaze3d/buffers/Std140Builder;"))
    private float visualhud$fullbright(float nightVision) {
        return Config.INSTANCE.fullbright ? 1f : nightVision;
    }
}
