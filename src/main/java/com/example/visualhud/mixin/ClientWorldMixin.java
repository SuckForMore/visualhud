package com.example.visualhud.mixin;

import com.example.visualhud.Config;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Своё время суток: значение с сервера подменяется только у тебя. */
@Mixin(ClientWorld.class)
public class ClientWorldMixin {
    @ModifyVariable(method = "setTime(JJZ)V", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private long visualhud$timeOfDay(long value) {
        return Config.INSTANCE.customTime ? (long) (Config.INSTANCE.timeHours * 1000) : value;
    }

    @ModifyVariable(method = "setTime(JJZ)V", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private boolean visualhud$freeze(boolean tick) {
        return !Config.INSTANCE.customTime && tick;
    }
}
