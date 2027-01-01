package com.example.visualhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Клавиша -> одна команда серверу. Одно нажатие отправляет команду один раз. */
public final class Binds {
    public static class Bind {
        public int key = -1;
        public String command = "";
    }

    private static final Set<Integer> DOWN = new HashSet<>();
    private static final Map<Integer, Long> SENT = new HashMap<>();

    private Binds() {}

    public static void tick(MinecraftClient client) {
        for (Bind bind : Config.INSTANCE.binds) {
            if (bind.key < 0) continue;
            boolean down = InputUtil.isKeyPressed(client.getWindow(), bind.key);
            if (!down) {
                DOWN.remove(bind.key);
                continue;
            }
            // пока клавиша не отпущена после меню или чата, команду не шлём
            if (!DOWN.add(bind.key) || client.currentScreen != null) continue;
            String command = bind.command.strip();
            if (command.startsWith("/")) command = command.substring(1);
            long now = System.currentTimeMillis();
            if (command.isEmpty() || now - SENT.getOrDefault(bind.key, 0L) < 500) continue;
            SENT.put(bind.key, now);
            client.player.networkHandler.sendChatCommand(command);
        }
    }
}
