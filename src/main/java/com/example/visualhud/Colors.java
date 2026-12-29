package com.example.visualhud;

public final class Colors {
    private Colors() {}

    public static int hsv(float h, float s, float v) {
        return java.awt.Color.HSBtoRGB(h, s, v) & 0xFFFFFF;
    }

    public static float[] toHsv(int rgb) {
        return java.awt.Color.RGBtoHSB((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, null);
    }
}
