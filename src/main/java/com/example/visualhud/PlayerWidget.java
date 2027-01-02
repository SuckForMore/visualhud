package com.example.visualhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;

/** Плеер в меню паузы (Escape): обложка, кнопки и ползунок громкости. */
public class PlayerWidget extends ClickableWidget {
    public static final int W = 210, H = 56;
    private boolean volumeDrag;

    public PlayerWidget(int x, int y) {
        super(x, y, W, H, Text.literal("Ijdwth player"));
    }

    /** Центры кнопок: предыдущий, пауза, следующий (для рисования и автотеста). */
    public int[] button(int i) {
        return new int[]{getX() + 70 + i * 26, getY() + 33};
    }

    public int[] sliderPoint(float ratio) {
        return new int[]{getX() + 150 + Math.round(ratio * 50), getY() + 33};
    }

    @Override
    protected void renderWidget(DrawContext ctx, int mouseX, int mouseY, float delta) {
        var font = MinecraftClient.getInstance().textRenderer;
        int accent = 0xFF000000 | Config.INSTANCE.accent;
        int x = getX(), y = getY();
        var track = NowPlaying.get();
        ctx.fill(x, y, x + W, y + H, 0xE0101018);
        ctx.fill(x, y, x + W, y + 1, accent);
        MusicView.cover(ctx, track, x + 5, y + 5, 46);
        String title = track == null ? "Музыка не играет" : track.title();
        String artist = track == null ? "Spotify / SoundCloud" : track.artist();
        ctx.drawTextWithShadow(font, font.trimToWidth(title, W - 62), x + 56, y + 6, 0xFFFFFFFF);
        ctx.drawTextWithShadow(font, font.trimToWidth(artist, W - 62), x + 56, y + 16, 0xFFAAAAAA);
        MusicView.progress(ctx, track, x + 56, y + H - 7, W - 62);

        for (int i = 0; i < 3; i++) {
            int[] b = button(i);
            boolean hover = Math.abs(mouseX - b[0]) <= 11 && Math.abs(mouseY - b[1]) <= 8;
            ctx.fill(b[0] - 11, b[1] - 8, b[0] + 12, b[1] + 9, hover ? 0x60FFFFFF : 0x28FFFFFF);
            if (i == 1) {
                if (track != null && track.playing()) {
                    ctx.fill(b[0] - 3, b[1] - 4, b[0] - 1, b[1] + 5, 0xFFFFFFFF);
                    ctx.fill(b[0] + 2, b[1] - 4, b[0] + 4, b[1] + 5, 0xFFFFFFFF);
                } else {
                    triangle(ctx, b[0] - 2, b[1], 1);
                }
            } else {
                int dir = i == 0 ? -1 : 1;
                triangle(ctx, b[0] - 2 * dir - (dir < 0 ? 0 : 1), b[1], dir);
                ctx.fill(b[0] + 3 * dir, b[1] - 4, b[0] + 3 * dir + 2, b[1] + 5, 0xFFFFFFFF);
            }
        }

        int volume = Social.volumeLevel;
        int[] s = sliderPoint(0);
        ctx.fill(s[0], s[1] - 1, s[0] + 50, s[1] + 2, 0xFF44444C);
        if (volume >= 0) {
            ctx.fill(s[0], s[1] - 1, s[0] + volume / 2, s[1] + 2, accent);
            ctx.fill(s[0] + volume / 2 - 1, s[1] - 5, s[0] + volume / 2 + 2, s[1] + 6, 0xFFFFFFFF);
        }
        // динамик
        ctx.fill(s[0] - 9, s[1] - 2, s[0] - 7, s[1] + 3, 0xFFFFFFFF);
        ctx.fill(s[0] - 7, s[1] - 3, s[0] - 6, s[1] + 4, 0xFFFFFFFF);
        ctx.fill(s[0] - 6, s[1] - 5, s[0] - 5, s[1] + 6, 0xFFFFFFFF);
    }

    private static void triangle(DrawContext ctx, int x, int y, int dir) {
        for (int i = 0; i < 5; i++) {
            int col = x + i * dir;
            ctx.fill(col, y - 4 + i, col + 1, y + 5 - i, 0xFFFFFFFF);
        }
    }

    @Override
    public void onClick(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        for (int i = 0; i < 3; i++) {
            int[] b = button(i);
            if (Math.abs(mx - b[0]) <= 11 && Math.abs(my - b[1]) <= 8) {
                Social.media(i == 0 ? Media.PREVIOUS : i == 1 ? Media.PLAY : Media.NEXT);
                return;
            }
        }
        int[] s = sliderPoint(0);
        volumeDrag = mx >= s[0] - 3 && mx <= s[0] + 53 && Math.abs(my - s[1]) <= 8;
        if (volumeDrag) slide(mx);
    }

    @Override
    protected void onDrag(Click click, double offsetX, double offsetY) {
        if (volumeDrag) slide(click.x());
    }

    private void slide(double mx) {
        Social.setVolume((int) Math.round((mx - sliderPoint(0)[0]) * 2));
    }

    @Override
    protected void appendClickableNarrations(NarrationMessageBuilder builder) {
    }
}
