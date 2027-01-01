package com.example.visualhud;

/** Плавное приближение (пока держишь клавишу) или ступенчатое (каждое нажатие ближе). */
public final class Zoom {
    public static final String[] MODES = {"Плавный", "Кратный"};
    public static int level;
    private static float current = 1f;
    private static long last;

    private Zoom() {}

    public static void press() {
        Config c = Config.INSTANCE;
        if (c.zoom && c.zoomMode == 1) level = (level + 1) % (c.zoomSteps + 1);
    }

    /** Во сколько раз сузить угол обзора на этом кадре. */
    public static float factor(boolean held) {
        Config c = Config.INSTANCE;
        float target = 1f;
        if (c.zoom && c.zoomMode == 0 && held) target = c.zoomFactor;
        if (c.zoom && c.zoomMode == 1 && level > 0) target = (float) Math.pow(2, Math.min(level, c.zoomSteps));
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - last) / 1e9f);
        last = now;
        current += (target - current) * (1 - (float) Math.exp(-dt * 12));
        if (Math.abs(current - target) < 0.01f) current = target;
        return current;
    }
}
