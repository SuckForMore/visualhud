package com.example.visualhud;

import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

/** Цветные объёмные фигуры с обычным освещением игры. Координаты в пикселях модели (1/16 блока). */
public final class Mesh {
    private static final Identifier WHITE = Identifier.of("visualhud", "textures/white.png");

    private Mesh() {}

    private static RenderLayer layer() {
        return RenderLayers.entityCutoutNoCull(WHITE);
    }

    public static void box(OrderedRenderCommandQueue queue, MatrixStack matrices, int light, int overlay, int color,
                           float x1, float y1, float z1, float x2, float y2, float z2) {
        queue.submitCustom(matrices, layer(), (entry, vc) -> {
            float[][] p = {{x1, y1}, {x2, y1}, {x2, y2}, {x1, y2}};
            face(vc, entry, light, overlay, color, 0, 0, -1, v(p[0], z1), v(p[1], z1), v(p[2], z1), v(p[3], z1));
            face(vc, entry, light, overlay, color, 0, 0, 1, v(p[0], z2), v(p[1], z2), v(p[2], z2), v(p[3], z2));
            face(vc, entry, light, overlay, color, -1, 0, 0, v(p[0], z1), v(p[0], z2), v(p[3], z2), v(p[3], z1));
            face(vc, entry, light, overlay, color, 1, 0, 0, v(p[1], z1), v(p[1], z2), v(p[2], z2), v(p[2], z1));
            face(vc, entry, light, overlay, color, 0, -1, 0, v(p[0], z1), v(p[1], z1), v(p[1], z2), v(p[0], z2));
            face(vc, entry, light, overlay, color, 0, 1, 0, v(p[3], z1), v(p[2], z1), v(p[2], z2), v(p[3], z2));
        });
    }

    /** Плоский четырёхугольник в плоскости XY с толщиной по Z: лезвия ножей. */
    public static void slab(OrderedRenderCommandQueue queue, MatrixStack matrices, int light, int overlay, int color,
                            float thickness, float[] q) {
        queue.submitCustom(matrices, layer(), (entry, vc) -> {
            float z1 = -thickness / 2, z2 = thickness / 2;
            float[][] a = new float[4][], b = new float[4][];
            for (int i = 0; i < 4; i++) {
                a[i] = new float[]{q[i * 2], q[i * 2 + 1], z1};
                b[i] = new float[]{q[i * 2], q[i * 2 + 1], z2};
            }
            face(vc, entry, light, overlay, color, 0, 0, -1, a[0], a[1], a[2], a[3]);
            face(vc, entry, light, overlay, color, 0, 0, 1, b[0], b[1], b[2], b[3]);
            for (int i = 0; i < 4; i++) {
                int j = (i + 1) % 4;
                face(vc, entry, light, overlay, color, 0, 1, 0, a[i], a[j], b[j], b[i]);
            }
        });
    }

    private static float[] v(float[] xy, float z) {
        return new float[]{xy[0], xy[1], z};
    }

    private static void face(VertexConsumer vc, MatrixStack.Entry entry, int light, int overlay, int color,
                             float nx, float ny, float nz, float[]... points) {
        for (float[] p : points) {
            vc.vertex(entry, p[0] / 16f, p[1] / 16f, p[2] / 16f)
                    .color(0xFF000000 | color)
                    .texture(0.5f, 0.5f)
                    .overlay(overlay)
                    .light(light)
                    .normal(entry, nx, ny, nz);
        }
    }
}
