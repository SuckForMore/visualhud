package com.example.visualhud.mixin;

import com.example.visualhud.Config;
import com.example.visualhud.Fog;
import net.minecraft.client.render.fog.FogRenderer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.nio.ByteBuffer;

/** Свой туман: цвет, плотность, начало и дальность. */
@Mixin(FogRenderer.class)
public class FogRendererMixin {
    @Unique
    private static final String WRITE = "applyFog(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V";
    @Unique
    private static final String WORLD = "applyFog(Lnet/minecraft/client/render/Camera;ILnet/minecraft/client/render/RenderTickCounter;FLnet/minecraft/client/world/ClientWorld;)Lorg/joml/Vector4f;";
    @Unique
    private boolean visualhud$world;

    @Inject(method = WORLD, at = @At("HEAD"))
    private void visualhud$begin(CallbackInfoReturnable<Vector4f> cir) {
        visualhud$world = true;
    }

    @Inject(method = WORLD, at = @At("RETURN"))
    private void visualhud$end(CallbackInfoReturnable<Vector4f> cir) {
        visualhud$world = false;
    }

    @Unique
    private boolean visualhud$custom() {
        return visualhud$world && Fog.active();
    }

    @Inject(method = WRITE, at = @At("HEAD"))
    private void visualhud$color(ByteBuffer buffer, int position, Vector4f color, float a, float b, float c, float d,
                                 float e, float f, CallbackInfo ci) {
        if (!visualhud$custom()) return;
        int rgb = Fog.color();
        color.set(((rgb >> 16) & 255) / 255f, ((rgb >> 8) & 255) / 255f, (rgb & 255) / 255f, Fog.density(color.w));
    }

    // порядок: начало и конец тумана окружения, начало и конец дальности прорисовки, конец неба, конец облаков.
    // Начало задаём сами: при дожде игра уводит его в минус, и тогда весь экран заливало одним цветом.
    @ModifyVariable(method = WRITE, at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float visualhud$start(float value) {
        return visualhud$custom() ? Fog.start() : value;
    }

    @ModifyVariable(method = WRITE, at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private float visualhud$finish(float value) {
        return visualhud$custom() ? Fog.end(value) : value;
    }

    @ModifyVariable(method = WRITE, at = @At("HEAD"), argsOnly = true, ordinal = 4)
    private float visualhud$sky(float value) {
        return visualhud$custom() && Config.INSTANCE.fogSky ? Math.min(value, Config.INSTANCE.fogDistance * 1.5f) : value;
    }

    @ModifyVariable(method = WRITE, at = @At("HEAD"), argsOnly = true, ordinal = 5)
    private float visualhud$clouds(float value) {
        return visualhud$custom() && Config.INSTANCE.fogSky ? Math.min(value, Config.INSTANCE.fogDistance * 3f) : value;
    }
}
