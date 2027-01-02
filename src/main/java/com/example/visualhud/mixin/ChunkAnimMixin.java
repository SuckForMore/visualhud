package com.example.visualhud.mixin;

import com.example.visualhud.ChunkAnim;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.chunk.ChunkBuilder;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(WorldRenderer.class)
public class ChunkAnimMixin {
    @Redirect(method = "renderBlockLayers", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/chunk/ChunkBuilder$BuiltChunk;getOrigin()Lnet/minecraft/util/math/BlockPos;"))
    private BlockPos visualhud$animate(ChunkBuilder.BuiltChunk chunk) {
        return ChunkAnim.offset(chunk);
    }
}
