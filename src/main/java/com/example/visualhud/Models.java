package com.example.visualhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/** Свои модельки игроков. Меняют только вид: хитбокс остаётся прежним. */
public final class Models {
    public static final String[] NAMES = {"Обычная", "Зайчик", "Робот", "Призрак", "Лягушонок"};

    private Models() {}

    /** Номер модели для этого игрока, 0 = не менять. */
    public static int of(PlayerEntityRenderState state) {
        var player = MinecraftClient.getInstance().player;
        Config c = Config.INSTANCE;
        boolean self = player != null && state.id == player.getId();
        return Math.floorMod(self ? c.myModel : c.otherModel, NAMES.length);
    }

    private record Ctx(OrderedRenderCommandQueue q, MatrixStack m, int light, int overlay) {
        void box(int color, float x1, float y1, float z1, float x2, float y2, float z2) {
            Mesh.box(q, m, light, overlay, color, x1, y1, z1, x2, y2, z2);
        }

        void part(float px, float py, float pz, float pitch, float yaw, Runnable draw) {
            m.push();
            m.translate(px / 16f, py / 16f, pz / 16f);
            if (yaw != 0) m.multiply(RotationAxis.POSITIVE_Y.rotation(yaw));
            if (pitch != 0) m.multiply(RotationAxis.POSITIVE_X.rotation(pitch));
            draw.run();
            m.pop();
        }
    }

    public static void draw(OrderedRenderCommandQueue queue, MatrixStack matrices, int light,
                            PlayerEntityRenderState state) {
        int model = of(state);
        // невидимку не выдаём
        if (model == 0 || state.invisible) return;
        Ctx c = new Ctx(queue, matrices, light, LivingEntityRenderer.getOverlay(state, 0));
        float swing = MathHelper.cos(state.limbSwingAnimationProgress * 0.6662f) * state.limbSwingAmplitude;
        float yaw = state.relativeHeadYaw * MathHelper.RADIANS_PER_DEGREE;
        float pitch = state.pitch * MathHelper.RADIANS_PER_DEGREE;

        // координаты как у модели игрока: y вниз, 0 на шее, 24 у ног, перёд в сторону -z
        switch (model) {
            case 1 -> { // зайчик
                int fur = 0xF4F0EA, pink = 0xFF9DB8, dark = 0x2A2030;
                c.part(0, 4, 0, pitch, yaw, () -> {
                    c.box(fur, -5, -8, -4, 5, 1, 4);
                    for (float x : new float[]{-4, 1.5f}) {
                        c.box(fur, x, -17, -1, x + 2.5f, -8, 1);
                        c.box(pink, x + 0.6f, -16, -1.2f, x + 1.9f, -9, -1);
                    }
                    c.box(dark, -3.5f, -5, -4.2f, -1.5f, -3, -4);
                    c.box(dark, 1.5f, -5, -4.2f, 3.5f, -3, -4);
                    c.box(pink, -1, -2.5f, -4.3f, 1, -1, -4);
                });
                c.box(fur, -3.5f, 5, -2.5f, 3.5f, 17, 2.5f);
                c.box(0xFFFFFF, -2, 13, 2.5f, 2, 17, 4.5f);
                limbs(c, swing, fur, pink, 5, 17, 7);
            }
            case 2 -> { // робот
                int steel = 0x9AA4B2, frame = 0x4A5262, glow = 0x40E8FF;
                c.part(0, 0, 0, pitch, yaw, () -> {
                    c.box(steel, -4, -8, -4, 4, -1, 4);
                    c.box(frame, -1.5f, -1, -1.5f, 1.5f, 0, 1.5f);
                    c.box(glow, -3, -6, -4.2f, 3, -3.5f, -4);
                    c.box(frame, -0.5f, -11, -0.5f, 0.5f, -8, 0.5f);
                    c.box(0xFF4040, -1, -13, -1, 1, -11, 1);
                });
                c.box(frame, -4, 0, -2.5f, 4, 12, 2.5f);
                c.box(steel, -3, 1, -2.8f, 3, 8, -2.5f);
                c.box(glow, -1, 3, -3, 1, 5, -2.8f);
                limbs(c, swing, steel, frame, 5.5f, 12, 12);
            }
            case 3 -> { // призрак
                int sheet = 0xE8F4FF, dark = 0x202838;
                float bob = MathHelper.sin(state.age * 0.1f) * 1.2f;
                c.part(0, bob, 0, pitch * 0.5f, yaw, () -> {
                    c.box(sheet, -5, -8, -5, 5, 4, 5);
                    c.box(dark, -3, -4, -5.2f, -1, -1, -5);
                    c.box(dark, 1, -4, -5.2f, 3, -1, -5);
                    c.box(dark, -1.2f, 0.5f, -5.2f, 1.2f, 2.5f, -5);
                });
                c.part(0, bob, 0, 0, 0, () -> {
                    c.box(sheet, -5.5f, 4, -4, 5.5f, 15, 4);
                    for (int i = 0; i < 4; i++) {
                        float x = -5.5f + i * 3;
                        float len = 18 + MathHelper.sin(state.age * 0.25f + i * 1.7f) * 2;
                        c.box(sheet, x, 15, -3, x + 2, len, 3);
                    }
                    c.box(sheet, -9, 7, -1.5f, -5.5f, 10, 1.5f);
                    c.box(sheet, 5.5f, 7, -1.5f, 9, 10, 1.5f);
                });
            }
            default -> { // лягушонок
                int green = 0x5CC850, belly = 0xD8F0A0, dark = 0x182810;
                c.part(0, 6, 0, pitch * 0.6f, yaw, () -> {
                    c.box(green, -6, -7, -5, 6, 1, 4);
                    for (float x : new float[]{-5.5f, 1.5f}) {
                        c.box(green, x, -11, -4, x + 4, -7, 0);
                        c.box(0xFFFFFF, x + 0.5f, -10.5f, -4.2f, x + 3.5f, -7.5f, -4);
                        c.box(dark, x + 1.3f, -9.7f, -4.4f, x + 2.7f, -8.3f, -4.2f);
                    }
                    c.box(dark, -4.5f, -2, -5.2f, 4.5f, -1, -5);
                });
                c.box(green, -4.5f, 7, -3, 4.5f, 18, 3);
                c.box(belly, -3, 8, -3.2f, 3, 16, -3);
                limbs(c, swing, green, belly, 6, 18, 6);
            }
        }
    }

    /** Две ноги до земли и две руки, качаются при ходьбе. */
    private static void limbs(Ctx c, float swing, int color, int tip, float shoulder, float hip, float arm) {
        float leg = 24 - hip;
        for (int side = -1; side <= 1; side += 2) {
            int s = side;
            c.part(s * 2.2f, hip, 0, swing * 1.2f * s, 0, () -> {
                c.box(color, -1.7f, 0, -1.7f, 1.7f, leg - 2, 1.7f);
                c.box(tip, -1.9f, leg - 2, -3, 1.9f, leg, 2);
            });
            c.part(s * shoulder, hip - (hip >= 17 ? 10 : 11), 0, -swing * s, 0, () -> {
                c.box(color, -1.4f, -0.5f, -1.5f, 1.4f, arm, 1.5f);
                c.box(tip, -1.5f, arm, -1.6f, 1.5f, arm + 2, 1.6f);
            });
        }
    }
}
