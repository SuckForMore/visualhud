package com.example.visualhud.mixin;

import com.example.visualhud.Models;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** У заменённой модели прячем броню и плащ, чтобы они не висели в воздухе. */
@Mixin(PlayerEntityRenderer.class)
public class PlayerEntityRendererMixin {
    @Inject(method = "updateRenderState(Lnet/minecraft/entity/PlayerLikeEntity;Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;F)V",
            at = @At("TAIL"))
    private void visualhud$strip(CallbackInfo ci, @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) PlayerEntityRenderState state) {
        if (Models.of(state) == 0) return;
        state.equippedHeadStack = ItemStack.EMPTY;
        state.equippedChestStack = ItemStack.EMPTY;
        state.equippedLegsStack = ItemStack.EMPTY;
        state.equippedFeetStack = ItemStack.EMPTY;
        state.headItemRenderState.clear();
        state.wearingSkullType = null;
        state.capeVisible = false;
        state.stuckArrowCount = 0;
        state.stingerCount = 0;
    }
}
