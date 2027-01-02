package com.example.visualhud.mixin;

import com.example.visualhud.Config;
import net.minecraft.client.render.LightmapTextureManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Fullbright: седьмое число в настройках освещения это яркость (гамма). Большое значение делает всё
 * одинаково светлым. Меняется только картинка, эффект игроку не выдаётся.
 * Ночное зрение не подходит: оно упирается в синий канал и ночью светлит слабо.
 */
@Mixin(LightmapTextureManager.class)
public class LightmapMixin {
    @ModifyArg(method = "update", at = @At(value = "INVOKE", ordinal = 6,
            target = "Lcom/mojang/blaze3d/buffers/Std140Builder;putFloat(F)Lcom/mojang/blaze3d/buffers/Std140Builder;"))
    private float visualhud$gamma(float gamma) {
        return Config.INSTANCE.fullbright ? 16f : gamma;
    }
}
