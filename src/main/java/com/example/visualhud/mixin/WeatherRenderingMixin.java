package com.example.visualhud.mixin;

import com.example.visualhud.Config;
import net.minecraft.client.render.WeatherRendering;
import net.minecraft.world.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WeatherRendering.class)
public class WeatherRenderingMixin {
    @Inject(method = "getPrecipitationAt", at = @At("RETURN"), cancellable = true)
    private void visualhud$kind(CallbackInfoReturnable<Biome.Precipitation> cir) {
        int weather = Config.INSTANCE.weather;
        if (weather == 2) cir.setReturnValue(Biome.Precipitation.RAIN);
        if (weather == 3) cir.setReturnValue(Biome.Precipitation.SNOW);
    }
}
