package com.example.visualhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/** Объёмные шляпы, сидят на голове и поворачиваются вместе с ней. */
public final class Hats {
    public static final String[] NAMES = {"Нет", "Китайская", "Корона", "Нимб", "Цилиндр", "Рога", "Колпак", "Ведьмы",
            "Кошачьи ушки"};

    private Hats() {}

    public static void draw(OrderedRenderCommandQueue queue, MatrixStack m, int light, PlayerEntityRenderState state,
                            PlayerEntityModel model) {
        Config c = Config.INSTANCE;
        int hat = Math.floorMod(c.hat, NAMES.length);
        var player = MinecraftClient.getInstance().player;
        boolean self = player != null && state.id == player.getId();
        if (hat == 0 || state.invisible || (!self && !c.hatOthers)) return;

        int skin = Models.of(state);
        int overlay = LivingEntityRenderer.getOverlay(state, 0);
        m.push();
        if (skin == 0) {
            model.head.applyTransform(m);
            if (!state.equippedHeadStack.isEmpty()) m.translate(0, -1f / 16f, 0);
        } else {
            m.translate(0, Models.headPivot(skin, state) / 16f, 0);
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(state.relativeHeadYaw));
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(state.pitch));
            m.translate(0, (Models.headTop(skin) + 8) / 16f, 0);
        }
        build(queue, m, light, overlay, hat, c.hatColor, state.age);
        m.pop();
    }

    private static void build(OrderedRenderCommandQueue queue, MatrixStack m, int light, int overlay,
                              int hat, int color, float age) {
        Mesh mesh = new Mesh();
        int dark = Mesh.shade(color, 0.6f), pale = Mesh.mix(color, 0xFFFFFF, 0.45f);
        int gold = 0xF2C14E;
        // ось Y смотрит вниз: верх головы на -8
        switch (hat) {
            case 1 -> { // китайская
                mesh.lathe(0, 0, new float[][]{{9.5f, -7.2f}, {7.2f, -8.6f}, {4.6f, -10.2f}, {2.2f, -11.7f}, {0.3f, -12.8f}},
                        color, Mesh.shade(color, 0.9f), color, Mesh.shade(color, 0.9f));
                mesh.torus(gold, 0, -7.2f, 0, 9.5f, 0.35f);
                mesh.torus(gold, 0, -10.2f, 0, 4.6f, 0.2f);
                mesh.ball(gold, 0, -13.2f, 0, 0.9f, 0.9f, 0.9f);
            }
            case 2 -> { // корона
                mesh.lathe(0, 0, new float[][]{{4.7f, -7.6f}, {4.9f, -10.4f}}, gold);
                mesh.torus(Mesh.shade(gold, 0.85f), 0, -7.8f, 0, 4.9f, 0.45f);
                mesh.torus(gold, 0, -10.4f, 0, 4.9f, 0.3f);
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI * 2 * i / 8;
                    float x = (float) Math.cos(a) * 4.9f, z = (float) Math.sin(a) * 4.9f;
                    float tip = i % 2 == 0 ? -14f : -12.6f;
                    mesh.tube(new float[][]{{x, -10.4f, z}, {x * 1.03f, (tip - 10.4f) / 2, z * 1.03f}, {x * 1.06f, tip, z * 1.06f}},
                            new float[]{1.25f, 0.65f, 0.1f}, 1f, gold);
                    mesh.ball(i % 2 == 0 ? color : pale, x * 1.07f, tip - 0.3f, z * 1.07f, 0.6f, 0.6f, 0.6f);
                    mesh.ball(color, x * 1.06f, -9.1f, z * 1.06f, 0.7f, 0.85f, 0.7f);
                }
            }
            case 3 -> { // нимб светится и парит
                float y = -12.5f + MathHelper.sin(age * 0.1f) * 0.6f;
                mesh.torus(Mesh.mix(color, 0xFFFFFF, 0.35f), 0, y, 0, 4.8f, 0.7f);
                mesh.submit(queue, m, Mesh.GLOW, overlay);
                return;
            }
            case 4 -> { // цилиндр
                int felt = 0x1C1C22;
                mesh.lathe(0, 0, new float[][]{{6.9f, -8.5f}, {7.1f, -7.9f}, {6.8f, -7.6f}, {4.3f, -7.7f}}, felt);
                mesh.lathe(0, 0, new float[][]{{6.9f, -8.5f}, {4.4f, -8.5f}}, felt);
                mesh.lathe(0, 0, new float[][]{{4.4f, -8.5f}, {4.5f, -10.3f}}, color);
                mesh.lathe(0, 0, new float[][]{{4.5f, -10.3f}, {4.8f, -15.6f}, {4.5f, -16.1f}, {0f, -16.3f}}, felt);
                mesh.box(gold, -1.1f, -10.2f, -4.75f, 1.1f, -8.6f, -4.4f);
            }
            case 5 -> { // рога
                for (int s = -1; s <= 1; s += 2) {
                    mesh.tube(new float[][]{{s * 2.8f, -7.4f, -1}, {s * 4.6f, -8.8f, -1.2f}, {s * 5.8f, -10.6f, -1.3f},
                                    {s * 6f, -12.6f, -1.6f}, {s * 5.3f, -14.2f, -2.2f}},
                            new float[]{1.6f, 1.35f, 1f, 0.65f, 0.1f}, 1f, color, dark, color, dark);
                }
            }
            case 6 -> { // колпак с меховой опушкой
                float sway = MathHelper.sin(age * 0.12f) * 0.5f;
                mesh.tube(new float[][]{{0, -8, 0}, {0.3f, -10.5f, 0}, {1.3f, -12.6f, 0.3f}, {3.2f, -13.6f, 0.7f},
                                {5.4f, -12.8f + sway, 1}, {6.6f, -11 + sway, 1.2f}},
                        new float[]{4.6f, 3.6f, 2.6f, 1.7f, 1.1f, 0.6f}, 1f, color);
                mesh.torus(0xF6F6F6, 0, -8.1f, 0, 4.6f, 1.1f);
                mesh.ball(0xFFFFFF, 6.8f, -10.4f + sway, 1.2f, 1.6f, 1.6f, 1.6f);
            }
            case 7 -> { // ведьмы
                int cloth = Mesh.shade(color, 0.35f);
                mesh.lathe(0, 0, new float[][]{{9f, -8.1f}, {4.4f, -8.6f}}, cloth);
                mesh.lathe(0, 0, new float[][]{{9f, -7.8f}, {0f, -7.8f}}, Mesh.shade(cloth, 0.8f));
                mesh.torus(cloth, 0, -7.95f, 0, 9f, 0.25f);
                mesh.tube(new float[][]{{0, -8.4f, 0}, {0, -11.5f, 0}, {0.6f, -14.5f, 0.4f}, {2.2f, -16.6f, 1},
                                {4.4f, -16.9f, 1.8f}},
                        new float[]{4.4f, 3f, 1.8f, 0.9f, 0.1f}, 1f, cloth);
                mesh.torus(color, 0, -9.1f, 0, 4.15f, 0.55f);
                mesh.box(gold, -1, -10f, -4.9f, 1, -8.3f, -4.5f);
            }
            default -> { // кошачьи ушки
                for (int s = -1; s <= 1; s += 2) {
                    mesh.tube(new float[][]{{s * 2.8f, -7.8f, 0}, {s * 3.4f, -9.8f, 0}, {s * 4.1f, -11.8f, 0}},
                            new float[]{2.1f, 1.25f, 0.1f}, 0.45f, color);
                    mesh.tube(new float[][]{{s * 2.8f, -8.2f, -0.75f}, {s * 3.35f, -9.6f, -0.55f}, {s * 3.85f, -11f, -0.25f}},
                            new float[]{1.2f, 0.7f, 0.05f}, 0.3f, pale);
                }
            }
        }
        mesh.submit(queue, m, light, overlay);
    }
}
