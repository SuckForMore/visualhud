package com.example.visualhud.mixin;

import com.example.visualhud.Config;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Скорость анимации взмаха своей руки (только на экране). */
@Mixin(LivingEntity.class)
public class LivingEntityMixin {
    @Inject(method = "getHandSwingDuration", at = @At("RETURN"), cancellable = true)
    private void visualhud$swingSpeed(CallbackInfoReturnable<Integer> cir) {
        if ((Object) this instanceof ClientPlayerEntity && Config.INSTANCE.swingSlow != 1f) {
            cir.setReturnValue(Math.max(2, Math.round(cir.getReturnValue() * Config.INSTANCE.swingSlow)));
        }
    }
}
