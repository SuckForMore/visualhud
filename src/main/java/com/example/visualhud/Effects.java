package com.example.visualhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

/** Свои эффекты из линий и граней. Всё рисуется с проверкой глубины: сквозь стены не видно. */
public final class Effects {
    public static final String[] STYLES = {"Неон-кольца", "Ленты", "Кристаллы", "Молнии", "Ударная волна",
            "Звёздный купол", "Сердца (MC)", "Криты (MC)", "Души (MC)"};
    public static final String[] BOXES = {"Контур", "Заливка", "Уголки", "Крутящийся квадрат", "Лучи", "Чамсы", "Череп", "Техно-квадрат"};
    public static final int FIRST_VANILLA = 6;

    private Effects() {}

    private static int argb(int rgb, float alpha) {
        return ((int) (Math.max(0, Math.min(1, alpha)) * 255) << 24) | (rgb & 0xFFFFFF);
    }

    private static void line(Vec3d a, Vec3d b, int color, float width) {
        GizmoDrawing.line(a, b, color, width);
    }

    private static void quad(Vec3d a, Vec3d b, Vec3d c, Vec3d d, int color) {
        DrawStyle style = DrawStyle.filled(color);
        GizmoDrawing.quad(a, b, c, d, style);
        GizmoDrawing.quad(d, c, b, a, style); // видно с обеих сторон
    }

    private static Vec3d polar(Vec3d center, double radius, double angle, double dy) {
        return center.add(Math.cos(angle) * radius, dy, Math.sin(angle) * radius);
    }

    private static void ring(Vec3d center, double radius, int color, float width, double from, double sweep) {
        int n = 32;
        for (int i = 0; i < n; i++) {
            line(polar(center, radius, from + sweep * i / n, 0),
                    polar(center, radius, from + sweep * (i + 1) / n, 0), color, width);
        }
    }

    /** Кадровая отрисовка. age и life в тиках (дробные). */
    public static void draw(LivingEntity e, float tickProgress, float age, float life) {
        Config c = Config.INSTANCE;
        int style = Math.floorMod(c.auraStyle, STYLES.length);
        if (style >= FIRST_VANILLA) return;

        Vec3d base = e.getLerpedPos(tickProgress);
        double h = e.getHeight();
        double size = c.auraSize * Math.max(0.6, e.getWidth() / 0.6);
        double t = age * c.auraSpeed;
        float fade = Math.min(1f, Math.min(age / 3f, (life - age) / 6f));
        int c1 = argb(c.auraColor1, fade), c2 = argb(c.auraColor2, fade);
        float w = c.lineWidth;

        switch (style) {
            case 0 -> { // три наклоняющихся кольца со свечением
                for (int i = 0; i < 3; i++) {
                    double y = h * (0.5 + 0.45 * Math.sin(t * 0.18 + i * 2.1));
                    Vec3d center = base.add(0, y, 0);
                    int col = i % 2 == 0 ? c.auraColor1 : c.auraColor2;
                    ring(center, 0.75 * size, argb(col, fade * 0.25f), w * 3, 0, Math.PI * 2);
                    ring(center, 0.75 * size, argb(col, fade), w, 0, Math.PI * 2);
                }
            }
            case 1 -> { // две ленты-спирали с затухающим хвостом
                for (int strand = 0; strand < 2; strand++) {
                    int col = strand == 0 ? c.auraColor1 : c.auraColor2;
                    Vec3d prevLow = null, prevHigh = null;
                    for (int i = 0; i <= 24; i++) {
                        double a = t * 0.3 + strand * Math.PI - i * 0.17;
                        double y = h * (0.5 + 0.45 * Math.sin(t * 0.12 - i * 0.07 + strand));
                        Vec3d low = polar(base, 0.75 * size, a, y - 0.07);
                        Vec3d high = polar(base, 0.75 * size, a, y + 0.07);
                        if (prevLow != null) quad(prevLow, low, high, prevHigh, argb(col, fade * (1 - i / 25f)));
                        prevLow = low;
                        prevHigh = high;
                    }
                }
            }
            case 2 -> { // кристаллы на орбите
                for (int i = 0; i < 6; i++) {
                    double a = t * 0.15 + i * Math.PI / 3;
                    Vec3d m = polar(base, 0.95 * size, a, h * 0.55 + Math.sin(t * 0.2 + i) * 0.35);
                    crystal(m, 0.11 * size, 0.22 * size, i % 2 == 0 ? c.auraColor1 : c.auraColor2, fade, w * 0.6f);
                }
            }
            case 3 -> { // молнии
                int frame = (int) (t / 2);
                for (int bolt = 0; bolt < 5; bolt++) {
                    double a = bolt * Math.PI * 2 / 5 + frame * 0.9;
                    Vec3d prev = polar(base, 0.5 * size, a, h * 1.15);
                    for (int s = 1; s <= 6; s++) {
                        double jitter = Math.sin(frame * 13.1 + bolt * 7.7 + s * 3.3);
                        Vec3d next = polar(base, (0.6 + jitter * 0.3) * size, a + jitter * 0.4, h * 1.15 * (1 - s / 6.0));
                        line(prev, next, argb(c.auraColor1, fade * 0.3f), w * 3);
                        line(prev, next, c2, w);
                        prev = next;
                    }
                }
            }
            case 4 -> { // расходящиеся круги по земле
                for (int i = 0; i < 3; i++) {
                    double p = (t / 16.0 + i / 3.0) % 1.0;
                    Vec3d center = base.add(0, 0.04 + i * 0.005, 0);
                    ring(center, 0.3 + p * 2.0 * size, argb(c.auraColor1, fade * (float) (1 - p)), w * 2, 0, Math.PI * 2);
                    ring(center, 0.2 + p * 1.7 * size, argb(c.auraColor2, fade * (float) (1 - p)), w, 0, Math.PI * 2);
                }
            }
            default -> { // купол из звёздочек
                Vec3d mid = base.add(0, h / 2, 0);
                for (int i = 0; i < 28; i++) {
                    double v = 1 - 2 * (i + 0.5) / 28;
                    double r = Math.sqrt(1 - v * v);
                    double a = i * 2.39996 + t * 0.08;
                    Vec3d s = mid.add(Math.cos(a) * r * 1.25 * size, v * h * 0.65, Math.sin(a) * r * 1.25 * size);
                    double len = 0.05 + 0.04 * Math.sin(t * 0.4 + i);
                    int col = i % 2 == 0 ? c1 : c2;
                    line(s.add(-len, 0, 0), s.add(len, 0, 0), col, w);
                    line(s.add(0, -len, 0), s.add(0, len, 0), col, w);
                    line(s.add(0, 0, -len), s.add(0, 0, len), col, w);
                }
            }
        }
        if (style != 4) ring(base.add(0, 0.03, 0), 0.9 * size, c1, w, t * 0.1, Math.PI * 1.5);
    }

    private static void crystal(Vec3d m, double r, double h, int color, float fade, float width) {
        Vec3d top = m.add(0, h, 0), bottom = m.add(0, -h, 0);
        Vec3d[] mid = {m.add(r, 0, 0), m.add(0, 0, r), m.add(-r, 0, 0), m.add(0, 0, -r)};
        for (int i = 0; i < 4; i++) {
            Vec3d a = mid[i], b = mid[(i + 1) % 4];
            quad(a, b, top, top, argb(color, fade * 0.45f));
            quad(a, b, bottom, bottom, argb(color, fade * 0.3f));
            line(a, top, argb(color, fade), width);
            line(a, bottom, argb(color, fade), width);
            line(a, b, argb(color, fade), width);
        }
    }

    /** Эффекты из частиц самой игры, вызываются раз в тик. */
    public static void vanillaTick(MinecraftClient client, LivingEntity e, int age) {
        int style = Math.floorMod(Config.INSTANCE.auraStyle, STYLES.length);
        if (style < FIRST_VANILLA || age % 3 != 0) return;
        ParticleEffect effect = style == 6 ? ParticleTypes.HEART
                : style == 7 ? ParticleTypes.CRIT : ParticleTypes.SOUL_FIRE_FLAME;
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2 + age * 0.3;
            Particle p = client.particleManager.addParticle(effect, e.getX() + Math.cos(a) * 0.7,
                    e.getY() + e.getHeight() * 0.6, e.getZ() + Math.sin(a) * 0.7, 0, 0, 0);
            if (p != null) p.setMaxAge(8);
        }
    }

    // '#' = выбранный цвет, '+' = он же потемнее, 'o' = чёрный
    private static final String[] SKULL = {
            "....oooooooo....",
            "..oo########oo..",
            ".o############o.",
            "o######oo######o",
            "o#############+o",
            "o#oooo####oooo#o",
            "o#ooooo##ooooo#o",
            "o#ooooo##ooooo#o",
            "o##ooo####ooo##o",
            "o++####oo####++o",
            ".o+###oooo###+o.",
            "..oo########oo..",
            "...o#o#oo#o#o...",
            "...o#o#oo#o#o...",
            "...o++++++++o...",
            "....oooooooo....",
    };
    private static final String[] SQUARE = square();

    private static String[] square() {
        int n = 25, m = n / 2;
        String[] rows = new String[n];
        for (int y = 0; y < n; y++) {
            StringBuilder row = new StringBuilder();
            for (int x = 0; x < n; x++) {
                int ex = Math.min(x, n - 1 - x), ey = Math.min(y, n - 1 - y);
                int diamond = Math.abs(x - m) + Math.abs(y - m);
                char px = '.';
                if (Math.min(ex, ey) < 2 && Math.max(ex, ey) < 8) px = '#';          // толстые уголки
                else if (Math.min(ex, ey) == 3 && Math.max(ex, ey) >= 3 && Math.max(ex, ey) < 7) px = '+';
                else if ((x == m && ey < 5) || (y == m && ex < 5)) px = '#';          // засечки
                else if (diamond == 6 && Math.abs(x - m) > 0 && Math.abs(y - m) > 0) px = '+';
                else if (diamond <= 1) px = '#';
                row.append(px);
            }
            rows[y] = row.toString();
        }
        return rows;
    }

    /** Неподвижный пиксельный значок перед врагом, всегда лицом к камере. */
    private static void sprite(LivingEntity e, Vec3d pos, String[] art, int color, float fade) {
        Vec3d cam = MinecraftClient.getInstance().gameRenderer.getCamera().getCameraPos();
        Vec3d mid = pos.add(0, e.getHeight() * 0.6, 0);
        Vec3d forward = mid.subtract(cam).normalize();
        Vec3d right = new Vec3d(-forward.z, 0, forward.x).normalize();
        Vec3d up = right.crossProduct(forward);
        int rows = art.length;
        double pixel = 0.9 * Config.INSTANCE.markerSize / rows;
        Vec3d origin = mid.subtract(forward.multiply(e.getWidth()));
        int dark = color & 0xFF000000;
        int shade = (color & 0xFF000000) | ((color >> 1) & 0x7F7F7F);
        for (int y = 0; y < rows; y++) {
            String row = art[y];
            double top = (rows / 2.0 - y) * pixel;
            for (int x = 0; x < row.length(); ) {
                char c = row.charAt(x);
                int end = x + 1;
                while (end < row.length() && row.charAt(end) == c) end++;
                if (c != '.') {
                    Vec3d a = origin.add(right.multiply((x - rows / 2.0) * pixel)).add(up.multiply(top));
                    Vec3d b = origin.add(right.multiply((end - rows / 2.0) * pixel)).add(up.multiply(top));
                    Vec3d down = up.multiply(-pixel);
                    GizmoDrawing.quad(a, a.add(down), b.add(down), b,
                            DrawStyle.filled(c == '#' ? color : c == '+' ? shade : dark));
                }
                x = end;
            }
        }
    }

    public static void box(LivingEntity e, float tickProgress, float age, float life) {
        Config c = Config.INSTANCE;
        int style = Math.floorMod(c.boxStyle, BOXES.length);
        float fade = Math.min(1f, (life - age) / 5f);
        int solid = argb(c.boxColor, fade), soft = argb(c.boxColor, fade * 0.35f);
        float w = c.lineWidth;
        Vec3d pos = e.getLerpedPos(tickProgress);
        Box b = e.getBoundingBox().offset(pos.subtract(e.getX(), e.getY(), e.getZ())).expand(0.05);

        switch (style) {
            case 0 -> GizmoDrawing.box(b, DrawStyle.stroked(solid, w));
            case 1 -> {
                GizmoDrawing.box(b, DrawStyle.filled(soft));
                GizmoDrawing.box(b, DrawStyle.stroked(solid, w));
            }
            case 2 -> {
                double lx = (b.maxX - b.minX) * 0.3, ly = (b.maxY - b.minY) * 0.18, lz = (b.maxZ - b.minZ) * 0.3;
                for (double x : new double[]{b.minX, b.maxX})
                    for (double y : new double[]{b.minY, b.maxY})
                        for (double z : new double[]{b.minZ, b.maxZ}) {
                            Vec3d p = new Vec3d(x, y, z);
                            line(p, p.add(x == b.minX ? lx : -lx, 0, 0), solid, w * 1.5f);
                            line(p, p.add(0, y == b.minY ? ly : -ly, 0), solid, w * 1.5f);
                            line(p, p.add(0, 0, z == b.minZ ? lz : -lz), solid, w * 1.5f);
                        }
            }
            case 3 -> { // квадрат, повёрнутый к камере
                Vec3d cam = MinecraftClient.getInstance().gameRenderer.getCamera().getCameraPos();
                Vec3d mid = pos.add(0, e.getHeight() / 2, 0);
                Vec3d look = mid.subtract(cam);
                Vec3d side = new Vec3d(-look.z, 0, look.x).normalize();
                double spin = age * 0.12;
                double half = 0.45 * e.getHeight() / 1.8;
                Vec3d up = new Vec3d(0, 1, 0);
                Vec3d u = side.multiply(Math.cos(spin)).add(up.multiply(Math.sin(spin))).multiply(half);
                Vec3d v = up.multiply(Math.cos(spin)).subtract(side.multiply(Math.sin(spin))).multiply(half);
                Vec3d front = mid.subtract(look.normalize().multiply(e.getWidth() * 0.9));
                Vec3d p1 = front.add(u).add(v), p2 = front.subtract(u).add(v);
                Vec3d p3 = front.subtract(u).subtract(v), p4 = front.add(u).subtract(v);
                line(p1, p2, solid, w * 1.5f);
                line(p2, p3, solid, w * 1.5f);
                line(p3, p4, solid, w * 1.5f);
                line(p4, p1, solid, w * 1.5f);
            }
            case 4 -> { // лучи вверх вокруг врага
                for (int i = 0; i < 10; i++) {
                    double a = i * Math.PI / 5 + age * 0.08;
                    Vec3d low = polar(pos, 0.65, a, 0);
                    Vec3d high = polar(pos, 0.65, a, e.getHeight() * (0.8 + 0.4 * Math.sin(age * 0.4 + i)));
                    line(low, high, soft, w * 4);
                    line(low, high, solid, w);
                }
            }
            case 6 -> sprite(e, pos, SKULL, solid, fade);
            case 7 -> sprite(e, pos, SQUARE, solid, fade);
            default -> { } // чамсы красят саму модель, см. LivingEntityRendererMixin
        }
    }
}
