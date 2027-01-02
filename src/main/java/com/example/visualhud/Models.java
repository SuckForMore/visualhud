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
    public static final String[] NAMES = {"Обычная", "Зайчик", "Робот", "Призрак", "Лягушонок", "Котик"};

    public static final String[] QUALITY = {"Низкое (быстрее)", "Обычное", "Высокое"};

    private Models() {}

    /** Выбранное качество, а для игроков дальше 24 блоков самое низкое. */
    static void detail(PlayerEntityRenderState state) {
        int quality = Math.floorMod(Config.INSTANCE.modelQuality, QUALITY.length);
        Mesh.detail = state.squaredDistanceToCamera > 24 * 24 ? 0.5f : quality == 0 ? 0.6f : quality == 2 ? 1.4f : 1f;
    }

    /** Номер модели для этого игрока, 0 = не менять. */
    public static int of(PlayerEntityRenderState state) {
        var player = MinecraftClient.getInstance().player;
        Config c = Config.INSTANCE;
        boolean self = player != null && state.id == player.getId();
        return Math.floorMod(self ? c.myModel : c.otherModel, NAMES.length);
    }

    /** Где крутится голова модели (y вниз, 0 на шее). */
    public static float headPivot(int model, PlayerEntityRenderState state) {
        return switch (model) {
            case 1, 5 -> 2;
            case 3 -> MathHelper.sin(state.age * 0.1f) * 1.2f;
            case 4 -> 5;
            default -> 0;
        };
    }

    /** Верх головы относительно этой точки: туда садится шляпа. */
    public static float headTop(int model) {
        return switch (model) {
            case 4 -> -7;
            case 3 -> -9;
            case 1, 5 -> -8.5f;
            default -> -8;
        };
    }

    private record Ctx(OrderedRenderCommandQueue q, MatrixStack m, int light, int overlay, Mesh mesh) {
        /** Неподвижная геометрия части: строится один раз. */
        void still(String key, java.util.function.Consumer<Mesh> build) {
            Mesh.cached(key, build, q, m, light, overlay);
        }

        void part(float px, float py, float pz, float pitch, float yaw, Runnable draw) {
            mesh.submit(q, m, light, overlay);
            m.push();
            m.translate(px / 16f, py / 16f, pz / 16f);
            if (yaw != 0) m.multiply(RotationAxis.POSITIVE_Y.rotation(yaw));
            if (pitch != 0) m.multiply(RotationAxis.POSITIVE_X.rotation(pitch));
            draw.run();
            mesh.submit(q, m, light, overlay);
            m.pop();
        }

        /** Два глаза с бликом. */
        static void eyes(Mesh mesh, float x, float y, float z, float r, int color) {
            for (int s = -1; s <= 1; s += 2) {
                mesh.ball(color, s * x, y, z, r, r * 1.2f, r * 0.6f);
                mesh.ball(0xFFFFFF, s * x - r * 0.35f, y - r * 0.45f, z - r * 0.55f, r * 0.32f, r * 0.32f, r * 0.2f);
            }
        }
    }

    public static void draw(OrderedRenderCommandQueue queue, MatrixStack matrices, int light,
                            PlayerEntityRenderState state) {
        int model = of(state);
        // невидимку не выдаём
        if (model == 0 || state.invisible) return;
        detail(state);
        Ctx c = new Ctx(queue, matrices, light, LivingEntityRenderer.getOverlay(state, 0), new Mesh());
        Mesh mesh = c.mesh;
        float swing = MathHelper.cos(state.limbSwingAnimationProgress * 0.6662f) * state.limbSwingAmplitude;
        float yaw = state.relativeHeadYaw * MathHelper.RADIANS_PER_DEGREE;
        float pitch = state.pitch * MathHelper.RADIANS_PER_DEGREE;
        float head = headPivot(model, state);

        // координаты как у модели игрока: y вниз, 0 на шее, 24 у ног, перёд в сторону -z
        switch (model) {
            case 1 -> { // зайчик
                int fur = 0xF4F0EA, pink = 0xFF9DB8, dark = 0x2A2030;
                c.part(0, head, 0, pitch, yaw, () -> {
                    c.still("head0", m2 -> {
                    m2.ball(fur, 0, -3.8f, 0, 5.4f, 4.8f, 4.8f);
                    for (int s = -1; s <= 1; s += 2) {
                        m2.tube(new float[][]{{s * 2.2f, -7.5f, 0}, {s * 2.8f, -11, 0}, {s * 3.3f, -14.5f, 0.4f},
                                {s * 3.5f, -17, 0.8f}}, new float[]{1.1f, 1.7f, 1.5f, 0.2f}, 0.55f, fur);
                        m2.tube(new float[][]{{s * 2.4f, -9, -0.75f}, {s * 3, -12, -0.75f}, {s * 3.3f, -15, -0.3f}},
                                new float[]{0.4f, 0.95f, 0.1f}, 0.35f, pink);
                        m2.ball(0xFFC0D0, s * 3.6f, -2.2f, -3.8f, 1.1f, 0.7f, 0.6f);
                    }
                    Ctx.eyes(m2, 2.2f, -4.4f, -4.4f, 0.95f, dark);
                    m2.ball(pink, 0, -2.8f, -4.8f, 0.8f, 0.6f, 0.6f);
                });
                });
                c.still("body1", m2 -> {
                m2.ball(fur, 0, 10, 0, 4.4f, 6.8f, 3.4f);
                m2.ball(0xFFFFFF, 0, 11, -1.6f, 2.8f, 4.6f, 2.2f);
                m2.ball(0xFFFFFF, 0, 14, 3.8f, 2.2f, 2.2f, 2.2f);
                });
                limbs(c, swing, fur, pink, 5, 15.5f, 7);
            }
            case 2 -> { // робот
                int steel = 0x9AA4B2, frame = 0x4A5262, glow = 0x40E8FF;
                c.part(0, head, 0, pitch, yaw, () -> {
                    c.still("head1", m2 -> {
                    m2.ball(steel, 0, -4.5f, 0, 5, 4.2f, 4.6f);
                    m2.ball(0x101820, 0, -4.6f, -2.4f, 4.2f, 2.1f, 2.6f);
                    m2.ball(glow, -1.7f, -4.7f, -4.7f, 0.9f, 0.9f, 0.5f);
                    m2.ball(glow, 1.7f, -4.7f, -4.7f, 0.9f, 0.9f, 0.5f);
                    m2.tube(new float[][]{{0, -8.4f, 0}, {0, -11.5f, 0}}, new float[]{0.35f, 0.35f}, 1, frame);
                    m2.ball(0xFF4040, 0, -12, 0, 1.1f, 1.1f, 1.1f);
                    for (int s = -1; s <= 1; s += 2) m2.ball(frame, s * 5, -4.5f, 0, 0.9f, 1.7f, 1.7f);
                });
                });
                c.still("body2", m2 -> {
                m2.lathe(0, 0, new float[][]{{1.4f, -0.5f}, {3.8f, 0.8f}, {4.2f, 3}, {3.4f, 9}, {3.8f, 11}, {2, 12.5f}},
                        frame, steel, steel, frame, frame);
                m2.ball(glow, 0, 4.5f, -3.8f, 1.5f, 1.5f, 0.7f);
                });
                limbs(c, swing, steel, frame, 5.3f, 12, 11);
            }
            case 3 -> { // призрак
                int sheet = 0xE8F4FF, dark = 0x202838;
                c.part(0, head, 0, pitch * 0.5f, yaw, () -> {
                    c.still("head2", m2 -> {
                    m2.ball(sheet, 0, -3, 0, 5.8f, 6, 5.6f);
                    Ctx.eyes(m2, 2.1f, -3.4f, -5.2f, 1.25f, dark);
                    m2.ball(dark, 0, 0.2f, -5.3f, 1, 1.4f, 0.6f);
                });
                });
                c.part(0, head, 0, 0, 0, () -> {
                    mesh.lathe(0, 0, new float[][]{{4.6f, 0}, {5.4f, 6}, {6, 11}, {6.6f, 15}}, sheet);
                    for (int i = 0; i < 10; i++) {
                        double a = Math.PI * 2 * i / 10;
                        float x = (float) Math.cos(a) * 5.4f, z = (float) Math.sin(a) * 5.4f;
                        float len = 18.5f + MathHelper.sin(state.age * 0.2f + i * 1.9f) * 1.5f;
                        mesh.tube(new float[][]{{x, 14, z}, {x * 1.08f, (14 + len) / 2, z * 1.08f}, {x, len, z}},
                                new float[]{1.9f, 1.3f, 0.1f}, 1, sheet);
                    }
                    for (int s = -1; s <= 1; s += 2) {
                        float wave = MathHelper.sin(state.age * 0.15f + s) * 1.2f;
                        mesh.tube(new float[][]{{s * 4.6f, 5, 0}, {s * 7.5f, 7 + wave * 0.5f, -0.5f}, {s * 9.5f, 8 + wave, -1}},
                                new float[]{1.9f, 1.4f, 0.7f}, 1, sheet);
                    }
                });
            }
            case 4 -> { // лягушонок
                int green = 0x5CC850, belly = 0xD8F0A0, dark = 0x182810;
                c.part(0, head, 0, pitch * 0.6f, yaw, () -> {
                    c.still("head3", m2 -> {
                    m2.ball(green, 0, -2.6f, -0.4f, 6.4f, 4.4f, 5);
                    for (int s = -1; s <= 1; s += 2) {
                        m2.ball(green, s * 3.4f, -7, -1.6f, 2.7f, 2.7f, 2.7f);
                        m2.ball(0xFFFFFF, s * 3.4f, -7.2f, -3.3f, 1.9f, 1.9f, 1.3f);
                        m2.ball(dark, s * 3.4f, -7.2f, -4.5f, 1, 1.1f, 0.4f);
                        m2.ball(0xF08890, s * 4.3f, -1.4f, -4, 1.1f, 0.7f, 0.6f);
                    }
                    m2.tube(new float[][]{{-3.4f, -1.6f, -4.7f}, {-1.5f, -0.5f, -5.3f}, {1.5f, -0.5f, -5.3f},
                            {3.4f, -1.6f, -4.7f}}, new float[]{0.25f, 0.35f, 0.35f, 0.25f}, 1, dark);
                });
                });
                c.still("body4", m2 -> {
                m2.ball(green, 0, 11.5f, 0, 5, 7, 4);
                m2.ball(belly, 0, 12.5f, -1.8f, 3.4f, 5.2f, 2.6f);
                });
                limbs(c, swing, green, belly, 5.6f, 17, 7);
            }
            default -> { // котик
                int fur = 0xF0A050, cream = 0xFFF0D8, dark = 0x2A1C14;
                c.part(0, head, 0, pitch, yaw, () -> {
                    c.still("head4", m2 -> {
                    m2.ball(fur, 0, -3.8f, 0, 5.8f, 4.8f, 4.8f);
                    for (int s = -1; s <= 1; s += 2) {
                        m2.tube(new float[][]{{s * 3.2f, -6.6f, 0}, {s * 4, -9, 0}, {s * 4.7f, -11.4f, 0}},
                                new float[]{2.2f, 1.3f, 0.1f}, 0.5f, fur);
                        m2.tube(new float[][]{{s * 3.3f, -7.4f, -0.9f}, {s * 4, -9.2f, -0.6f}, {s * 4.4f, -10.6f, -0.3f}},
                                new float[]{1.2f, 0.7f, 0.05f}, 0.3f, 0xFFA8B8);
                        for (int i = 0; i < 3; i++) {
                            m2.tube(new float[][]{{s * 2, -2.2f + i * 0.5f, -4.7f}, {s * 7.2f, -3 + i * 1.1f, -3.8f}},
                                    new float[]{0.13f, 0.08f}, 1, cream);
                        }
                        m2.ball(cream, s * 1.1f, -1.9f, -4.1f, 1.5f, 1.1f, 1.1f);
                    }
                    Ctx.eyes(m2, 2.3f, -4.6f, -4.4f, 1, dark);
                    m2.ball(0xFF8098, 0, -2.7f, -5.1f, 0.7f, 0.5f, 0.5f);
                });
                });
                c.still("body5", m2 -> {
                m2.ball(fur, 0, 10, 0, 4.2f, 6.8f, 3.2f);
                m2.ball(cream, 0, 11, -1.5f, 2.7f, 4.6f, 2.1f);
                });
                float wag = MathHelper.sin(state.age * 0.12f) * 2.5f;
                mesh.tube(new float[][]{{0, 14, 3}, {wag * 0.3f, 15, 6}, {wag * 0.7f, 12.5f, 8}, {wag, 9, 8.5f},
                        {wag, 6.5f, 7.6f}}, new float[]{1.1f, 1.1f, 1, 0.95f, 0.8f}, 1, fur, fur, fur, cream);
                limbs(c, swing, fur, cream, 4.8f, 15.5f, 7);
            }
        }
        mesh.submit(queue, matrices, light, c.overlay);
        Mesh.detail = 1f;
    }

    /** Две ноги до земли и две руки, качаются при ходьбе. */
    private static void limbs(Ctx c, float swing, int color, int tip, float shoulder, float hip, float arm) {
        float leg = 24 - hip;
        for (int side = -1; side <= 1; side += 2) {
            int s = side;
            c.part(s * 2.2f, hip, 0, swing * 1.2f * s, 0, () -> c.still("leg" + color + ":" + hip, mesh -> {
                mesh.tube(new float[][]{{0, -1, 0}, {0, leg - 1.5f, 0}}, new float[]{1.9f, 1.5f}, 1, color);
                mesh.ball(tip, 0, leg - 1.2f, -0.9f, 2, 1.3f, 2.8f);
            }));
            float top = hip >= 15 ? 7 : 2;
            c.part(s * shoulder, top, 0, -swing * s, 0, () -> c.still("arm" + color + ":" + s + ":" + arm, mesh -> {
                mesh.tube(new float[][]{{-s * 1.2f, 0, 0}, {s * 0.2f, 1.5f, 0}, {s * 0.5f, arm, 0}},
                        new float[]{1.5f, 1.5f, 1.2f}, 1, color);
                mesh.ball(tip, s * 0.5f, arm + 0.6f, 0, 1.6f, 1.6f, 1.6f);
            }));
        }
    }
}
