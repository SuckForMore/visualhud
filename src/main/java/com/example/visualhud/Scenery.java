package com.example.visualhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Падающие частицы, круги от прыжка, следы, трейсеры и шляпы. */
public final class Scenery {
    public static final String[] SKY = {"Квадратики", "Сердца", "Криты", "Сферы", "Снежинки"};
    public static final String[] CIRCLES = {"Кольцо", "Двойное", "Диск", "Звезда", "Волны"};
    public static final String[] TRAILS = {"Линия", "Лента", "Точки", "Следы"};
    public static final String[] HATS = {"Нет", "Китайская", "Корона", "Нимб", "Цилиндр", "Рога", "Колпак"};

    private static final class Drop {
        Vec3d pos;
        Vec3d velocity;
        int age, life;
        double phase;
    }

    private record Mark(Vec3d pos, long tick, float yaw) {}

    private static final Random RANDOM = new Random();
    private static final List<Drop> DROPS = new ArrayList<>();
    private static final List<Mark> JUMPS = new ArrayList<>();
    private static final List<Mark> STEPS = new ArrayList<>();
    private static final List<Mark> TRAIL = new ArrayList<>();
    private static final Map<Integer, List<Mark>> SHOTS = new HashMap<>();
    private static long now;
    private static double spawn;
    private static boolean wasOnGround = true, leftFoot;
    private static Vec3d lastStep = Vec3d.ZERO;

    private Scenery() {}

    public static void clear() {
        DROPS.clear();
        JUMPS.clear();
        STEPS.clear();
        TRAIL.clear();
        SHOTS.clear();
    }

    public static void tick(MinecraftClient client) {
        Config c = Config.INSTANCE;
        PlayerEntity p = client.player;
        now++;
        Vec3d pos = new Vec3d(p.getX(), p.getY(), p.getZ());

        // прыжок: оторвались от земли и летим вверх
        if (c.jumpCircle && wasOnGround && !p.isOnGround() && p.getVelocity().y > 0.1) {
            JUMPS.add(new Mark(pos.add(0, 0.05, 0), now, p.getYaw()));
        }
        wasOnGround = p.isOnGround();
        JUMPS.removeIf(m -> now - m.tick > 24);

        if (c.trail) {
            int style = Math.floorMod(c.trailStyle, TRAILS.length);
            if (style == 3) {
                if (p.isOnGround() && pos.squaredDistanceTo(lastStep) > 0.55) {
                    // носок смотрит туда, куда идём, а не куда смотрим
                    Vec3d move = pos.subtract(lastStep);
                    float heading = move.lengthSquared() < 4
                            ? (float) Math.toDegrees(Math.atan2(-move.x, move.z)) : p.getYaw();
                    double yaw = Math.toRadians(heading);
                    double side = leftFoot ? 0.18 : -0.18;
                    STEPS.add(new Mark(pos.add(Math.cos(yaw) * side, 0.02, Math.sin(yaw) * side), now, heading));
                    leftFoot = !leftFoot;
                    lastStep = pos;
                }
            } else if (TRAIL.isEmpty() || TRAIL.get(TRAIL.size() - 1).pos.squaredDistanceTo(pos) > 0.01) {
                TRAIL.add(new Mark(pos, now, p.getYaw()));
            }
        }
        long life = (long) (c.trailSeconds * 20);
        TRAIL.removeIf(m -> !c.trail || now - m.tick > life);
        STEPS.removeIf(m -> !c.trail || now - m.tick > life * 2);

        if (c.tracers) {
            for (var e : client.world.getEntities()) {
                if (!(e instanceof PersistentProjectileEntity || e instanceof EnderPearlEntity)) continue;
                Vec3d at = new Vec3d(e.getX(), e.getY(), e.getZ());
                List<Mark> path = SHOTS.computeIfAbsent(e.getId(), k -> new ArrayList<>());
                if (path.isEmpty() || path.get(path.size() - 1).pos.squaredDistanceTo(at) > 0.04) {
                    path.add(new Mark(at, now, 0));
                }
            }
        }
        SHOTS.values().forEach(path -> path.removeIf(m -> !c.tracers || now - m.tick > 40));
        SHOTS.values().removeIf(List::isEmpty);

        sky(client, c);
    }

    private static void sky(MinecraftClient client, Config c) {
        for (Iterator<Drop> it = DROPS.iterator(); it.hasNext(); ) {
            Drop d = it.next();
            d.pos = d.pos.add(d.velocity);
            if (++d.age >= d.life || !c.skyParticles) it.remove();
        }
        if (!c.skyParticles) return;
        spawn += c.skyRate / 20.0;
        while (spawn >= 1) {
            spawn--;
            if (DROPS.size() >= 700) continue;
            Drop d = new Drop();
            double radius = c.skyRadius;
            d.pos = new Vec3d(client.player.getX() + (RANDOM.nextDouble() * 2 - 1) * radius,
                    client.player.getY() + 2 + RANDOM.nextDouble() * 7,
                    client.player.getZ() + (RANDOM.nextDouble() * 2 - 1) * radius);
            d.velocity = new Vec3d((RANDOM.nextDouble() - 0.5) * 0.02, -c.skySpeed * (0.7 + RANDOM.nextDouble() * 0.6) / 20,
                    (RANDOM.nextDouble() - 0.5) * 0.02);
            d.life = Math.max(10, (int) (c.skySeconds * 20));
            d.phase = RANDOM.nextDouble() * 6.28;
            DROPS.add(d);
        }
    }

    private static int argb(int rgb, double alpha) {
        return ((int) (Math.max(0, Math.min(1, alpha)) * 255) << 24) | (rgb & 0xFFFFFF);
    }

    private static void quad(Vec3d a, Vec3d b, Vec3d c, Vec3d d, int color) {
        DrawStyle style = DrawStyle.filled(color);
        GizmoDrawing.quad(a, b, c, d, style);
        GizmoDrawing.quad(d, c, b, a, style);
    }

    private static Vec3d polar(Vec3d center, double r, double a, double dy) {
        return center.add(Math.cos(a) * r, dy, Math.sin(a) * r);
    }

    private static void ring(Vec3d center, double r, int color, float width, int sides, double spin) {
        for (int i = 0; i < sides; i++) {
            GizmoDrawing.line(polar(center, r, spin + i * Math.PI * 2 / sides, 0),
                    polar(center, r, spin + (i + 1) * Math.PI * 2 / sides, 0), color, width);
        }
    }

    public static void draw(MinecraftClient client, float progress) {
        Config c = Config.INSTANCE;
        drawSky(client, c, progress);

        for (Mark jump : JUMPS) {
            double t = Math.min(1, (now - jump.tick + progress) / 20.0);
            double r = 0.3 + 1.2 * (1 - (1 - t) * (1 - t));
            int color = argb(c.jumpColor, 1 - t);
            switch (Math.floorMod(c.jumpStyle, CIRCLES.length)) {
                case 1 -> {
                    ring(jump.pos, r, color, 4, 40, 0);
                    ring(jump.pos, r * 0.65, color, 2, 40, 0);
                }
                case 2 -> {
                    for (int i = 0; i < 32; i++) {
                        double a = i * Math.PI / 16, b = (i + 1) * Math.PI / 16;
                        quad(polar(jump.pos, r * 0.55, a, 0), polar(jump.pos, r, a, 0),
                                polar(jump.pos, r, b, 0), polar(jump.pos, r * 0.55, b, 0), argb(c.jumpColor, (1 - t) * 0.6));
                    }
                    ring(jump.pos, r, color, 3, 32, 0);
                }
                case 3 -> {
                    for (int i = 0; i < 10; i++) {
                        double a = t * 2 + i * Math.PI / 5, b = t * 2 + (i + 1) * Math.PI / 5;
                        GizmoDrawing.line(polar(jump.pos, i % 2 == 0 ? r : r * 0.45, a, 0),
                                polar(jump.pos, i % 2 == 0 ? r * 0.45 : r, b, 0), color, 4);
                    }
                }
                case 4 -> {
                    for (int i = 0; i < 3; i++) {
                        ring(jump.pos.add(0, i * 0.12 * (1 - t), 0), r * (1 - i * 0.22), color, 3, 40, 0);
                    }
                }
                default -> ring(jump.pos, r, color, 4, 40, 0);
            }
        }

        drawTrail(client, c, progress);

        for (List<Mark> path : SHOTS.values()) {
            for (int i = 1; i < path.size(); i++) {
                double age = now - path.get(i).tick + progress;
                GizmoDrawing.line(path.get(i - 1).pos, path.get(i).pos, argb(c.tracerColor, 1 - age / 40), 3);
            }
        }

        if (Math.floorMod(c.hat, HATS.length) != 0) {
            for (PlayerEntity player : client.world.getPlayers()) {
                boolean self = player == client.player;
                if (self && client.options.getPerspective().isFirstPerson()) continue;
                if (!self && !c.hatOthers) continue;
                if (!player.isInvisible()) hat(player, progress, c);
            }
        }
    }

    private static void drawSky(MinecraftClient client, Config c, float progress) {
        if (DROPS.isEmpty()) return;
        var camera = client.gameRenderer.getCamera().getCameraPos();
        int style = Math.floorMod(c.skyShape, SKY.length);
        double size = 0.09 * c.skySize;
        for (Drop d : DROPS) {
            Vec3d pos = d.pos.add(d.velocity.multiply(progress));
            Vec3d look = pos.subtract(camera);
            if (look.lengthSquared() < 1) continue;
            Vec3d forward = look.normalize();
            Vec3d right = new Vec3d(-forward.z, 0, forward.x).normalize();
            Vec3d up = right.crossProduct(forward);
            double age = d.age + progress;
            double alpha = Math.min(1, Math.min(age / 6, (d.life - age) / 10));
            int color = argb(c.skyColor, alpha);
            Vec3d x = right.multiply(size), y = up.multiply(size);
            switch (style) {
                case 1 -> { // сердце из двух ромбов и треугольника
                    for (int s = -1; s <= 1; s += 2) {
                        Vec3d m = pos.add(x.multiply(s * 0.55)).add(y.multiply(0.3));
                        quad(m.add(y.multiply(0.65)), m.add(x.multiply(0.65)), m.subtract(y.multiply(0.65)),
                                m.subtract(x.multiply(0.65)), color);
                    }
                    Vec3d top = pos.add(y.multiply(0.3));
                    quad(top.subtract(x.multiply(1.15)), top.add(x.multiply(1.15)), pos.subtract(y), pos.subtract(y), color);
                }
                case 2 -> {
                    GizmoDrawing.line(pos.subtract(x).subtract(y), pos.add(x).add(y), color, 4);
                    GizmoDrawing.line(pos.subtract(x).add(y), pos.add(x).subtract(y), color, 4);
                }
                case 3 -> {
                    for (int i = 0; i < 12; i++) {
                        double a = i * Math.PI / 6, b = (i + 1) * Math.PI / 6;
                        quad(pos, pos.add(x.multiply(Math.cos(a))).add(y.multiply(Math.sin(a))),
                                pos.add(x.multiply(Math.cos(b))).add(y.multiply(Math.sin(b))), pos, color);
                    }
                }
                case 4 -> {
                    for (int i = 0; i < 3; i++) {
                        double a = d.phase + i * Math.PI / 3;
                        Vec3d arm = x.multiply(Math.cos(a)).add(y.multiply(Math.sin(a)));
                        GizmoDrawing.line(pos.subtract(arm), pos.add(arm), color, 2);
                    }
                }
                default -> {
                    double a = d.phase + age * 0.08;
                    Vec3d u = x.multiply(Math.cos(a)).add(y.multiply(Math.sin(a)));
                    Vec3d v = y.multiply(Math.cos(a)).subtract(x.multiply(Math.sin(a)));
                    quad(pos.add(u), pos.add(v), pos.subtract(u), pos.subtract(v), color);
                }
            }
        }
    }

    private static void drawTrail(MinecraftClient client, Config c, float progress) {
        double life = c.trailSeconds * 20;
        int style = Math.floorMod(c.trailStyle, TRAILS.length);
        if (style == 3) {
            for (Mark step : STEPS) {
                double alpha = 1 - (now - step.tick) / (life * 2);
                double yaw = Math.toRadians(step.yaw);
                Vec3d f = new Vec3d(-Math.sin(yaw), 0, Math.cos(yaw));
                Vec3d r = new Vec3d(f.z, 0, -f.x);
                foot(step.pos, f, r, 0.04, 0.17, 0.08, argb(c.trailColor, alpha));
                foot(step.pos, f, r, -0.14, -0.05, 0.065, argb(c.trailColor, alpha));
            }
            return;
        }
        for (int i = 1; i < TRAIL.size(); i++) {
            Vec3d a = TRAIL.get(i - 1).pos, b = TRAIL.get(i).pos;
            if (a.squaredDistanceTo(b) > 16) continue; // телепорт
            double alpha = 1 - (now - TRAIL.get(i).tick + progress) / life;
            int color = argb(c.trailColor, alpha);
            // последний отрезок дальше, чем игрок на этом кадре: пропускаем
            if (i == TRAIL.size() - 1) continue;
            if (style == 0) {
                GizmoDrawing.line(a.add(0, 0.15, 0), b.add(0, 0.15, 0), color, 5);
            } else if (style == 1) {
                quad(a.add(0, 0.1, 0), a.add(0, 1.2, 0), b.add(0, 1.2, 0), b.add(0, 0.1, 0), argb(c.trailColor, alpha * 0.45));
            } else if (i % 2 == 0) {
                double wobble = Math.sin(TRAIL.get(i).tick * 1.7);
                GizmoDrawing.point(b.add(wobble * 0.2, 0.4 + wobble * 0.3, Math.cos(TRAIL.get(i).tick) * 0.2), color, 9);
            }
        }
    }

    private static void foot(Vec3d pos, Vec3d f, Vec3d r, double from, double to, double half, int color) {
        quad(pos.add(f.multiply(from)).add(r.multiply(half)), pos.add(f.multiply(to)).add(r.multiply(half)),
                pos.add(f.multiply(to)).subtract(r.multiply(half)), pos.add(f.multiply(from)).subtract(r.multiply(half)), color);
    }

    private static void hat(LivingEntity e, float progress, Config c) {
        Vec3d top = e.getLerpedPos(progress).add(0, e.getStandingEyeHeight() + 0.27, 0);
        int solid = argb(c.hatColor, 1), soft = argb(c.hatColor, 0.75);
        int n = 24;
        double step = Math.PI * 2 / n;
        switch (Math.floorMod(c.hat, HATS.length)) {
            case 1 -> {
                Vec3d tip = top.add(0, 0.3, 0);
                for (int i = 0; i < n; i++) {
                    Vec3d a = polar(top, 0.55, i * step, -0.02), b = polar(top, 0.55, (i + 1) * step, -0.02);
                    quad(a, b, tip, tip, argb(c.hatColor, i % 2 == 0 ? 0.75 : 0.6));
                    GizmoDrawing.line(a, b, solid, 3);
                }
            }
            case 2 -> {
                for (int i = 0; i < n; i++) {
                    Vec3d a = polar(top, 0.29, i * step, 0), b = polar(top, 0.29, (i + 1) * step, 0);
                    quad(a, b, b.add(0, 0.1, 0), a.add(0, 0.1, 0), solid);
                    if (i % 4 == 0) {
                        Vec3d d = polar(top, 0.29, (i + 2) * step, 0.24);
                        quad(a.add(0, 0.1, 0), polar(top, 0.29, (i + 4) * step, 0.1), d, d, solid);
                    }
                }
            }
            case 3 -> {
                Vec3d halo = top.add(0, 0.28 + Math.sin((now + progress) * 0.12) * 0.03, 0);
                ring(halo, 0.3, argb(c.hatColor, 0.35), 12, 32, 0);
                ring(halo, 0.3, solid, 5, 32, 0);
            }
            case 4 -> {
                for (int i = 0; i < n; i++) {
                    Vec3d a = polar(top, 0.25, i * step, 0.02), b = polar(top, 0.25, (i + 1) * step, 0.02);
                    quad(a, b, b.add(0, 0.42, 0), a.add(0, 0.42, 0), 0xFF18181C);
                    quad(a.add(0, 0.05, 0), b.add(0, 0.05, 0), b.add(0, 0.13, 0), a.add(0, 0.13, 0), solid);
                    quad(top.add(0, 0.44, 0), a.add(0, 0.42, 0), b.add(0, 0.42, 0), top.add(0, 0.44, 0), 0xFF222228);
                    quad(a, polar(top, 0.42, i * step, 0.02), polar(top, 0.42, (i + 1) * step, 0.02), b, 0xFF18181C);
                }
            }
            case 5 -> {
                double yaw = Math.toRadians(e.getHeadYaw());
                Vec3d right = new Vec3d(Math.cos(yaw), 0, Math.sin(yaw));
                for (int s = -1; s <= 1; s += 2) {
                    Vec3d base = top.add(right.multiply(s * 0.18));
                    Vec3d mid = base.add(right.multiply(s * 0.16)).add(0, 0.14, 0);
                    Vec3d tip = mid.add(right.multiply(s * 0.02)).add(0, 0.2, 0);
                    GizmoDrawing.line(base, mid, solid, 12);
                    GizmoDrawing.line(mid, tip, solid, 6);
                }
            }
            default -> {
                Vec3d tip = top.add(0.12, 0.55, 0);
                for (int i = 0; i < n; i++) {
                    Vec3d a = polar(top, 0.29, i * step, 0), b = polar(top, 0.29, (i + 1) * step, 0);
                    quad(a, b, tip, tip, soft);
                    quad(a.add(0, -0.04, 0), b.add(0, -0.04, 0), b.add(0, 0.07, 0), a.add(0, 0.07, 0), 0xFFF4F4F4);
                }
                GizmoDrawing.point(tip, 0xFFF4F4F4, 14);
            }
        }
    }
}
