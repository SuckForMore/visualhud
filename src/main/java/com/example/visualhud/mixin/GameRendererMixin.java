package com.example.visualhud.mixin;

import com.example.visualhud.Config;
import com.example.visualhud.MenuScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void visualhud$fov(Camera camera, float tickProgress, boolean changingFov,
                               CallbackInfoReturnable<Float> cir) {
        Config c = Config.INSTANCE;
        if (!c.customFov || !changingFov) return;
        // пропорция сохраняет приближение подзорной трубы и эффект бега
        float base = MinecraftClient.getInstance().options.getFov().getValue();
        cir.setReturnValue(Math.min(170f, cir.getReturnValue() * c.fov / base));
    }

    @Inject(method = "getBasicProjectionMatrix", at = @At("RETURN"))
    private void visualhud$stretch(float fovDegrees, CallbackInfoReturnable<Matrix4f> cir) {
        Config c = Config.INSTANCE;
        if (!c.stretch) return;
        var window = MinecraftClient.getInstance().getWindow();
        float real = (float) window.getFramebufferWidth() / Math.max(1, window.getFramebufferHeight());
        float wanted = MenuScreen.ASPECT_VALUES[Math.floorMod(c.aspect, MenuScreen.ASPECT_VALUES.length)];
        Matrix4f m = cir.getReturnValue();
        m.m00(m.m00() * real / wanted);
    }
}
