package com.example.visualhud.mixin;

import com.example.visualhud.Config;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class InGameHudMixin {
    @Inject(method = "renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/render/RenderTickCounter;)V",
            at = @At("HEAD"), cancellable = true)
    private void visualhud$hideScoreboard(DrawContext context, RenderTickCounter counter, CallbackInfo ci) {
        if (Config.INSTANCE.hideScoreboard) ci.cancel();
    }

    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void visualhud$ownCrosshair(DrawContext context, RenderTickCounter counter, CallbackInfo ci) {
        if (Config.INSTANCE.crosshair > 0) ci.cancel();
    }
}
