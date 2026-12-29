package com.example.visualhud.mixin;

import com.example.visualhud.VisualHud;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.world.debug.gizmo.GizmoDrawing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Добавляет наши линии и грани прямо перед тем, как игра соберёт их для этого кадра. */
@Mixin(WorldRenderer.class)
public class WorldRendererMixin {
    @Inject(method = "collectGizmos", at = @At("HEAD"))
    private void visualhud$effects(CallbackInfo ci) {
        try (GizmoDrawing.CollectorScope scope = ((WorldRenderer) (Object) this).startDrawingGizmos()) {
            VisualHud.drawWorld();
        }
    }
}
