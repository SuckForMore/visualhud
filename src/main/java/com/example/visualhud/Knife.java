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
    public static final String[] NAMES = {"Штык-нож", "Керамбит", "Бабочка", "Танто", "Кинжал"};

    private Knife() {}

    public static boolean active(ItemStack stack) {
        Config c = Config.INSTANCE;
        if (!c.knife) return false;
        return !c.knifeWeaponOnly || stack.isIn(ItemTags.SWORDS) || stack.isIn(ItemTags.AXES)
                || stack.isOf(Items.TRIDENT) || stack.isOf(Items.MACE);
    }

    public static void draw(OrderedRenderCommandQueue queue, MatrixStack m, int light, float side,
                            float swingProgress, float equipProgress) {
        Config c = Config.INSTANCE;
        float wave = MathHelper.sin(swingProgress * MathHelper.PI);
        float arc = MathHelper.sin(MathHelper.sqrt(swingProgress) * MathHelper.PI);
        int overlay = OverlayTexture.DEFAULT_UV;

        m.push();
        if (c.hands) m.translate(side * c.handSide, c.handHeight, -c.handDistance);
        m.translate(side * (0.36f - 0.35f * arc), -0.27f - equipProgress * 0.7f + 0.08f * wave, -0.75f - 0.15f * wave);
        float scale = 0.55f * (c.hands ? c.handScale : 1f);
        m.scale(scale, scale, scale);
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * (15 + 25 * arc)));
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * (18 + 55 * wave)));
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-25 - 35 * wave));

        // рукав и перчатка
        m.push();
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * 18));
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-30));
        Mesh.box(queue, m, light, overlay, 0x3A4A32, -2.6f, -18, -2.6f, 2.6f, -5, 2.6f);
        Mesh.box(queue, m, light, overlay, 0x2C3826, -2.8f, -6, -2.8f, 2.8f, -4, 2.8f);
        Mesh.box(queue, m, light, overlay, 0x1E1E22, -2.3f, -4, -2.3f, 2.3f, 0, 2.3f);
        m.pop();
        // пальцы вокруг рукояти
        for (int i = 0; i < 4; i++) {
            float y = -2.6f + i * 1.5f;
            Mesh.box(queue, m, light, overlay, 0x28282E, -2.1f, y, -2.2f, 2.1f, y + 1.25f, 1.6f);
        }
        Mesh.box(queue, m, light, overlay, 0x1E1E22, side * -2.6f - 0.8f, -0.5f, -2.4f, side * -2.6f + 0.8f, 3.2f, -0.8f);

        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * -5));
        blade(queue, m, light, Math.floorMod(c.knifeType, NAMES.length), c.knifeColor, swingProgress);
        m.pop();
    }

    private static void blade(OrderedRenderCommandQueue q, MatrixStack m, int light, int type, int steel, float swing) {
        int o = OverlayTexture.DEFAULT_UV;
        int edge = lighten(steel), grip = 0x18181C, metal = 0x70747C;
        // рукоять: от -4 до 3.5 по вертикали, лезвие выше
        switch (type) {
            case 1 -> { // керамбит: изогнутый серп и кольцо
                Mesh.box(q, m, light, o, grip, -1.1f, -4, -0.9f, 1.1f, 3.5f, 0.9f);
                Mesh.box(q, m, light, o, metal, -2, -7, -0.5f, 2, -6, 0.5f);
                Mesh.box(q, m, light, o, metal, -2, -6, -0.5f, -1, -4, 0.5f);
                Mesh.box(q, m, light, o, metal, 1, -6, -0.5f, 2, -4, 0.5f);
                Mesh.slab(q, m, light, o, steel, 0.7f, new float[]{-1.1f, 3.5f, 1.4f, 3.5f, 2.6f, 7.5f, 0.2f, 7});
                Mesh.slab(q, m, light, o, steel, 0.6f, new float[]{0.2f, 7, 2.6f, 7.5f, 4.8f, 10.5f, 2.8f, 9.8f});
                Mesh.slab(q, m, light, o, edge, 0.4f, new float[]{2.8f, 9.8f, 4.8f, 10.5f, 7.4f, 11.2f, 7.4f, 11.2f});
            }
            case 2 -> { // бабочка: две рукояти раскрываются при ударе
                float spread = 0.25f + 1.6f * MathHelper.sin(swing * MathHelper.PI);
                for (int s = -1; s <= 1; s += 2) {
                    m.push();
                    m.translate(0, 3.5f / 16f, 0);
                    m.multiply(RotationAxis.POSITIVE_Z.rotation(s * spread * 0.35f));
                    Mesh.box(q, m, light, o, grip, s * 0.9f - 0.55f, -8, -0.7f, s * 0.9f + 0.55f, 0, 0.7f);
                    for (int i = 0; i < 4; i++) {
                        Mesh.box(q, m, light, o, metal, s * 0.9f - 0.3f, -7 + i * 1.8f, -0.85f, s * 0.9f + 0.3f, -6.2f + i * 1.8f, 0.85f);
                    }
                    m.pop();
                }
                Mesh.slab(q, m, light, o, steel, 0.6f, new float[]{-1, 3.5f, 1, 3.5f, 1, 11, -1, 11});
                Mesh.slab(q, m, light, o, edge, 0.4f, new float[]{-1, 11, 1, 11, -0.3f, 14, -0.3f, 14});
            }
            case 3 -> { // танто
                Mesh.box(q, m, light, o, grip, -1, -4, -0.9f, 1, 3, 0.9f);
                Mesh.box(q, m, light, o, metal, -1.7f, 3, -1, 1.7f, 4, 1);
                Mesh.slab(q, m, light, o, steel, 0.7f, new float[]{-1.1f, 4, 1.1f, 4, 1.1f, 12.5f, -1.1f, 12.5f});
                Mesh.slab(q, m, light, o, edge, 0.5f, new float[]{-1.1f, 12.5f, 1.1f, 12.5f, -1.1f, 15, -1.1f, 15});
            }
            case 4 -> { // кинжал
                Mesh.box(q, m, light, o, grip, -0.9f, -4, -0.9f, 0.9f, 3, 0.9f);
                Mesh.box(q, m, light, o, 0xC8A040, -1.3f, -5, -1.2f, 1.3f, -4, 1.2f);
                Mesh.box(q, m, light, o, 0xC8A040, -3, 3, -0.8f, 3, 4, 0.8f);
                Mesh.slab(q, m, light, o, steel, 0.6f, new float[]{-1.2f, 4, 0, 4, 0, 15, -0.8f, 11.5f});
                Mesh.slab(q, m, light, o, edge, 0.6f, new float[]{0, 4, 1.2f, 4, 0.8f, 11.5f, 0, 15});
            }
            default -> { // штык-нож
                Mesh.box(q, m, light, o, grip, -1, -4, -0.9f, 1, 3, 0.9f);
                Mesh.box(q, m, light, o, metal, -2.2f, 3, -0.8f, 1.6f, 4, 0.8f);
                Mesh.slab(q, m, light, o, steel, 0.6f, new float[]{-1, 4, 1.1f, 4, 1.1f, 11.5f, -1, 11.5f});
                Mesh.slab(q, m, light, o, edge, 0.4f, new float[]{-1, 11.5f, 1.1f, 11.5f, 0.6f, 14.5f, 0.6f, 14.5f});
                Mesh.box(q, m, light, o, metal, -0.2f, 4.5f, -0.4f, 0.2f, 10.5f, 0.4f);
            }
        }
    }

    private static int lighten(int rgb) {
        int r = Math.min(255, ((rgb >> 16) & 255) + 50);
        int g = Math.min(255, ((rgb >> 8) & 255) + 50);
        int b = Math.min(255, (rgb & 255) + 50);
        return (r << 16) | (g << 8) | b;
    }
}
