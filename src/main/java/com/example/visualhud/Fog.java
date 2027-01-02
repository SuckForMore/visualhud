package com.example.visualhud;

import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.effect.StatusEffects;

/** Настройки своего тумана. В воде, лаве, при слепоте и тьме игра рисует туман сама. */
public final class Fog {
    public static final String[] COLOR_MODES = {"Один цвет", "Перелив", "Радуга"};

    private Fog() {}

    public static boolean active() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!Config.INSTANCE.fog || client.player == null) return false;
        return client.gameRenderer.getCamera().getSubmersionType() == CameraSubmersionType.NONE
                && !client.player.hasStatusEffect(StatusEffects.BLINDNESS)
                && !client.player.hasStatusEffect(StatusEffects.DARKNESS);
    }

    public static int color() {
        Config c = Config.INSTANCE;
        double seconds = System.currentTimeMillis() % 100000 / 1000.0 * c.fogSpeed;
        return switch (Math.floorMod(c.fogColorMode, COLOR_MODES.length)) {
            case 1 -> Mesh.mix(c.fogColor, c.fogColor2, (float) (Math.sin(seconds) * 0.5 + 0.5));
            case 2 -> Colors.hsv((float) (seconds / 8 % 1), 0.55f, 0.95f);
            default -> c.fogColor;
        };
    }

    /** Насколько туман непрозрачен. В мирах без неба не ослабляем. */
    public static float density(float vanilla) {
        var world = MinecraftClient.getInstance().world;
        return world != null && world.getDimension().hasSkyLight() ? Config.INSTANCE.fogDensity : vanilla;
    }

    public static float end(float vanilla) {
        float user = Config.INSTANCE.fogDistance;
        return vanilla > 0 ? Math.min(vanilla, user) : user;
    }

    public static float start() {
        return Config.INSTANCE.fogDistance * Config.INSTANCE.fogStart;
    }
}
