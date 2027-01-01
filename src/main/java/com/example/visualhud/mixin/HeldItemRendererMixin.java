package com.example.visualhud.mixin;

import com.example.visualhud.Config;
import com.example.visualhud.Knife;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {
    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"), cancellable = true)
    private void visualhud$before(AbstractClientPlayerEntity player, float tickProgress, float pitch, Hand hand,
                                  float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
                                  OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
        if (hand == Hand.MAIN_HAND && Knife.active(item) && !player.isInvisible()) {
            float dir = player.getMainArm() == Arm.RIGHT ? 1f : -1f;
            Knife.draw(queue, matrices, light, dir, swingProgress, equipProgress);
            ci.cancel();
            return;
        }
        matrices.push();
        Config c = Config.INSTANCE;
        Arm arm = hand == Hand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        float side = arm == Arm.RIGHT ? 1f : -1f;
        if (c.hands) {
            // плюс раздвигает руки в стороны, минус сдвигает к центру
            matrices.translate(side * c.handSide, c.handHeight, -c.handDistance);
        }
        // всё остальное крутится вокруг того места, где находится рука
        matrices.translate(side * 0.56f, -0.52f, -0.72f);
        if (c.hands) matrices.scale(c.handScale, c.handScale, c.handScale);
        if (hand == Hand.MAIN_HAND && swingProgress > 0) swing(matrices, c.swingStyle, swingProgress, side);
        matrices.translate(side * -0.56f, 0.52f, 0.72f);
    }

    @Unique
    private static void swing(MatrixStack m, int style, float p, float side) {
        float wave = MathHelper.sin(p * MathHelper.PI);
        switch (Math.floorMod(style, 6)) {
            case 1 -> m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * 360 * p));
            case 2 -> {
                m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * 60 * wave));
                m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-50 * wave));
            }
            case 3 -> m.translate(-side * 0.2f * wave, 0.1f * wave, -0.6f * wave);
            case 4 -> {
                m.translate(0, -0.4f * wave, 0);
                m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-80 * wave));
            }
            case 5 -> m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-360 * p));
            default -> { }
        }
    }

    @Inject(method = "renderFirstPersonItem", at = @At("RETURN"))
    private void visualhud$after(AbstractClientPlayerEntity player, float tickProgress, float pitch, Hand hand,
                                 float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
                                 OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
        matrices.pop();
    }
}
