package com.example.visualhud;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/** Стиль меню: цвета, форма углов и картинка. accent = -1 означает цвет темы из настроек. */
public record Theme(String name, int bg, int color, int radius, boolean cut, String picture) {
    public record Art(Identifier id, int width, int height) {}

    private static final Theme[] ALL = {
            new Theme("Неон", 0xF20E0E16, -1, 5, false, null),
            new Theme("Сакура", 0xF22C1824, 0xFF7AB8, 11, false, "sakura"),
            new Theme("Самурай", 0xF2160A0D, 0xF0344A, 11, true, "samurai"),
            new Theme("Неко", 0xF20C1A2C, 0x55D4FF, 16, false, "neko"),
            new Theme("Моя картинка", 0xF2121218, -1, 7, false, "custom"),
            new Theme("Терминал", 0xF2050A05, 0x40FF60, 0, false, null),
    };
    private static Art custom;
    private static boolean customTried;

    public static String[] names() {
        String[] names = new String[ALL.length];
        for (int i = 0; i < ALL.length; i++) names[i] = ALL[i].name;
        return names;
    }

    public static Theme get(int index) {
        return ALL[Math.floorMod(index, ALL.length)];
    }

    public static Path customFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("ijdwth_menu.png");
    }

    public static void reload() {
        customTried = false;
        custom = null;
    }

    public int accent() {
        return 0xFF000000 | (color < 0 ? Config.INSTANCE.accent : color);
    }

    public Art art(MinecraftClient client) {
        if (picture == null) return null;
        if (!picture.equals("custom")) {
            return new Art(Identifier.of("visualhud", "textures/menu/" + picture + ".png"), 200, 300);
        }
        if (!customTried) {
            customTried = true;
            if (Files.exists(customFile())) {
                try (InputStream in = Files.newInputStream(customFile())) {
                    NativeImage image = NativeImage.read(in);
                    Identifier id = Identifier.of("visualhud", "custom_menu");
                    client.getTextureManager().registerTexture(id,
                            new NativeImageBackedTexture(() -> "ijdwth menu picture", image));
                    custom = new Art(id, image.getWidth(), image.getHeight());
                } catch (Exception e) {
                    System.err.println("[Ijdwth] не удалось открыть картинку меню: " + e);
                }
            }
        }
        return custom;
    }

    private int inset(int row, int h, int r) {
        int d = Math.min(row, h - 1 - row);
        if (d >= r) return 0;
        if (cut) return r - d;
        double y = r - d - 0.5;
        return (int) Math.round(r - Math.sqrt(Math.max(0, r * r - y * y)));
    }

    /** Заливка с формой углов этого стиля; scale уменьшает радиус для мелких кнопок. */
    public void shape(DrawContext ctx, int x, int y, int w, int h, int argb, float scale) {
        int r = Math.min(Math.round(radius * scale), Math.min(w, h) / 2);
        for (int row = 0; row < r; row++) {
            int i = inset(row, h, r);
            ctx.fill(x + i, y + row, x + w - i, y + row + 1, argb);
            ctx.fill(x + i, y + h - 1 - row, x + w - i, y + h - row, argb);
        }
        ctx.fill(x, y + r, x + w, y + h - r, argb);
    }

    /** Окно с рамкой. */
    public void panel(DrawContext ctx, int x, int y, int w, int h) {
        shape(ctx, x, y, w, h, accent(), 1f);
        shape(ctx, x + 1, y + 1, w - 2, h - 2, bg | 0xFF000000, 1f);
    }
}
