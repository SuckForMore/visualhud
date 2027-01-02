package com.example.visualhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/** Обложка и прогресс трека: общие для плашки на экране и плеера в меню паузы. */
public final class MusicView {
    private static final Identifier COVER = Identifier.of("visualhud", "cover");
    private static String loaded = "";
    private static boolean ready;

    private MusicView() {}

    public static void cover(DrawContext ctx, NowPlaying.Track track, int x, int y, int size) {
        String path = track == null ? "" : track.cover();
        if (!path.equals(loaded)) {
            loaded = path;
            ready = false;
            if (!path.isEmpty()) {
                try (InputStream in = Files.newInputStream(Path.of(path))) {
                    MinecraftClient.getInstance().getTextureManager().registerTexture(COVER,
                            new NativeImageBackedTexture(() -> "ijdwth cover", NativeImage.read(in)));
                    ready = true;
                } catch (Exception e) {
                    loaded = "";
                }
            }
        }
        if (ready) {
            ctx.drawTexture(RenderPipelines.GUI_TEXTURED, COVER, x, y, 0, 0, size, size, size, size);
        } else {
            ctx.fill(x, y, x + size, y + size, 0xFF2A2A34);
            ctx.drawCenteredTextWithShadow(MinecraftClient.getInstance().textRenderer, "♫", x + size / 2,
                    y + size / 2 - 4, 0xFF000000 | Config.INSTANCE.accent);
        }
    }

    public static void progress(DrawContext ctx, NowPlaying.Track track, int x, int y, int w) {
        ctx.fill(x, y, x + w, y + 2, 0xFF44444C);
        if (track != null && track.length() > 0) {
            ctx.fill(x, y, x + (int) (w * track.seconds() / track.length()), y + 2, 0xFF000000 | Config.INSTANCE.accent);
        }
    }
}
