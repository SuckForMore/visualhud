package com.example.visualhud;

import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import net.minecraft.client.render.BlockRenderLayer;
import net.minecraft.client.render.chunk.ChunkBuilder;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkSectionPos;

/** Новые куски мира плавно выезжают на место. Только картинка, блоки не двигаются. */
public final class ChunkAnim {
    public static final String[] MODES = {"Снизу", "Сверху", "С боков"};
    /** Секция -> когда впервые появилась на экране. */
    private static final Long2LongOpenHashMap SEEN = new Long2LongOpenHashMap();

    private ChunkAnim() {}

    public static void clear() {
        SEEN.clear();
    }

    public static void forget(int chunkX, int chunkZ) {
        SEEN.keySet().removeIf((long key) -> ChunkSectionPos.unpackX(key) == chunkX && ChunkSectionPos.unpackZ(key) == chunkZ);
    }

    public static BlockPos offset(ChunkBuilder.BuiltChunk chunk) {
        BlockPos origin = chunk.getOrigin();
        Config c = Config.INSTANCE;
        var data = chunk.getCurrentRenderData();
        boolean visible = false;
        for (BlockRenderLayer layer : BlockRenderLayer.values()) visible |= data.getBuffersForLayer(layer) != null;
        if (!visible) return origin;

        long now = System.currentTimeMillis();
        long key = chunk.getSectionPos();
        // запоминаем всегда, чтобы включение функции не сдвинуло уже загруженный мир
        long first = SEEN.getOrDefault(key, -1L);
        if (first < 0) {
            SEEN.put(key, now);
            first = now;
        }
        if (!c.chunkAnim) return origin;
        float t = (now - first) / (c.chunkSeconds * 1000);
        if (t >= 1) return origin;
        float left = (1 - t) * (1 - t) * (1 - t);
        int shift = Math.round(c.chunkDepth * left);
        return switch (Math.floorMod(c.chunkMode, MODES.length)) {
            case 1 -> origin.up(shift);
            case 2 -> origin.east(ChunkSectionPos.unpackX(key) % 2 == 0 ? shift : -shift);
            default -> origin.down(shift);
        };
    }
}
