package com.example.visualhud;

import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Объёмная геометрия с освещением игры: гладкие тела вращения, шары, трубки и плоские грани.
 * Координаты в пикселях модели (1/16 блока). Число граней зависит от размера детали,
 * а неподвижные части строятся один раз и берутся из кэша.
 */
public final class Mesh {
    public static final int GLOW = 0xF000F0;
    private static final Identifier WHITE = Identifier.of("visualhud", "textures/white.png");

    /** Готовая геометрия: по 6 чисел (позиция и нормаль) и цвет на вершину. */
    public record Baked(float[] data, int[] colors) {}

    private static final Map<String, Baked> CACHE = new HashMap<>();
    /** Доля граней от обычной: меньше для низкого качества и далёких игроков. */
    public static float detail = 1f;

    private static int parts(int normal) {
        return Math.max(3, Math.round(normal * detail));
    }

    /** Сколько граней ушло в отрисовку (для проверки нагрузки). */
    public static long quads;

    private float[] data = new float[1536];
    private int[] colors = new int[256];
    private int size;

    private Baked bake() {
        Baked baked = new Baked(Arrays.copyOf(data, size * 6), Arrays.copyOf(colors, size));
        size = 0;
        return baked;
    }

    public void submit(OrderedRenderCommandQueue queue, MatrixStack matrices, int light, int overlay) {
        if (size > 0) draw(bake(), queue, matrices, light, overlay);
    }

    /** Часть, которая не меняется от кадра к кадру. */
    public static void cached(String key, java.util.function.Consumer<Mesh> build, OrderedRenderCommandQueue queue,
                              MatrixStack matrices, int light, int overlay) {
        key = key + '@' + detail;
        Baked baked = CACHE.get(key);
        if (baked == null) {
            if (CACHE.size() > 512) CACHE.clear();
            Mesh mesh = new Mesh();
            build.accept(mesh);
            baked = mesh.bake();
            CACHE.put(key, baked);
        }
        draw(baked, queue, matrices, light, overlay);
    }

    private static void draw(Baked baked, OrderedRenderCommandQueue queue, MatrixStack matrices, int light, int overlay) {
        quads += baked.colors().length / 4;
        queue.submitCustom(matrices, RenderLayers.entityCutoutNoCull(WHITE), (entry, vc) -> {
            float[] d = baked.data();
            int[] c = baked.colors();
            for (int i = 0, o = 0; i < c.length; i++, o += 6) {
                vc.vertex(entry, d[o] / 16f, d[o + 1] / 16f, d[o + 2] / 16f)
                        .color(c[i])
                        .texture(0.5f, 0.5f)
                        .overlay(overlay)
                        .light(light)
                        .normal(entry, d[o + 3], d[o + 4], d[o + 5]);
            }
        });
    }

    private void vertex(float x, float y, float z, float nx, float ny, float nz, int color) {
        if (size == colors.length) {
            colors = Arrays.copyOf(colors, size * 2);
            data = Arrays.copyOf(data, size * 12);
        }
        int o = size * 6;
        data[o] = x;
        data[o + 1] = y;
        data[o + 2] = z;
        data[o + 3] = nx;
        data[o + 4] = ny;
        data[o + 5] = nz;
        colors[size++] = 0xFF000000 | color;
    }

    private void vertex(float[] p, float[] n, int color) {
        vertex(p[0], p[1], p[2], n[0], n[1], n[2], color);
    }

    /** Плоская грань, нормаль считается сама. Для треугольника повтори последнюю точку. */
    public void face(int color, float[] a, float[] b, float[] c, float[] d) {
        face(a, b, c, d, color, color, color, color);
    }

    public void face(float[] a, float[] b, float[] c, float[] d, int ca, int cb, int cc, int cd) {
        float ux = c[0] - a[0], uy = c[1] - a[1], uz = c[2] - a[2];
        float vx = d[0] - b[0], vy = d[1] - b[1], vz = d[2] - b[2];
        float[] n = normalize(uy * vz - uz * vy, uz * vx - ux * vz, ux * vy - uy * vx);
        vertex(a, n, ca);
        vertex(b, n, cb);
        vertex(c, n, cc);
        vertex(d, n, cd);
    }

    private static float[] normalize(float x, float y, float z) {
        float l = (float) Math.sqrt(x * x + y * y + z * z);
        return l < 1e-5f ? new float[]{0, 1, 0} : new float[]{x / l, y / l, z / l};
    }

    public void box(int color, float x1, float y1, float z1, float x2, float y2, float z2) {
        float[] a = {x1, y1, z1}, b = {x2, y1, z1}, c = {x2, y2, z1}, d = {x1, y2, z1};
        float[] e = {x1, y1, z2}, f = {x2, y1, z2}, g = {x2, y2, z2}, h = {x1, y2, z2};
        face(color, a, d, c, b);
        face(color, e, f, g, h);
        face(color, a, e, h, d);
        face(color, b, c, g, f);
        face(color, a, b, f, e);
        face(color, d, h, g, c);
    }

    /** Эллипсоид с гладким освещением. Мелким хватает меньшего числа граней. */
    public void ball(int color, float cx, float cy, float cz, float rx, float ry, float rz) {
        float r = Math.max(rx, Math.max(ry, rz));
        int rings = parts(r < 1.3f ? 4 : r < 3 ? 6 : 8), sides = Math.max(5, rings * 2 - (r < 1.3f ? 1 : 2));
        float[] ct = new float[rings + 1], st = new float[rings + 1], cp = new float[sides + 1], sp = new float[sides + 1];
        for (int i = 0; i <= rings; i++) {
            double t = Math.PI * i / rings - Math.PI / 2;
            ct[i] = (float) Math.cos(t);
            st[i] = (float) Math.sin(t);
        }
        for (int j = 0; j <= sides; j++) {
            cp[j] = (float) Math.cos(Math.PI * 2 * j / sides);
            sp[j] = (float) Math.sin(Math.PI * 2 * j / sides);
        }
        for (int i = 0; i < rings; i++) {
            for (int j = 0; j < sides; j++) {
                for (int k = 0; k < 4; k++) {
                    int a = k < 2 ? i : i + 1, b = k == 1 || k == 2 ? j + 1 : j;
                    float x = ct[a] * cp[b], y = st[a], z = ct[a] * sp[b];
                    float nx = x / rx, ny = y / ry, nz = z / rz;
                    float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                    vertex(cx + x * rx, cy + y * ry, cz + z * rz, nx / l, ny / l, nz / l, color);
                }
            }
        }
    }

    /**
     * Гладкая трубка по точкам пути. radii: толщина в каждой точке, colors: цвет каждого отрезка
     * (берётся по кругу). squash сплющивает сечение по Z.
     */
    public void tube(float[][] path, float[] radii, float squash, int... colors) {
        float widest = 0;
        for (float r : radii) widest = Math.max(widest, r);
        int sides = parts(widest < 0.5f ? 4 : widest < 1.5f ? 7 : 10);
        float[][][] rings = new float[path.length][sides][];
        float[][][] normals = new float[path.length][sides][];
        for (int i = 0; i < path.length; i++) {
            float[] from = path[Math.max(0, i - 1)], to = path[Math.min(path.length - 1, i + 1)];
            float[] dir = normalize(to[0] - from[0], to[1] - from[1], to[2] - from[2]);
            float[] helper = Math.abs(dir[2]) < 0.9f ? new float[]{0, 0, 1} : new float[]{1, 0, 0};
            float[] u = normalize(dir[1] * helper[2] - dir[2] * helper[1], dir[2] * helper[0] - dir[0] * helper[2],
                    dir[0] * helper[1] - dir[1] * helper[0]);
            float[] v = {dir[1] * u[2] - dir[2] * u[1], dir[2] * u[0] - dir[0] * u[2], dir[0] * u[1] - dir[1] * u[0]};
            for (int j = 0; j < sides; j++) {
                double a = Math.PI * 2 * j / sides;
                float c = (float) Math.cos(a), s = (float) Math.sin(a);
                float nx = u[0] * c + v[0] * s, ny = u[1] * c + v[1] * s, nz = u[2] * c + v[2] * s;
                rings[i][j] = new float[]{path[i][0] + nx * radii[i], path[i][1] + ny * radii[i],
                        path[i][2] + nz * radii[i] * squash};
                normals[i][j] = normalize(nx, ny, nz / Math.max(0.1f, squash));
            }
        }
        for (int i = 0; i + 1 < path.length; i++) {
            int color = colors[i % colors.length];
            for (int j = 0; j < sides; j++) {
                int k = (j + 1) % sides;
                vertex(rings[i][j], normals[i][j], color);
                vertex(rings[i][k], normals[i][k], color);
                vertex(rings[i + 1][k], normals[i + 1][k], color);
                vertex(rings[i + 1][j], normals[i + 1][j], color);
            }
        }
    }

    /** Кольцо в горизонтальной плоскости. */
    public void torus(int color, float cx, float cy, float cz, float radius, float thickness) {
        int n = Math.max(8, parts(radius < 2 ? 12 : 22));
        float[][] path = new float[n + 2][];
        float[] radii = new float[n + 2];
        for (int i = 0; i < n + 2; i++) {
            double a = Math.PI * 2 * i / n;
            path[i] = new float[]{cx + (float) Math.cos(a) * radius, cy, cz + (float) Math.sin(a) * radius};
            radii[i] = thickness;
        }
        tube(path, radii, 1f, color);
    }

    /** Тело вращения вокруг вертикали. profile: пары {радиус, y}, colors: цвет каждого пояса. */
    public void lathe(float cx, float cz, float[][] profile, int... colors) {
        int sides = Math.max(8, parts(20));
        for (int i = 0; i + 1 < profile.length; i++) {
            float r0 = profile[i][0], y0 = profile[i][1], r1 = profile[i + 1][0], y1 = profile[i + 1][1];
            float[] slope = normalize(Math.abs(y1 - y0), r1 - r0, 0);
            if (y1 > y0) slope[1] = -slope[1];
            int color = colors[i % colors.length];
            for (int j = 0; j < sides; j++) {
                double a = Math.PI * 2 * j / sides, b = Math.PI * 2 * (j + 1) / sides;
                float ca = (float) Math.cos(a), sa = (float) Math.sin(a), cb = (float) Math.cos(b), sb = (float) Math.sin(b);
                vertex(cx + ca * r0, y0, cz + sa * r0, ca * slope[0], slope[1], sa * slope[0], color);
                vertex(cx + cb * r0, y0, cz + sb * r0, cb * slope[0], slope[1], sb * slope[0], color);
                vertex(cx + cb * r1, y1, cz + sb * r1, cb * slope[0], slope[1], sb * slope[0], color);
                vertex(cx + ca * r1, y1, cz + sa * r1, ca * slope[0], slope[1], sa * slope[0], color);
            }
        }
    }

    public static int shade(int rgb, float factor) {
        int r = Math.min(255, (int) (((rgb >> 16) & 255) * factor));
        int g = Math.min(255, (int) (((rgb >> 8) & 255) * factor));
        int b = Math.min(255, (int) ((rgb & 255) * factor));
        return (r << 16) | (g << 8) | b;
    }

    public static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }
}
