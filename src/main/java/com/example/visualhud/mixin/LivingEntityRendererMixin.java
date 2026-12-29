package com.example.visualhud.mixin;

import com.example.visualhud.ChamsState;
import com.example.visualhud.Fx;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererMixin {
    @Inject(method = "updateRenderState(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;F)V",
            at = @At("TAIL"))
    private void visualhud$remember(LivingEntity entity, LivingEntityRenderState state, float progress, CallbackInfo ci) {
        ((ChamsState) state).visualhud$setColor(Fx.chams(entity));
    }

    @Inject(method = "getAnimationCounter(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;)F",
            at = @At("HEAD"), cancellable = true)
    private void visualhud$white(LivingEntityRenderState state, CallbackInfoReturnable<Float> cir) {
        if (((ChamsState) state).visualhud$getColor() != 0) cir.setReturnValue(1f);
    }

    @Inject(method = "getMixColor(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;)I",
            at = @At("HEAD"), cancellable = true)
    private void visualhud$tint(LivingEntityRenderState state, CallbackInfoReturnable<Integer> cir) {
        int color = ((ChamsState) state).visualhud$getColor();
        if (color != 0) cir.setReturnValue(color);
    }
}
