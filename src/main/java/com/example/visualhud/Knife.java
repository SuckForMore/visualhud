package com.example.visualhud;

import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/** Рука в перчатке с ножом от первого лица вместо обычной руки. */
public final class Knife {
    public static final String[] NAMES = {"M9 байонет", "Керамбит", "Бабочка", "Танто", "Кинжал", "Охотничий"};
    public static final String[] FINISHES = {"Один цвет", "Градиент", "Радуга"};
    private static final long FLIP_MS = 1300;
    private static final int GRIP = 0x1A1A20, METAL = 0x80858F, GOLD = 0xC8A040;

    private static long flipStart;
    private static boolean lowered = true;

    private Knife() {}

    public static boolean active(ItemStack stack) {
        Config c = Config.INSTANCE;
        if (!c.knife) return false;
        return !c.knifeWeaponOnly || stack.isIn(ItemTags.SWORDS) || stack.isIn(ItemTags.AXES)
                || stack.isOf(Items.TRIDENT) || stack.isOf(Items.MACE);
    }

    /** Прокрутить нож (клавиша осмотра и доставание). */
    public static void inspect() {
        flipStart = System.currentTimeMillis();
    }

    private static float flip() {
        float p = (System.currentTimeMillis() - flipStart) / (float) FLIP_MS;
        return p >= 1 ? 0 : MathHelper.clamp(p, 0, 1);
    }

    private static float smooth(float t) {
        return t * t * (3 - 2 * t);
    }

    public static void draw(OrderedRenderCommandQueue queue, MatrixStack m, int light, float side,
                            float swingProgress, float equipProgress) {
        Config c = Config.INSTANCE;
        if (equipProgress > 0.6f) lowered = true;
        else if (lowered && equipProgress < 0.5f) {
            lowered = false;
            inspect();
        }
        float wave = MathHelper.sin(swingProgress * MathHelper.PI);
        float arc = MathHelper.sin(MathHelper.sqrt(swingProgress) * MathHelper.PI);
        float flip = flip();
        float show = MathHelper.sin(flip * MathHelper.PI); // нож поднимается к центру во время прокрута
        int overlay = OverlayTexture.DEFAULT_UV;
        int type = Math.floorMod(c.knifeType, NAMES.length);

        m.push();
        if (c.hands) m.translate(side * c.handSide, c.handHeight, -c.handDistance);
        m.translate(side * (0.36f - 0.35f * arc - 0.09f * show),
                -0.27f - equipProgress * 0.7f + 0.08f * wave + 0.04f * show, -0.75f - 0.15f * wave);
        float scale = 0.55f * (c.hands ? c.handScale : 1f);
        m.scale(scale, scale, scale);
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * (15 + 25 * arc)));
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * (18 + 55 * wave)));
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-25 - 35 * wave));

        Mesh mesh = new Mesh();
        // рукав и перчатка
        m.push();
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * 18));
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-30));
        mesh.tube(new float[][]{{0, -18, 0}, {0, -6, 0}}, new float[]{3.1f, 2.6f}, 1, 0x3A4A32);
        mesh.tube(new float[][]{{0, -6.4f, 0}, {0, -4.6f, 0}}, new float[]{2.85f, 2.85f}, 1, 0x2C3826);
        mesh.tube(new float[][]{{0, -4.8f, 0}, {0, -2.5f, 0}, {0, 0, 0}}, new float[]{2.2f, 2.5f, 2.1f}, 0.9f, GRIP);
        mesh.submit(queue, m, light, overlay);
        m.pop();
        // пальцы вокруг рукояти и большой палец
        for (int i = 0; i < 4; i++) {
            float y = -2.1f + i * 1.35f;
            mesh.tube(new float[][]{{-2, y, 0.9f}, {-1.4f, y, -1.6f}, {0.6f, y, -2}, {1.9f, y, -0.9f}},
                    new float[]{0.75f, 0.75f, 0.72f, 0.6f}, 1, 0x2A2A32);
        }
        mesh.tube(new float[][]{{side * -2.2f, -1.4f, 0}, {side * -2.3f, 1, -1.5f}, {side * -1.2f, 2.8f, -1.4f}},
                new float[]{1.1f, 0.85f, 0.65f}, 1, 0x2A2A32);
        mesh.submit(queue, m, light, overlay);

        // зеркально для левой руки
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * -5));
        if (flip > 0 && type != 2) {
            m.translate(0, -0.5f / 16f, 0);
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * 55 * show));
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * 360 * smooth(flip)));
            m.translate(0, 0.5f / 16f, 0);
        }
        blade(queue, m, mesh, light, overlay, type, swingProgress, flip);
        m.pop();
    }

    /** Цвет металла на высоте t (0 у гарды, 1 на острие). */
    private static int steel(float t) {
        Config c = Config.INSTANCE;
        return switch (Math.floorMod(c.knifeFinish, FINISHES.length)) {
            case 1 -> Mesh.mix(c.knifeColor, c.knifeColor2, MathHelper.clamp(t, 0, 1));
            case 2 -> Colors.hsv((t * 0.7f + System.currentTimeMillis() % 4000 / 4000f) % 1f, 0.75f, 0.95f);
            default -> c.knifeColor;
        };
    }

    /**
     * Лезвие по сечениям {y, обух x, режущая кромка x}: плоские щёки, светлая фаска и тонкая кромка.
     */
    private static void profile(Mesh mesh, float thickness, float[][] s) {
        float low = s[0][0], high = s[s.length - 1][0];
        for (int i = 0; i + 1 < s.length; i++) {
            float[] a = s[i], b = s[i + 1];
            float ta = (a[0] - low) / (high - low), tb = (b[0] - low) / (high - low);
            int ca = steel(ta), cb = steel(tb);
            float ma = a[1] + (a[2] - a[1]) * 0.55f, mb = b[1] + (b[2] - b[1]) * 0.55f;
            for (int side = -1; side <= 1; side += 2) {
                float z = side * thickness / 2;
                float[] sa = {a[1], a[0], z}, sb = {b[1], b[0], z}, qa = {ma, a[0], z}, qb = {mb, b[0], z};
                float[] ea = {a[2], a[0], 0}, eb = {b[2], b[0], 0};
                mesh.face(sa, qa, qb, sb, ca, ca, cb, cb);
                mesh.face(qa, ea, eb, qb, Mesh.shade(ca, 1.15f), Mesh.mix(ca, 0xFFFFFF, 0.55f),
                        Mesh.mix(cb, 0xFFFFFF, 0.55f), Mesh.shade(cb, 1.15f));
            }
            float z = thickness / 2;
            mesh.face(new float[]{a[1], a[0], -z}, new float[]{a[1], a[0], z}, new float[]{b[1], b[0], z},
                    new float[]{b[1], b[0], -z}, Mesh.shade(ca, 0.7f), Mesh.shade(ca, 0.7f),
                    Mesh.shade(cb, 0.7f), Mesh.shade(cb, 0.7f));
        }
    }

    /** Рукоять с накладками и заклёпками. */
    private static void handle(Mesh mesh, int color, float bottom, float top) {
        mesh.tube(new float[][]{{0, bottom, 0}, {0, bottom + 1, 0}, {0, (bottom + top) / 2, 0}, {0, top, 0}},
                new float[]{1, 1.35f, 1.1f, 1.25f}, 0.65f, color);
        for (int i = 0; i < 3; i++) {
            mesh.ball(METAL, 0, bottom + 1.5f + i * (top - bottom - 2) / 2.5f, 0, 0.35f, 0.35f, 0.95f);
        }
    }

    private static void blade(OrderedRenderCommandQueue q, MatrixStack m, Mesh mesh, int light, int overlay,
                              int type, float swing, float flip) {
        switch (type) {
            case 1 -> { // керамбит: серп и кольцо
                handle(mesh, GRIP, -4, 3.5f);
                // кольцо в плоскости лезвия
                float[][] ring = new float[26][];
                float[] radii = new float[26];
                for (int i = 0; i < 26; i++) {
                    double a = Math.PI * 2 * i / 24;
                    ring[i] = new float[]{(float) Math.cos(a) * 1.9f, -6 + (float) Math.sin(a) * 1.9f, 0};
                    radii[i] = 0.6f;
                }
                mesh.tube(ring, radii, 1, METAL);
                mesh.tube(new float[][]{{0, 3.1f, 0}, {0.1f, 4.1f, 0}}, new float[]{1.6f, 1.5f}, 0.6f, METAL);
                profile(mesh, 0.75f, new float[][]{{4, -1.2f, 1.2f}, {5.5f, -0.9f, 2}, {7, -0.3f, 2.7f},
                        {8.5f, 0.6f, 3.4f}, {9.8f, 1.8f, 4.3f}, {10.9f, 3.2f, 5.3f}, {11.6f, 4.8f, 6.3f},
                        {11.9f, 6.5f, 7.2f}, {11.95f, 7.6f, 7.65f}});
            }
            case 2 -> { // бабочка: лезвие и вторая рукоять крутятся вокруг оси
                float e = smooth(flip);
                float bladeAngle = flip == 0 ? 0 : 180 * MathHelper.sin(flip * MathHelper.TAU) + swing * 0;
                float loose = flip == 0 ? 0 : 360 * e;
                float[] angles = {0, loose};
                for (int h = 0; h < 2; h++) {
                    int s = h == 0 ? -1 : 1;
                    m.push();
                    m.translate(0, 3.5f / 16f, 0);
                    m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(angles[h]));
                    mesh.tube(new float[][]{{s * 0.8f, 0.3f, 0}, {s * 1, -2, 0}, {s * 0.95f, -6, 0}, {s * 0.8f, -8.5f, 0}},
                            new float[]{0.65f, 0.85f, 0.8f, 0.55f}, 0.75f, METAL);
                    for (int i = 0; i < 4; i++) {
                        mesh.ball(GRIP, s * 0.97f, -1.9f - i * 1.6f, 0, 0.42f, 0.55f, 0.75f);
                    }
                    mesh.ball(GOLD, s * 0.65f, 0, 0, 0.45f, 0.45f, 0.75f);
                    mesh.submit(q, m, light, overlay);
                    m.pop();
                }
                m.push();
                m.translate(0, 3.5f / 16f, 0);
                m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(bladeAngle));
                profile(mesh, 0.6f, new float[][]{{-0.4f, -1, 1}, {1, -1.1f, 1}, {4, -1.1f, 1.1f}, {7, -1.1f, 1.15f},
                        {8.8f, -0.9f, 1.1f}, {10.2f, -0.5f, 0.7f}, {11.4f, 0, 0.05f}});
                mesh.submit(q, m, light, overlay);
                m.pop();
            }
            case 3 -> { // танто
                handle(mesh, GRIP, -4, 3);
                mesh.tube(new float[][]{{0, 2.9f, 0}, {0, 4.1f, 0}}, new float[]{2, 1.9f}, 0.55f, METAL);
                profile(mesh, 0.75f, new float[][]{{4, -1.1f, 1.15f}, {8, -1.1f, 1.2f}, {12, -1.1f, 1.25f},
                        {15.5f, -1.05f, -1}});
            }
            case 4 -> { // кинжал
                handle(mesh, 0x401820, -4, 3);
                mesh.ball(GOLD, 0, -4.6f, 0, 1.4f, 1.1f, 1.1f);
                mesh.tube(new float[][]{{-3.4f, 4.4f, 0}, {-2, 3.5f, 0}, {0, 3.3f, 0}, {2, 3.5f, 0}, {3.4f, 4.4f, 0}},
                        new float[]{0.35f, 0.7f, 0.95f, 0.7f, 0.35f}, 0.9f, GOLD);
                float[][] right = {{4, 0, 1.4f}, {8, 0, 1.15f}, {12, 0, 0.9f}, {16, 0, 0.02f}};
                float[][] left = new float[right.length][];
                for (int i = 0; i < right.length; i++) left[i] = new float[]{right[i][0], 0, -right[i][2]};
                profile(mesh, 0.7f, right);
                profile(mesh, 0.7f, left);
            }
            case 5 -> { // охотничий: широкий с подъёмом к острию
                handle(mesh, 0x6A4228, -4, 3);
                mesh.tube(new float[][]{{0, 2.9f, 0}, {0, 4, 0}}, new float[]{2.1f, 1.9f}, 0.6f, GOLD);
                profile(mesh, 0.8f, new float[][]{{4, -1.1f, 1.2f}, {6, -1.1f, 1.7f}, {8.5f, -1.1f, 2.1f},
                        {10.5f, -0.6f, 2}, {12, -0.4f, 1.5f}, {13.5f, -0.5f, 0.6f}, {14.6f, -0.9f, -0.85f}});
            }
            default -> { // M9: пила на обухе и скошенное острие
                handle(mesh, 0x202830, -4, 3);
                mesh.box(METAL, -2.6f, 3, -0.8f, 1.6f, 4, 0.8f);
                mesh.torus(METAL, -2.6f, 4.8f, 0, 1, 0.35f);
                profile(mesh, 0.7f, new float[][]{{4, -1.15f, 1.15f}, {5, -1.15f, 1.3f}, {11.5f, -1.15f, 1.3f},
                        {13, -0.8f, 1.2f}, {14.5f, -0.2f, 0.85f}, {15.8f, 0.4f, 0.45f}});
                for (int i = 0; i < 6; i++) {
                    float y = 5.2f + i * 0.9f;
                    mesh.face(Mesh.shade(steel(0.2f), 0.8f), new float[]{-1.1f, y, 0}, new float[]{-1.75f, y + 0.25f, 0},
                            new float[]{-1.1f, y + 0.75f, 0}, new float[]{-1.1f, y + 0.75f, 0});
                }
                for (int side = -1; side <= 1; side += 2) { // дол
                    mesh.box(Mesh.shade(steel(0.4f), 0.65f), -0.55f, 5, side * 0.34f, -0.15f, 11, side * 0.4f);
                }
            }
        }
        mesh.submit(q, m, light, overlay);
    }
}
