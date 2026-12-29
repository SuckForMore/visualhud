package com.example.visualhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.particle.Particle;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.Box;

public final class Effects {
    public static final String[] STYLES = {"Спирали", "Кольца", "Сфера", "Сердца", "Криты", "Огонь душ"};
    public static final String[] COLOR_NAMES = {"Неон", "Пламя", "Яд", "Лёд", "Розовый"};
    private static final int[][] COLORS = {
            {0xB04CFF, 0x35E0FF}, {0xFF3030, 0xFFA020}, {0x40FF50, 0xC8FF30},
            {0xFFFFFF, 0x80C8FF}, {0xFF50B0, 0xFFB0E0}};
    public static final String[] BOX_NAMES = {"Белый", "Красный", "Зелёный", "Жёлтый"};
    private static final int[] BOX_COLORS = {0xFFFFFF, 0xFF3030, 0x40FF50, 0xFFE040};

    private Effects() {}

    public static int mainColor() {
        return COLORS[Math.floorMod(Config.INSTANCE.auraColor, COLORS.length)][0];
    }

    public static void aura(MinecraftClient client, PlayerEntity p, int age) {
        int[] c = COLORS[Math.floorMod(Config.INSTANCE.auraColor, COLORS.length)];
        double h = p.getHeight();
        double x = p.getX(), y = p.getY(), z = p.getZ();

        switch (Math.floorMod(Config.INSTANCE.auraStyle, STYLES.length)) {
            case 0 -> { // спирали
                for (int strand = 0; strand < 2; strand++) {
                    for (int i = 0; i < 4; i++) {
                        double t = age + i / 4.0;
                        double a = t * 0.55 + strand * Math.PI;
                        dust(client, c[strand], 0.8f, x + Math.cos(a) * 0.7, y + (t % 14) / 14.0 * h,
                                z + Math.sin(a) * 0.7, 3);
                    }
                }
                ring(client, c, x, y + 0.05, z, 0.9, age);
            }
            case 1 -> { // кольца, бегущие вверх и вниз
                double wave = (Math.sin(age * 0.35) + 1) / 2;
                ring(client, c, x, y + wave * h, z, 0.75, age);
                ring(client, c, x, y + (1 - wave) * h, z, 0.75, -age);
            }
            case 2 -> { // сфера
                for (int i = 0; i < 40; i++) {
                    double v = 1 - 2 * (i + 0.5) / 40;
                    double r = Math.sqrt(1 - v * v);
                    double a = i * 2.39996 + age * 0.2;
                    dust(client, c[i % 2], 0.5f, x + Math.cos(a) * r * 1.2, y + h / 2 + v * 1.2,
                            z + Math.sin(a) * r * 1.2, 2);
                }
            }
            case 3 -> orbit(client, ParticleTypes.HEART, x, y + h * 0.7, z, age, 3, 4);
            case 4 -> orbit(client, ParticleTypes.CRIT, x, y + h * 0.5, z, age, 1, 5);
            default -> orbit(client, ParticleTypes.SOUL_FIRE_FLAME, x, y + h * 0.3, z, age, 1, 6);
        }
    }

    /** Рамка из точек вокруг хитбокса игрока. */
    public static void box(MinecraftClient client, PlayerEntity p) {
        int color = BOX_COLORS[Math.floorMod(Config.INSTANCE.boxColor, BOX_COLORS.length)];
        Box b = p.getBoundingBox().expand(0.05);
        double[] xs = {b.minX, b.maxX}, ys = {b.minY, b.maxY}, zs = {b.minZ, b.maxZ};
        for (double y : ys) for (double z : zs) line(client, color, b.minX, y, z, b.maxX, y, z);
        for (double x : xs) for (double z : zs) line(client, color, x, b.minY, z, x, b.maxY, z);
        for (double x : xs) for (double y : ys) line(client, color, x, y, b.minZ, x, y, b.maxZ);
    }

    private static void line(MinecraftClient client, int color, double x1, double y1, double z1,
                             double x2, double y2, double z2) {
        double length = Math.abs(x2 - x1) + Math.abs(y2 - y1) + Math.abs(z2 - z1);
        int steps = Math.max(1, (int) Math.ceil(length / 0.09));
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            dust(client, color, 0.3f, x1 + (x2 - x1) * t, y1 + (y2 - y1) * t, z1 + (z2 - z1) * t, 2);
        }
    }

    private static void ring(MinecraftClient client, int[] c, double x, double y, double z, double r, int age) {
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8 + age * 0.15;
            dust(client, c[i % 2], 0.5f, x + Math.cos(a) * r, y, z + Math.sin(a) * r, 2);
        }
    }

    private static void orbit(MinecraftClient client, ParticleEffect effect, double x, double y, double z,
                              int age, int every, int count) {
        if (age % every != 0) return;
        for (int i = 0; i < count; i++) {
            double a = i * Math.PI * 2 / count + age * 0.3;
            add(client, effect, x + Math.cos(a) * 0.7, y + Math.sin(age * 0.3 + i) * 0.3,
                    z + Math.sin(a) * 0.7, 8);
        }
    }

    private static void dust(MinecraftClient client, int color, float size, double x, double y, double z, int life) {
        add(client, new DustParticleEffect(color, size), x, y, z, life);
    }

    private static void add(MinecraftClient client, ParticleEffect effect, double x, double y, double z, int life) {
        Particle particle = client.particleManager.addParticle(effect, x, y, z, 0, 0, 0);
        if (particle != null) particle.setMaxAge(life);
    }
}
