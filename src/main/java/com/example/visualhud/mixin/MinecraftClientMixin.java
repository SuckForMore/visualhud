package com.example.visualhud.mixin;

import com.example.visualhud.Config;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftClient.class)
public class MinecraftClientMixin {
    /** Пока колёсико занято перлом, «выбрать блок» отключён. */
    @Inject(method = "doItemPick", at = @At("HEAD"), cancellable = true)
    private void visualhud$noPick(CallbackInfo ci) {
        if (Config.INSTANCE.middlePearl) ci.cancel();
    }
}
