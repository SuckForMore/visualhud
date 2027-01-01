package com.example.visualhud;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Отдельное окно с биндами команд. */
public class BindsScreen extends Screen {
    private static final int W = 320, ROW = 20, MAX = 8;
    private final Screen parent;
    private int waiting = -1, editing = -1;

    public BindsScreen(Screen parent) {
        super(Text.literal("Бинды"));
        this.parent = parent;
    }

    private int left() {
        return (width - W) / 2;
    }

    private int top() {
        return Math.max(4, (height - (MAX * ROW + 58)) / 2);
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        Theme theme = Theme.get(Config.INSTANCE.menuTheme);
        int accent = theme.accent(), x = left(), y = top();
        theme.panel(ctx, x, y, W, MAX * ROW + 58);
        ctx.drawTextWithShadow(textRenderer, Hud.font("Бинды команд"), x + 12, y + 9, accent);

        var binds = Config.INSTANCE.binds;
        for (int i = 0; i < binds.size(); i++) {
            var bind = binds.get(i);
            int ry = y + 26 + i * ROW;
            theme.shape(ctx, x + 10, ry, 70, 17, 0x40FFFFFF, 0.4f);
            String key = waiting == i ? "..." : bind.key < 0 ? "Клавиша"
                    : InputUtil.Type.KEYSYM.createFromCode(bind.key).getLocalizedText().getString();
            ctx.drawCenteredTextWithShadow(textRenderer, textRenderer.trimToWidth(key, 66), x + 45, ry + 5, accent);
            theme.shape(ctx, x + 84, ry, W - 114, 17, editing == i ? 0x60FFFFFF : 0x28FFFFFF, 0.4f);
            String command = bind.command + (editing == i ? "_" : "");
            boolean empty = command.isEmpty();
            // показываем конец длинной команды
            while (textRenderer.getWidth(command) > W - 124) command = command.substring(1);
            ctx.drawTextWithShadow(textRenderer, empty ? "/команда" : command, x + 89, ry + 5,
                    empty ? 0xFF777777 : 0xFFFFFFFF);
            ctx.drawCenteredTextWithShadow(textRenderer, "✕", x + W - 18, ry + 5, 0xFFFF5555);
        }
        int by = y + MAX * ROW + 30;
        theme.shape(ctx, x + 10, by, 100, 18, (accent & 0x00FFFFFF) | 0x70000000, 0.4f);
        ctx.drawCenteredTextWithShadow(textRenderer, "+ Добавить", x + 60, by + 5, 0xFFFFFFFF);
        theme.shape(ctx, x + W - 110, by, 100, 18, 0x40FFFFFF, 0.4f);
        ctx.drawCenteredTextWithShadow(textRenderer, "Назад", x + W - 60, by + 5, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        int x = left(), y = top();
        var binds = Config.INSTANCE.binds;
        waiting = editing = -1;
        for (int i = 0; i < binds.size(); i++) {
            int ry = y + 26 + i * ROW;
            if (my < ry || my >= ry + 17) continue;
            if (mx >= x + 10 && mx < x + 80) waiting = i;
            else if (mx >= x + 84 && mx < x + W - 30) editing = i;
            else if (mx >= x + W - 28 && mx < x + W - 8) binds.remove(i);
            Config.save();
            return true;
        }
        int by = y + MAX * ROW + 30;
        if (my >= by && my < by + 18) {
            if (mx >= x + 10 && mx < x + 110 && binds.size() < MAX) {
                binds.add(new Binds.Bind());
                editing = binds.size() - 1;
            } else if (mx >= x + W - 110 && mx < x + W - 10) {
                close();
            }
            Config.save();
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        var binds = Config.INSTANCE.binds;
        if (waiting >= 0 && waiting < binds.size()) {
            if (input.key() != GLFW.GLFW_KEY_ESCAPE) binds.get(waiting).key = input.key();
            waiting = -1;
            Config.save();
            return true;
        }
        if (editing >= 0 && editing < binds.size()) {
            var bind = binds.get(editing);
            if (input.key() == GLFW.GLFW_KEY_BACKSPACE && !bind.command.isEmpty()) {
                bind.command = bind.command.substring(0, bind.command.length() - 1);
            }
            if (input.isPaste()) {
                String s = bind.command + client.keyboard.getClipboard().replace("\n", " ");
                bind.command = s.substring(0, Math.min(100, s.length()));
            }
            if (input.key() == GLFW.GLFW_KEY_ENTER || input.key() == GLFW.GLFW_KEY_ESCAPE) {
                editing = -1;
                Config.save();
            }
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean charTyped(CharInput input) {
        var binds = Config.INSTANCE.binds;
        if (editing < 0 || editing >= binds.size() || !input.isValidChar()) return false;
        var bind = binds.get(editing);
        if (bind.command.length() < 100) bind.command += input.asString();
        return true;
    }

    @Override
    public void close() {
        Config.save();
        client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
