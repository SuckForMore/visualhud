package com.example.visualhud.mixin;

import com.example.visualhud.Config;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Погода только на твоём экране: 0 как на сервере, 1 ясно, 2 дождь, 3 снег. */
@Mixin(World.class)
public class WorldMixin {
    @Inject(method = "getRainGradient", at = @At("HEAD"), cancellable = true)
    private void visualhud$rain(float progress, CallbackInfoReturnable<Float> cir) {
        int weather = Config.INSTANCE.weather;
        if (weather != 0 && ((World) (Object) this).isClient()) cir.setReturnValue(weather == 1 ? 0f : 1f);
    }

    @Inject(method = "getThunderGradient", at = @At("HEAD"), cancellable = true)
    private void visualhud$thunder(float progress, CallbackInfoReturnable<Float> cir) {
        if (Config.INSTANCE.weather != 0 && ((World) (Object) this).isClient()) cir.setReturnValue(0f);
    }
}
